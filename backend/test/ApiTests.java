import com.vector.api.ApiServer;
import com.vector.json.Json;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

/**
 * API tests: start the real server on a free port and talk to it over real
 * HTTP with java.net.http.HttpClient. Covers every documented endpoint, its
 * error cases, security checks, and persistence across a restart.
 */
public class ApiTests {
    static final String TOKEN = "test-curator-token-0123456789";
    static int passed = 0, failed = 0;
    static final HttpClient HTTP = HttpClient.newHttpClient();
    static final List<String> ALL_BODIES = new ArrayList<>();
    static String base;

    record Resp(int status, String body, Object json, Map<String, List<String>> headers) {
        @SuppressWarnings("unchecked")
        Map<String, Object> obj() { return (Map<String, Object>) json; }
        String code() { return json instanceof Map<?, ?> m && m.get("error") instanceof Map<?, ?> e ? (String) e.get("code") : null; }
        Object at(String... path) {
            Object cur = json;
            for (String p : path) {
                if (cur instanceof Map<?, ?> m) cur = m.get(p);
                else if (cur instanceof List<?> l) cur = l.get(Integer.parseInt(p));
                else return null;
            }
            return cur;
        }
        @SuppressWarnings("unchecked") List<Object> list(String... path) { return (List<Object>) at(path); }
    }

    static void check(boolean c, String name) {
        if (c) { passed++; System.out.println("  PASS  " + name); } else { failed++; System.out.println("  FAIL  " + name); }
    }

    static void expect(Resp r, int status, String code, String name) {
        boolean ok = r.status == status && (code == null || code.equals(r.code()));
        check(ok, name + " -> " + r.status + (r.code() == null ? "" : " " + r.code()));
        if (!ok) System.out.println("        body: " + r.body.substring(0, Math.min(300, r.body.length())));
    }

    static Resp call(String method, String path, String contentType, byte[] body, String... headers) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path));
        if (contentType != null) b.header("Content-Type", contentType);
        for (int i = 0; i + 1 < headers.length; i += 2) b.header(headers[i], headers[i + 1]);
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body));
        HttpResponse<String> res = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        String text = res.body();
        ALL_BODIES.add(text);
        Object json = text.isEmpty() ? null : Json.parse(text);
        return new Resp(res.statusCode(), text, json, res.headers().map());
    }

    static Resp get(String path) throws Exception { return call("GET", path, null, null); }

    /** Sends a request over a plain socket, for paths the HTTP client refuses to build (e.g. bad % escapes). */
    static Resp rawGet(String path) throws Exception {
        URI u = URI.create(base);
        try (java.net.Socket sock = new java.net.Socket(u.getHost(), u.getPort())) {
            sock.getOutputStream().write(("GET " + path + " HTTP/1.1\r\nHost: x\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            String resp = new String(sock.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int status = Integer.parseInt(resp.split(" ")[1]);
            String body = resp.substring(resp.indexOf("\r\n\r\n") + 4);
            ALL_BODIES.add(body);
            Object json;
            try {
                json = body.isEmpty() ? null : Json.parse(body);
            } catch (com.vector.json.JsonException e) {
                json = null; // the JDK server itself answers some malformed requests with HTML
            }
            return new Resp(status, body, json, Map.of());
        }
    }
    static Resp json(String method, String path, String body, String... headers) throws Exception {
        return call(method, path, "application/json", body.getBytes(StandardCharsets.UTF_8), headers);
    }

    static ApiServer start(Path data, String token) throws Exception {
        ApiServer s = new ApiServer(data, token).start("127.0.0.1", 0);
        base = "http://127.0.0.1:" + s.port();
        return s;
    }

    /** Answers every question with the given option index (clamped to the question's options). */
    static String answersFor(Resp questions, int pick) {
        Map<String, Object> answers = new LinkedHashMap<>();
        for (Object q : questions.list("questions")) {
            Map<?, ?> m = (Map<?, ?>) q;
            int n = ((List<?>) m.get("options")).size();
            answers.put((String) m.get("id"), (long) Math.min(pick, n - 1));
        }
        return answers.isEmpty() ? "{}" : Json.write(answers);
    }

    public static void main(String[] args) {
        try {
            run(args);
        } catch (Throwable e) {
            failed++;
            System.out.println("  FAIL  unexpected exception: " + e);
            e.printStackTrace(System.out);
        }
        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    static void run(String[] args) throws Exception {
        Path csvTemplate = Paths.get(args.length > 0 ? args[0] : "test-data/opportunities-template.csv");
        String csv = Files.readString(csvTemplate);
        Path data = Files.createTempDirectory("vector-api-test");
        ApiServer server = start(data, TOKEN);

        System.out.println("Routing, health and meta");
        Resp h = get("/api/v1/health");
        expect(h, 200, null, "GET /health");
        check("ok".equals(h.at("status")), "health reports ok");
        check(h.headers.getOrDefault("x-content-type-options", List.of()).contains("nosniff")
                && h.headers.getOrDefault("content-type", List.of("")).get(0).startsWith("application/json"), "security and content-type headers are set");
        Resp m405 = call("POST", "/api/v1/health", null, null);
        expect(m405, 405, "method_not_allowed", "POST /health");
        check(m405.headers.getOrDefault("allow", List.of()).contains("GET"), "405 lists allowed methods");
        expect(get("/api/v1/nope"), 404, "not_found", "unknown API route");
        expect(get("/index.html"), 404, "not_found", "path outside /api");
        Resp meta = get("/api/v1/meta");
        expect(meta, 200, null, "GET /meta");
        check(meta.list("branches").size() == 6 && meta.list("skillAreas").size() == 7 && meta.list("workTraits").size() == 8
                && meta.list("domains").size() == 6, "meta lists branches, domains, skill areas and traits");
        check(Boolean.FALSE.equals(meta.at("prototype", "suitableForPublicDeployment")) && Boolean.TRUE.equals(meta.at("curatorEnabled")),
                "meta says the prototype is unsuitable for public deployment and curator is enabled");

        System.out.println("POST /profiles");
        Resp created = json("POST", "/api/v1/profiles", "{\"name\":\"  Jayasurya K \",\"branch\":\"CSE\",\"semester\":3}");
        expect(created, 201, null, "create profile");
        String id = (String) created.at("id");
        check(id != null && id.matches("[0-9a-f]{32}"), "profile id is 32 hex characters");
        check("Jayasurya K".equals(created.at("name")) && "CSE".equals(created.at("branch", "code"))
                && Long.valueOf(6).equals(created.at("weeklyHours")) && Boolean.FALSE.equals(created.at("hasAssessment")), "profile fields are returned and trimmed");
        Resp unicode = json("POST", "/api/v1/profiles", "{\"name\":\"ಜಯಸೂರ್ಯ 😀\",\"branch\":\"ECE\",\"semester\":1}");
        expect(unicode, 201, null, "create profile with a Kannada and emoji name");
        check("ಜಯಸೂರ್ಯ 😀".equals(get("/api/v1/profiles/" + unicode.at("id")).at("name")), "Unicode name round-trips through storage");
        expect(json("POST", "/api/v1/profiles", "{\"branch\":\"CSE\",\"semester\":3}"), 400, "missing_field", "missing name");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"   \",\"branch\":\"CSE\",\"semester\":3}"), 400, "invalid_name", "blank name");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"" + "x".repeat(61) + "\",\"branch\":\"CSE\",\"semester\":3}"), 400, "invalid_name", "name too long");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"a\\u0007b\",\"branch\":\"CSE\",\"semester\":3}"), 400, "invalid_name", "name with control character");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"A\",\"branch\":\"MECH\",\"semester\":3}"), 400, "invalid_branch", "unknown branch");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"A\",\"branch\":\"CSE\",\"semester\":9}"), 400, "invalid_input", "semester out of range");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"A\",\"branch\":\"CSE\"}"), 400, "invalid_semester", "missing semester");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"A\",\"branch\":\"CSE\",\"semester\":\"3\"}"), 400, "invalid_type", "semester as text");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"A\",\"branch\":\"CSE\",\"semester\":3.5}"), 400, "invalid_type", "fractional semester");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"A\",\"branch\":\"CSE\",\"semester\":3,\"admin\":true}"), 400, "unknown_field", "unknown field");
        expect(json("POST", "/api/v1/profiles", "{\"name\":\"A\",\"branch\":\"CSE\",\"semester\":3,}"), 400, "invalid_json", "malformed JSON (trailing comma)");
        expect(json("POST", "/api/v1/profiles", "[1,2]"), 400, "invalid_json", "JSON array instead of object");
        expect(json("POST", "/api/v1/profiles", "null"), 400, "invalid_json", "JSON null body");
        expect(call("POST", "/api/v1/profiles", null, null), 400, "missing_body", "empty body");
        expect(call("POST", "/api/v1/profiles", "text/plain", "{\"name\":\"A\"}".getBytes()), 415, "unsupported_media_type", "wrong content type");
        expect(call("POST", "/api/v1/profiles", "application/json", new byte[]{'{', '"', (byte) 0xC3, '"', '}'}), 400, "invalid_encoding", "invalid UTF-8");
        expect(call("POST", "/api/v1/profiles", "application/json", new byte[1_048_577]), 413, "body_too_large", "body over 1 MB");

        System.out.println("GET/PATCH /profiles/{id} and path safety");
        expect(get("/api/v1/profiles/" + id), 200, null, "get profile");
        expect(get("/api/v1/profiles/" + "0".repeat(32)), 404, "profile_not_found", "unknown but well-formed id");
        expect(get("/api/v1/profiles/abc"), 400, "invalid_profile_id", "short id");
        expect(get("/api/v1/profiles/" + id.toUpperCase()), 400, "invalid_profile_id", "uppercase id");
        expect(get("/api/v1/profiles/..%2F..%2F..%2Fetc%2Fpasswd"), 400, "invalid_profile_id", "encoded path traversal");
        expect(get("/api/v1/profiles/%2e%2e"), 400, "invalid_profile_id", "encoded dot-dot");
        expect(rawGet("/api/v1/profiles/" + id.substring(0, 31) + "%00"), 400, "invalid_path", "NUL byte in path");
        Resp badEscape = rawGet("/api/v1/profiles/%zz");
        check(badEscape.status == 400 && (badEscape.code() == null || "invalid_path".equals(badEscape.code())),
                "malformed percent-encoding is rejected with 400 (by the JDK server before routing) -> " + badEscape.status);
        expect(get("/api/v1/profiles/" + id + "/../../secret"), 404, "not_found", "extra path segments do not match");
        Resp patched = json("PATCH", "/api/v1/profiles/" + id, "{\"weeklyHours\":10,\"semester\":4}");
        expect(patched, 200, null, "patch weekly hours and semester");
        check(Long.valueOf(10).equals(patched.at("weeklyHours")) && Long.valueOf(4).equals(patched.at("semester")), "patch is applied");
        expect(json("PATCH", "/api/v1/profiles/" + id, "{\"weeklyHours\":0}"), 400, "invalid_input", "weekly hours 0");
        expect(json("PATCH", "/api/v1/profiles/" + id, "{\"weeklyHours\":41}"), 400, "invalid_input", "weekly hours 41");
        expect(json("PATCH", "/api/v1/profiles/" + id, "{\"branch\":\"cse\"}"), 400, "invalid_branch", "lowercase branch");
        expect(json("PATCH", "/api/v1/profiles/" + id, "{\"id\":\"x\"}"), 400, "unknown_field", "patching the id is not allowed");
        expect(json("PATCH", "/api/v1/profiles/" + "1".repeat(32), "{\"weeklyHours\":5}"), 404, "profile_not_found", "patch unknown profile");
        json("PATCH", "/api/v1/profiles/" + id, "{\"semester\":3}");
        try (Stream<Path> files = Files.walk(data)) {
            Path profilesDir = data.resolve("profiles").toAbsolutePath().normalize();
            List<Path> outside = files.filter(Files::isRegularFile)
                    .filter(f -> !f.toAbsolutePath().normalize().getParent().equals(profilesDir)).toList();
            check(outside.isEmpty(), "no file was written outside the profiles folder " + outside);
        }

        System.out.println("Assessment");
        Resp qs = get("/api/v1/profiles/" + id + "/assessment");
        expect(qs, 200, null, "get full assessment");
        check(((Long) qs.at("count")).intValue() == qs.list("questions").size() && qs.list("questions").size() == 8,
                "semester-3 CSE assessment has 8 questions (" + qs.list("questions").size() + ")");
        check(qs.list("questions").stream().noneMatch(q -> "skillCheck".equals(((Map<?, ?>) q).get("type"))),
                "the career assessment does not include the skill check");
        Map<?, ?> subjQ = (Map<?, ?>) qs.list("questions").stream().filter(q -> "subjects-enjoyed".equals(((Map<?, ?>) q).get("id"))).findFirst().orElse(Map.of());
        int subjOptions = subjQ.isEmpty() ? 0 : ((List<?>) subjQ.get("options")).size();
        check(Long.valueOf(3).equals(subjQ.get("maxChoices")) && Long.valueOf(subjOptions - 1).equals(subjQ.get("exclusiveOption"))
                && "None of these stood out".equals(((Map<?, ?>) ((List<?>) subjQ.get("options")).get(subjOptions - 1)).get("text")),
                "subject question allows 3 choices and marks 'None of these stood out' as exclusive");
        check(qs.list("questions").stream().filter(q -> q != subjQ).allMatch(q -> Long.valueOf(1).equals(((Map<?, ?>) q).get("maxChoices"))
                && ((Map<?, ?>) q).get("exclusiveOption") == null), "every other question takes exactly one answer");
        check(!qs.body.contains("weights") && !qs.body.contains("\"value\"") && !qs.body.contains("UNDER_THE_HOOD"),
                "questions carry no answer weights, so the browser cannot score answers itself");
        check(qs.body.contains("cannot measure aptitude"), "assessment response carries the not-a-verdict notice");
        Resp sq = get("/api/v1/profiles/" + id + "/assessment?mode=skills");
        expect(sq, 200, null, "get skills-only assessment");
        check(sq.list("questions").size() == 8, "skill check has 7 areas plus weekly time");
        expect(get("/api/v1/profiles/" + id + "/assessment?mode=quiz"), 400, "invalid_mode", "bad mode");
        expect(get("/api/v1/profiles/" + "2".repeat(32) + "/assessment"), 404, "profile_not_found", "assessment for unknown profile");
        String full = answersFor(qs, 0);
        Map<String, Object> partial = Json.parseObject(full);
        partial.remove(partial.keySet().iterator().next());
        expect(json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"mode\":\"full\",\"answers\":" + Json.write(partial) + "}"), 400, "answers_mismatch", "a missing answer");
        Map<String, Object> extra = Json.parseObject(full);
        extra.put("made-up-question", 0L);
        expect(json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"answers\":" + Json.write(extra) + "}"), 400, "answers_mismatch", "an unknown question");
        Map<String, Object> outOfRange = Json.parseObject(full);
        outOfRange.put(outOfRange.keySet().iterator().next(), 9L);
        expect(json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"answers\":" + Json.write(outOfRange) + "}"), 400, "invalid_answer", "option index out of range");
        Map<String, Object> textAnswer = Json.parseObject(full);
        textAnswer.put(textAnswer.keySet().iterator().next(), "first");
        expect(json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"answers\":" + Json.write(textAnswer) + "}"), 400, "invalid_answer", "answer given as text");
        expect(json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"mode\":\"full\"}"), 400, "invalid_type", "answers missing");
        String[][] badMulti = {
            {"[0,1,2,3]", "four subjects"}, {"[0," + (subjOptions - 1) + "]", "a subject together with 'None of these stood out'"},
            {"[1,1]", "the same subject twice"}, {"[]", "an empty list"}, {"[0,\"x\"]", "a list containing text"}};
        for (String[] b : badMulti) {
            Map<String, Object> m = Json.parseObject(full);
            m.put("subjects-enjoyed", Json.parse(b[0]));
            expect(json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"answers\":" + Json.write(m) + "}"), 400, "invalid_answer", "subject answer with " + b[1]);
        }
        Map<String, Object> twoForSingle = Json.parseObject(full);
        twoForSingle.put("ws-3", Json.parse("[0,1]"));
        expect(json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"answers\":" + Json.write(twoForSingle) + "}"), 400, "invalid_answer", "two answers to a single-choice question");

        expect(json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"mode\":\"exam\",\"answers\":{}}"), 400, "invalid_mode", "bad mode in body");
        Resp rec0 = get("/api/v1/profiles/" + id + "/recommendations");
        expect(rec0, 200, null, "recommendations before the assessment");
        check(Boolean.FALSE.equals(rec0.at("assessed")) && rec0.list("recommendations").stream()
                .allMatch(x -> "LOW".equals(((Map<?, ?>) ((Map<?, ?>) x).get("confidence")).get("code"))), "before assessment every match has low confidence");
        Resp submitted = json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"mode\":\"full\",\"answers\":" + full + "}");
        expect(submitted, 200, null, "submit full assessment");
        List<Object> recs = submitted.list("recommendations");
        check(recs.size() == 13 && Boolean.TRUE.equals(submitted.at("profile", "hasAssessment")), "13 ranked recommendations come back");
        double top = ((Number) submitted.at("recommendations", "0", "score")).doubleValue();
        check(top > 0 && top < 1, "top score is not forced to 100% (" + top + ")");
        Map<?, ?> first = (Map<?, ?>) recs.get(0);
        check(first.get("band") != null && first.get("confidence") != null && first.get("reasons") instanceof List
                && first.get("concerns") instanceof List && first.get("gaps") instanceof List && first.get("alternatives") instanceof List,
                "each recommendation has band, confidence, reasons, concerns, gaps and alternatives");
        Map<String, Object> listForSingle = Json.parseObject(full);
        listForSingle.put("ws-3", Json.parse("[2]"));
        listForSingle.put("subjects-enjoyed", Json.parse("[0,2]"));
        Resp multiOk = json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"answers\":" + Json.write(listForSingle) + "}");
        expect(multiOk, 200, null, "two subjects (as a list) and a one-item list for a single-choice question are accepted");
        Map<?, ?> traitsBefore = (Map<?, ?>) multiOk.at("profile", "traits");
        Resp skills = json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"mode\":\"skills\",\"answers\":" + answersFor(sq, 3) + "}");
        expect(skills, 200, null, "submit skill check only");
        check(skills.obj().get("recommendations") == null && traitsBefore.equals(skills.at("profile", "traits"))
                && Long.valueOf(3).equals(skills.at("profile", "skills", "PROGRAMMING")) && Long.valueOf(15).equals(skills.at("profile", "weeklyHours")),
                "skill check updates skills and hours but not work-style answers");
        json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"mode\":\"skills\",\"answers\":" + answersFor(sq, 1) + "}");
        Map<String, Object> retake = Json.parseObject(full);
        retake.put("subjects-enjoyed", Json.parse("[" + (subjOptions - 1) + "]"));
        Resp retaken = json("POST", "/api/v1/profiles/" + id + "/assessment", "{\"mode\":\"full\",\"answers\":" + Json.write(retake) + "}");
        expect(retaken, 200, null, "retake the career assessment choosing 'None of these stood out'");
        check(Long.valueOf(1).equals(retaken.at("profile", "skills", "PROGRAMMING")) && Boolean.TRUE.equals(retaken.at("profile", "hasSkillCheck")),
                "retaking the career assessment keeps the skill check");
        Resp rec = get("/api/v1/profiles/" + id + "/recommendations");
        expect(rec, 200, null, "get recommendations");
        check(Boolean.TRUE.equals(rec.at("assessed")) && rec.list("recommendations").size() == 13, "recommendations reflect the assessment");
        expect(get("/api/v1/profiles/" + "3".repeat(32) + "/recommendations"), 404, "profile_not_found", "recommendations for unknown profile");

        System.out.println("Roles and subjects");
        Resp roles = get("/api/v1/roles");
        expect(roles, 200, null, "list roles");
        check(roles.list("roles").size() == 13, "13 roles");
        Resp backend = get("/api/v1/roles/backend");
        expect(backend, 200, null, "get role profile");
        check(backend.list("responsibilities").size() > 0 && backend.list("related").size() > 0
                && ((String) backend.at("employersNote")).contains("Not a list of current openings")
                && ((String) backend.at("demand", "note")).contains("not a market statistic") && backend.obj().get("match") == null,
                "role profile labels employers as examples and demand as editorial");
        Resp backendFor = get("/api/v1/roles/backend?profileId=" + id);
        expect(backendFor, 200, null, "get role profile with this student's match");
        check(backendFor.at("match", "band") != null && backendFor.obj().get("gaps") instanceof List, "role profile includes match and gaps");
        expect(get("/api/v1/roles/astronaut"), 404, "role_not_found", "unknown role");
        expect(get("/api/v1/roles/Bad%20Id"), 400, "invalid_role_id", "malformed role id");
        expect(get("/api/v1/roles/backend?profileId=../x"), 400, "invalid_profile_id", "malformed profileId query");
        expect(get("/api/v1/roles/backend?profileId=" + "4".repeat(32)), 404, "profile_not_found", "unknown profileId query");
        Resp subj = get("/api/v1/subjects?branch=CSE&semester=3");
        expect(subj, 200, null, "subjects for CSE semester 3");
        check(subj.list("subjects").size() > 0 && ((Map<?, ?>) subj.list("subjects").get(0)).get("roles") instanceof List, "subjects list the roles they feed");
        expect(get("/api/v1/subjects?semester=3"), 400, "invalid_branch", "subjects without branch");
        expect(get("/api/v1/subjects?branch=CSE&semester=9"), 400, "invalid_semester", "semester 9");
        expect(get("/api/v1/subjects?branch=CSE&semester=three"), 400, "invalid_semester", "semester as text");
        expect(get("/api/v1/subjects?branch=CSE"), 400, "invalid_semester", "subjects without semester");

        System.out.println("Roadmaps");
        String p = "/api/v1/profiles/" + id;
        Resp none = get(p + "/roadmaps");
        expect(none, 200, null, "list roadmaps (none yet)");
        check(none.list("roadmaps").isEmpty() && Long.valueOf(3).equals(none.at("max")), "starts with no roadmaps, max 3");
        Resp f1 = json("POST", p + "/roadmaps", "{\"roleId\":\"backend\"}");
        expect(f1, 200, null, "follow backend");
        check(f1.list("roadmaps").size() == 1, "one roadmap followed");
        check(json("POST", p + "/roadmaps", "{\"roleId\":\"backend\"}").list("roadmaps").size() == 1, "following twice is harmless");
        json("POST", p + "/roadmaps", "{\"roleId\":\"data-engineer\"}");
        json("POST", p + "/roadmaps", "{\"roleId\":\"devops\"}");
        expect(json("POST", p + "/roadmaps", "{\"roleId\":\"cloud\"}"), 409, "too_many_roadmaps", "a fourth roadmap");
        expect(json("POST", p + "/roadmaps", "{\"roleId\":\"chef\"}"), 404, "role_not_found", "follow unknown role");
        expect(json("POST", p + "/roadmaps", "{}"), 400, "missing_field", "follow without roleId");
        Resp unf = call("DELETE", p + "/roadmaps/devops", null, null);
        expect(unf, 200, null, "unfollow devops");
        check(unf.list("roadmaps").size() == 2, "two roadmaps remain");
        expect(call("DELETE", p + "/roadmaps/devops", null, null), 404, "not_following", "unfollow a role not followed");
        expect(call("DELETE", p + "/roadmaps/devops", "application/json", "{}".getBytes()), 400, "unexpected_body", "DELETE with a body");
        Resp rm = get(p + "/roadmaps/backend");
        expect(rm, 200, null, "get backend roadmap");
        List<Object> stages = rm.list("stages");
        check(Boolean.TRUE.equals(rm.at("tracked")) && stages.size() == 11 && rm.at("currentStageId") != null, "roadmap has 11 stages and a current stage");
        boolean resourcesOk = stages.stream().allMatch(s -> ((List<?>) ((Map<?, ?>) s).get("resources")).stream()
                .allMatch(r -> ((String) ((Map<?, ?>) r).get("url")).startsWith("https://") && "2026-12-15".equals(((Map<?, ?>) r).get("verifiedOn"))));
        check(resourcesOk, "every resource has an https URL and the 15 Dec 2026 check date");
        Map<?, ?> st0 = (Map<?, ?>) stages.get(0);
        check(st0.get("concepts") instanceof List && st0.get("criteria") instanceof List && st0.get("project") != null
                && st0.get("careerLink") != null && st0.get("prerequisites") instanceof List, "stages carry concepts, criteria, project and career link");
        check(rm.list("stages").stream().anyMatch(s -> "COVERED".equals(((Map<?, ?>) ((Map<?, ?>) s).get("status")).get("code"))),
                "the skill check marks known stages as covered");
        Resp preview = get(p + "/roadmaps/vlsi");
        expect(preview, 200, null, "preview a roadmap not followed");
        check(Boolean.FALSE.equals(preview.at("tracked")), "preview is marked as not followed");
        expect(get(p + "/roadmaps/chef"), 404, "role_not_found", "roadmap for unknown role");

        System.out.println("Stage progress, criteria and resources");
        String cur = (String) rm.at("currentStageId");
        Resp done = json("PUT", p + "/stages/" + cur, "{\"done\":true}");
        expect(done, 200, null, "mark current stage done");
        check(Boolean.TRUE.equals(done.at("done")), "stage reported done");
        Resp afterDone = get(p + "/roadmaps/backend");
        check(!cur.equals(afterDone.at("currentStageId")), "the route moves on to the next stage");
        Resp sde = get(p + "/roadmaps/data-engineer");
        check(sde.list("stages").stream().filter(s -> cur.equals(((Map<?, ?>) s).get("id")))
                .allMatch(s -> "DONE".equals(((Map<?, ?>) ((Map<?, ?>) s).get("status")).get("code"))), "a shared stage counts for the other roadmap too");
        expect(json("PUT", p + "/stages/not-a-stage", "{\"done\":true}"), 404, "stage_not_found", "unknown stage");
        expect(json("PUT", p + "/stages/..", "{\"done\":true}"), 400, "invalid_stage_id", "malformed stage id");
        expect(json("PUT", p + "/stages/" + cur, "{}"), 400, "invalid_type", "done missing");
        expect(json("PUT", p + "/stages/" + cur, "{\"done\":\"yes\"}"), 400, "invalid_type", "done as text");
        Resp tick = json("PUT", p + "/criteria/sql/1", "{\"ticked\":true}");
        expect(tick, 200, null, "tick a completion point");
        check(get(p + "/roadmaps/backend").list("stages").stream().filter(s -> "sql".equals(((Map<?, ?>) s).get("id")))
                .allMatch(s -> Boolean.TRUE.equals(((Map<?, ?>) ((List<?>) ((Map<?, ?>) s).get("criteria")).get(1)).get("ticked"))), "the tick shows in the roadmap");
        expect(json("PUT", p + "/criteria/sql/9", "{\"ticked\":true}"), 404, "criterion_not_found", "criterion index out of range");
        expect(json("PUT", p + "/criteria/sql/x", "{\"ticked\":true}"), 400, "invalid_index", "criterion index not a number");
        expect(json("PUT", p + "/criteria/nope/0", "{\"ticked\":true}"), 404, "stage_not_found", "criterion on unknown stage");
        Resp opened = call("POST", p + "/resources/sqlbolt/opened", null, null);
        expect(opened, 200, null, "record an opened resource");
        check("sqlbolt".equals(opened.at("recentResources", "0", "id")), "it appears first in recently opened");
        expect(call("POST", p + "/resources/no-such-resource/opened", null, null), 404, "resource_not_found", "unknown resource");
        expect(call("POST", p + "/resources/%2Fetc/opened", null, null), 400, "invalid_resource_id", "malformed resource id");

        System.out.println("Opportunities and saving");
        Resp opp = get("/api/v1/opportunities");
        expect(opp, 200, null, "list opportunities");
        check(opp.list("verified").size() == 8 && opp.list("listings").isEmpty() && Boolean.TRUE.equals(opp.at("listingsAreDemo"))
                && Boolean.FALSE.equals(opp.at("liveJobFeed")), "8 verified programmes, demo listings hidden by default, no live feed claimed");
        check(opp.list("verified").stream().allMatch(o -> {
            Map<?, ?> pr = (Map<?, ?>) ((Map<?, ?>) o).get("provenance");
            return ((String) pr.get("applyUrl")).startsWith("https://") && "2026-12-15".equals(pr.get("verifiedOn"))
                    && "VERIFIED".equals(((Map<?, ?>) ((Map<?, ?>) o).get("origin")).get("code"));
        }), "every verified programme has an https source link and check date");
        Resp demo = get("/api/v1/opportunities?includeDemo=true");
        check(!demo.list("listings").isEmpty() && demo.list("listings").stream()
                .allMatch(o -> "DEMO".equals(((Map<?, ?>) ((Map<?, ?>) o).get("origin")).get("code"))), "demo listings, when asked for, are all labelled DEMO");
        expect(get("/api/v1/opportunities?includeDemo=yes"), 400, "invalid_query", "includeDemo must be true or false");
        Resp mine = get("/api/v1/opportunities?profileId=" + id);
        check(((Map<?, ?>) mine.list("verified").get(0)).get("forYou") instanceof Map, "with a profile, each listing says whether it fits now");
        expect(get("/api/v1/opportunities?profileId=" + "5".repeat(32)), 404, "profile_not_found", "opportunities for unknown profile");
        expect(get("/api/v1/opportunities?profileId=nope"), 400, "invalid_profile_id", "opportunities with malformed profileId");
        Resp sv = json("PUT", p + "/saved/v-gsoc", "{\"saved\":true}");
        expect(sv, 200, null, "save GSoC");
        check(Boolean.TRUE.equals(sv.at("saved")) && get(p).list("savedOpportunities").contains("v-gsoc"), "saved shows on the profile");
        check(Boolean.FALSE.equals(json("PUT", p + "/saved/v-gsoc", "{\"saved\":false}").at("saved")), "unsave works");
        json("PUT", p + "/saved/v-icpc", "{\"saved\":true}");
        expect(json("PUT", p + "/saved/v-fake", "{\"saved\":true}"), 404, "opportunity_not_found", "save unknown opportunity");
        expect(json("PUT", p + "/saved/v-icpc", "{}"), 400, "invalid_type", "saved missing");

        System.out.println("Market notes");
        Resp mk = get("/api/v1/market");
        expect(mk, 200, null, "market notes");
        check(Boolean.FALSE.equals(mk.at("meaningful")) && mk.obj().get("statistics") == null && mk.list("editorialDemand").size() == 13,
                "no statistics from demo data; editorial demand listed");
        Resp mkDemo = get("/api/v1/market?demo=true");
        check(Boolean.TRUE.equals(mkDemo.at("statistics", "demo")) && Boolean.TRUE.equals(mkDemo.at("demoPreview")), "demo preview is flagged as demo");
        expect(get("/api/v1/market?demo=1"), 400, "invalid_query", "demo flag must be true or false");

        System.out.println("Curator");
        expect(call("POST", "/api/v1/curator/import", "text/csv", csv.getBytes()), 401, "invalid_curator_token", "import without a token");
        expect(call("POST", "/api/v1/curator/import", "text/csv", csv.getBytes(), "X-Curator-Token", "wrong-token-wrong-token"), 401, "invalid_curator_token", "import with a wrong token");
        expect(call("POST", "/api/v1/curator/import", "application/json", "{}".getBytes(), "X-Curator-Token", TOKEN), 415, "unsupported_media_type", "import with the wrong content type");
        expect(call("POST", "/api/v1/curator/import", "text/csv", null, "X-Curator-Token", TOKEN), 400, "empty_csv", "import with an empty body");
        Resp bad = call("POST", "/api/v1/curator/import", "text/csv", "header\nnot,a,valid,row\n".getBytes(), "X-Curator-Token", TOKEN);
        expect(bad, 200, null, "import a CSV with only bad rows");
        check(Boolean.FALSE.equals(bad.at("applied")) && !bad.list("problems").isEmpty()
                && Boolean.TRUE.equals(get("/api/v1/opportunities").at("listingsAreDemo")), "bad rows are reported and nothing is replaced");
        Resp imp = call("POST", "/api/v1/curator/import", "text/csv", csv.getBytes(), "X-Curator-Token", TOKEN);
        expect(imp, 200, null, "import the template CSV");
        check(Boolean.TRUE.equals(imp.at("applied")) && Long.valueOf(4).equals(imp.at("imported")), "4 listings imported");
        Resp afterImp = get("/api/v1/opportunities");
        check(afterImp.list("listings").size() == 4 && afterImp.list("verified").size() == 8 && afterImp.list("listings").stream()
                .allMatch(o -> "IMPORTED".equals(((Map<?, ?>) ((Map<?, ?>) o).get("origin")).get("code"))), "imported listings are labelled and verified programmes are kept");
        check(Boolean.TRUE.equals(get("/api/v1/market").at("meaningful")) && get("/api/v1/market").at("statistics", "total").equals(4L),
                "market statistics appear only after a real import");
        expect(call("POST", "/api/v1/curator/reset", null, null), 401, "invalid_curator_token", "reset without a token");

        System.out.println("Concurrency");
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<String> stageIds = List.of("tools", "dsa-core", "sql", "web-http", "backend-api", "data-depth", "sysdesign", "interview-swe");
        List<Future<Resp>> fs = new ArrayList<>();
        for (String s : stageIds) fs.add(pool.submit(() -> json("PUT", p + "/stages/" + s, "{\"done\":true}")));
        boolean allOk = true;
        for (Future<Resp> f : fs) allOk &= f.get().status == 200;
        pool.shutdown();
        Set<String> doneNow = new HashSet<>();
        for (Object s : get(p + "/roadmaps/backend").list("stages")) {
            Map<?, ?> m = (Map<?, ?>) s;
            if ("DONE".equals(((Map<?, ?>) m.get("status")).get("code"))) doneNow.add((String) m.get("id"));
        }
        check(allOk && doneNow.containsAll(stageIds), "8 parallel updates to one profile are all kept (no lost writes)");

        System.out.println("Profiles assessed with the earlier, longer assessment");
        com.vector.model.Student legacy = new com.vector.model.Student("Legacy", com.vector.model.Branch.CSE, 5);
        java.util.Map<com.vector.model.WorkTrait, Double> lt = new java.util.EnumMap<>(com.vector.model.WorkTrait.class);
        java.util.Map<com.vector.model.WorkTrait, Integer> le = new java.util.EnumMap<>(com.vector.model.WorkTrait.class);
        for (com.vector.model.WorkTrait t : com.vector.model.WorkTrait.values()) { lt.put(t, t.ordinal() % 2 == 0 ? 0.8 : 0.2); le.put(t, 3 + t.ordinal() % 5); }
        legacy.restoreAssessment(lt, le, java.util.Map.of(com.vector.model.Domain.SOFTWARE, 0.75),
                java.util.Map.of("dsa", 1.0, "oop-java", 0.0, "dbms", 0.5), java.time.LocalDate.of(2026, 12, 10));
        legacy.setSkill(com.vector.model.SkillArea.PROGRAMMING, 2);
        String legacyId = "c".repeat(32);
        Files.writeString(data.resolve("profiles").resolve(legacyId + ".json"), Json.write(com.vector.service.StudentCodec.encode(legacy)));

        System.out.println("Persistence across a restart");
        Resp beforeProfile = get(p);
        Resp beforeRec = get(p + "/recommendations");
        Resp beforeRoadmap = get(p + "/roadmaps/backend");
        server.stop();
        server = start(data, TOKEN);
        Resp afterProfile = get(p);
        Resp legacyProfile = get("/api/v1/profiles/" + legacyId);
        expect(legacyProfile, 200, null, "a profile stored by the earlier assessment still loads");
        check(Boolean.TRUE.equals(legacyProfile.at("hasAssessment")) && Long.valueOf(2).equals(legacyProfile.at("skills", "PROGRAMMING")),
                "its assessment date and skill levels are kept");
        Resp legacyRec = get("/api/v1/profiles/" + legacyId + "/recommendations");
        expect(legacyRec, 200, null, "its stored results still produce recommendations");
        check(legacyRec.list("recommendations").size() == 13 && Boolean.TRUE.equals(legacyRec.at("assessed")), "all 13 roles are ranked for the earlier profile");
        expect(afterProfile, 200, null, "profile still exists after restart");
        check(afterProfile.json.equals(beforeProfile.json), "profile is identical after restart (skills, hours, saved, recent, followed roles)");
        check(get(p + "/recommendations").json.equals(beforeRec.json), "recommendations are identical after restart");
        check(get(p + "/roadmaps/backend").json.equals(beforeRoadmap.json), "roadmap progress is identical after restart");
        check(get("/api/v1/opportunities").list("listings").size() == 4, "imported snapshot is reloaded after restart");
        expect(call("POST", "/api/v1/curator/reset", null, null, "X-Curator-Token", TOKEN), 204, null, "reset with token");
        check(Boolean.TRUE.equals(get("/api/v1/opportunities").at("listingsAreDemo")), "reset returns to hidden demo listings");
        server.stop();
        server = start(data, TOKEN);
        check(Boolean.TRUE.equals(get("/api/v1/opportunities").at("listingsAreDemo")), "reset also survives a restart");

        System.out.println("Damaged storage");
        String damagedId = "a".repeat(32);
        Files.writeString(data.resolve("profiles").resolve(damagedId + ".json"), "{\"formatVersion\":1,\"name\":\"x\",\"branch\":\"CSE\",\"semester\":99}");
        Resp dmg = get("/api/v1/profiles/" + damagedId);
        expect(dmg, 500, "internal_error", "a damaged profile file gives a generic server error");
        check(!dmg.body.contains(data.toString()) && !dmg.body.contains("Exception"), "the error does not leak paths or exception details");
        server.stop();

        System.out.println("Curator disabled");
        ApiServer noToken = start(Files.createTempDirectory("vector-api-notoken"), null);
        expect(call("POST", "/api/v1/curator/import", "text/csv", csv.getBytes(), "X-Curator-Token", TOKEN), 401, "curator_disabled", "curator import when no token is configured");
        check(Boolean.FALSE.equals(get("/api/v1/meta").at("curatorEnabled")), "meta reports curator disabled");
        noToken.stop();
        ApiServer shortToken = start(Files.createTempDirectory("vector-api-short"), "short");
        expect(call("POST", "/api/v1/curator/import", "text/csv", csv.getBytes(), "X-Curator-Token", "short"), 401, "curator_disabled", "a token shorter than 16 characters is refused");
        shortToken.stop();

        System.out.println("Secrets");
        check(ALL_BODIES.stream().noneMatch(b -> b.contains(TOKEN)), "the curator token never appears in any of " + ALL_BODIES.size() + " responses");

    }
}

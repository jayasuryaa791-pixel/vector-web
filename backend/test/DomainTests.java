// Domain tests carried over unchanged from the desktop project (only the class name differs).
import com.vector.assessment.*;
import com.vector.data.*;
import com.vector.engine.*;
import com.vector.model.*;
import com.vector.roadmap.*;

import java.io.StringReader;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/** Plain-Java test runner (no JUnit available offline). Exits non-zero on any failure. */
public class DomainTests {
    static int passed = 0, failed = 0;

    static void check(boolean cond, String name) {
        if (cond) { passed++; System.out.println("  PASS  " + name); }
        else { failed++; System.out.println("  FAIL  " + name); }
    }

    static void throwsEx(Runnable r, String name) {
        try { r.run(); check(false, name); } catch (RuntimeException e) { check(true, name); }
    }

    /** Answers every question by picking the option that best matches the persona's weights. */
    static Assessment answer(Assessment a, Map<String, Double> persona, Map<SkillArea, Integer> skills, int hoursIdx) {
        for (int i = 0; i < a.size(); i++) {
            Question q = a.get(i);
            Option pick;
            if (q instanceof SkillCheckQuestion sc) {
                pick = q.getOptions().get(skills.getOrDefault(sc.getArea(), 0));
            } else if (q instanceof CommitmentQuestion) {
                pick = q.getOptions().get(hoursIdx);
            } else if (q instanceof SubjectQuestion || q instanceof SubjectPreferenceQuestion) {
                pick = q.getOptions().get(q instanceof SubjectPreferenceQuestion ? 0 : 1);
            } else {
                pick = q.getOptions().stream().max(Comparator.comparingDouble(o ->
                        o.weights().entrySet().stream().mapToDouble(e -> e.getValue() * persona.getOrDefault(e.getKey(), -0.3)).sum()))
                        .orElseThrow();
            }
            a.answer(i, pick);
        }
        return a;
    }

    /** Records a separate skill check with the given levels (0 where not given). */
    static void skillCheck(Catalog cat, Student s, Map<SkillArea, Integer> skills, int hoursIdx) {
        s.recordSkillCheck(answer(cat.buildSkillCheck(), Map.of(), skills, hoursIdx).evaluate());
    }

    static Map<String, Double> p(Object... kv) {
        Map<String, Double> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], ((Number) kv[i + 1]).doubleValue());
        return m;
    }

    public static void main(String[] args) throws Exception {
        Path home = Files.createTempDirectory("vector-test");
        System.setProperty("vector.home", home.toString());
        AppContext ctx = new AppContext(new FileDataStore(home));
        Catalog cat = ctx.catalog();
        RoadmapLibrary lib = ctx.library();

        System.out.println("Roadmap library");
        check(lib.stages().size() >= 60, "library has " + lib.stages().size() + " stages");
        check(lib.resources().size() >= 90, "library has " + lib.resources().size() + " resources");
        for (Role r : cat.getRoles()) {
            check(lib.hasPath(r.getId()) && lib.pathFor(r.getId()).size() >= 7, "path for " + r.getId() + " has " + (lib.hasPath(r.getId()) ? lib.pathFor(r.getId()).size() : 0) + " stages");
        }
        for (Role r : cat.getRoles()) {
            for (SkillArea a : r.getSkillTargets().keySet()) {
                check(lib.pathFor(r.getId()).stream().anyMatch(st -> st.getArea() == a), r.getId() + ": path has a stage building " + a);
            }
        }
        boolean allHttps = lib.resources().stream().allMatch(x -> x.url().getScheme().equals("https"));
        check(allHttps, "every resource URL is https");
        boolean freeEverywhere = lib.stages().stream().allMatch(s -> s.getResources().stream().anyMatch(x -> x.cost() != Cost.PAID));
        check(freeEverywhere, "every stage offers at least one free or free-tier resource");
        boolean full = lib.stages().stream().allMatch(s -> !s.getConcepts().isEmpty() && !s.getExercises().isEmpty()
                && !s.getProject().isBlank() && !s.getDeliverable().isBlank() && !s.getCriteria().isEmpty() && !s.getCareerLink().isBlank());
        check(full, "every stage has concepts, exercises, project, deliverable, criteria and career link");
        Set<String> used = new HashSet<>();
        lib.stages().forEach(s -> s.getResources().forEach(x -> used.add(x.id())));
        List<String> unused = lib.resources().stream().map(LearningResource::id).filter(id -> !used.contains(id)).toList();
        check(unused.isEmpty(), "no unused resources " + unused);
        throwsEx(() -> { try { RoadmapLibrary.parse(new StringReader("[stage x]\ntitle=X\narea=WEB\nlevel=1\nhours=5\ncriteria=a\nresources=missing-id\n")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "unknown resource reference is rejected");
        throwsEx(() -> { try { RoadmapLibrary.parse(new StringReader("[resource r]\ntitle=R\nurl=https://a.b/\ntype=DOCS\ncost=FREE\n[stage a]\ntitle=A\narea=WEB\nlevel=1\nhours=5\nprereq=b\ncriteria=c\nresources=r\n[stage b]\ntitle=B\narea=WEB\nlevel=1\nhours=5\ncriteria=c\nresources=r\n[path p]\nstages=a; b\n")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "path ordering a stage before its prerequisite is rejected");
        throwsEx(() -> { try { RoadmapLibrary.parse(new StringReader("[resource r]\ntitle=R\nurl=http://insecure/\ntype=DOCS\ncost=FREE\n")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "non-https resource is rejected");

        System.out.println("Assessment and recommendations");
        Map<SkillArea, Integer> beginner = Map.of(SkillArea.PROGRAMMING, 1);
        Object[][] personas = {
            {"backend-leaning", Branch.CSE, p("UNDER_THE_HOOD", 1, "RELIABILITY", 0.6, "SOFTWARE", 1), Set.of("backend", "data-engineer", "devops", "cloud")},
            {"hardware-leaning", Branch.ECE, p("HARDWARE", 1, "MATH_HEAVY", 0.4, "HARDWARE_D", 1), Set.of("embedded", "vlsi")},
            {"data-leaning", Branch.CSE, p("DATA_REASONING", 1, "MATH_HEAVY", 0.8, "DATA_AI", 1), Set.of("ml-engineer", "data-analyst", "data-engineer")},
            {"people/product", Branch.ISE, p("PEOPLE", 1, "VISIBLE_RESULTS", 0.6, "PRODUCT_QUALITY", 1), Set.of("apm", "frontend", "data-analyst")},
            {"visual builder", Branch.CSE, p("VISIBLE_RESULTS", 1, "SOFTWARE", 1), Set.of("frontend", "mobile")},
            {"breaker", Branch.CSE, p("ADVERSARIAL", 1, "UNDER_THE_HOOD", 0.4, "SECURITY", 1), Set.of("security", "sdet")},
        };
        for (Object[] pr : personas) {
            Student s = new Student("T", (Branch) pr[1], 4);
            @SuppressWarnings("unchecked") Map<String, Double> persona = new HashMap<>((Map<String, Double>) pr[2]);
            if (persona.containsKey("HARDWARE_D")) persona.put("HARDWARE", 1.0);
            Assessment a = answer(cat.buildAssessment(s), persona, beginner, 1);
            s.recordAssessment(a.evaluate(), LocalDate.now());
            skillCheck(cat, s, beginner, 1);
            List<RoleMatch> rec = ctx.engine().recommend(s, cat.getRoles());
            @SuppressWarnings("unchecked") Set<String> expected = (Set<String>) pr[3];
            String top = rec.get(0).role().getId();
            check(expected.contains(top), pr[0] + ": top match " + top + " (" + rec.get(0).band().getLabel() + ", "
                    + rec.get(0).confidence().getLabel() + ") in " + expected);
            check(rec.get(0).score() < 0.995, pr[0] + ": top score is not forced to 100% (" + Math.round(rec.get(0).score() * 100) + ")");
            check(!rec.get(0).reasons().isEmpty(), pr[0] + ": top match explains why");
            check(!rec.get(0).alternatives().isEmpty(), pr[0] + ": top match suggests alternatives");
            check(!rec.get(0).gaps().isEmpty() && rec.get(0).gaps().stream().allMatch(g -> !g.stageTitle().isBlank()),
                    pr[0] + ": beginner sees skill gaps, each pointing at a roadmap stage");
        }

        // Flat profile: picking options with no preference should give low confidence
        Student flat = new Student("F", Branch.CSE, 3);
        Assessment fa = cat.buildAssessment(flat);
        Random rnd = new Random(7);
        for (int i = 0; i < fa.size(); i++) {
            List<Option> os = fa.get(i).getOptions();
            fa.answer(i, os.get(fa.get(i) instanceof TraitQuestion ? (i % os.size()) : rnd.nextInt(os.size())));
        }
        flat.recordAssessment(fa.evaluate(), LocalDate.now());
        List<RoleMatch> fr = ctx.engine().recommend(flat, cat.getRoles());
        long nonLow = fr.stream().limit(3).filter(m -> m.confidence() == Confidence.HIGH).count();
        check(nonLow == 0, "mixed answers never produce a 'clearer signal' in the top 3 (top: " + fr.get(0).role().getId() + ", " + fr.get(0).confidence() + ")");

        // Skill level must not change fit
        Student s1 = new Student("A", Branch.CSE, 4), s2 = new Student("B", Branch.CSE, 4);
        Map<String, Double> be = p("UNDER_THE_HOOD", 1, "RELIABILITY", 0.6);
        s1.recordAssessment(answer(cat.buildAssessment(s1), be, Map.of(), 1).evaluate(), LocalDate.now());
        Map<SkillArea, Integer> expert = new EnumMap<>(SkillArea.class);
        SkillArea.assessed().forEach(x -> expert.put(x, 3));
        s2.recordAssessment(answer(cat.buildAssessment(s2), be, Map.of(), 1).evaluate(), LocalDate.now());
        skillCheck(cat, s2, expert, 1);
        Role backend = cat.getRole("backend");
        check(Math.abs(ctx.engine().match(s1, backend).score() - ctx.engine().match(s2, backend).score()) < 1e-9,
                "current skill level does not change fit score");
        check(ctx.engine().readiness(s2, backend) == 1.0 && ctx.engine().gaps(s2, backend).isEmpty(), "expert has full readiness and no gaps");
        check(s1.getWeeklyHours() == 6, "commitment answer sets weekly hours (6)");

        // Shorter assessment: 8 questions (7 in semester 1), skills asked separately
        check(cat.buildAssessment(new Student("X", Branch.CSE, 1)).size() == 7, "sem-1 assessment has 7 questions, no subject question ("
                + cat.buildAssessment(new Student("X", Branch.CSE, 1)).size() + ")");
        Assessment five = cat.buildAssessment(new Student("X", Branch.CSE, 5));
        check(five.size() == 8, "sem-5 assessment has 8 questions (" + five.size() + ")");
        boolean noSkillQs = true;
        for (int i = 0; i < five.size(); i++) noSkillQs &= !(five.get(i) instanceof SkillCheckQuestion);
        check(noSkillQs, "the career assessment does not include the skill check");
        Map<WorkTrait, Integer> asked = new EnumMap<>(WorkTrait.class);
        for (int i = 0; i < five.size(); i++) {
            if (five.get(i) instanceof TraitQuestion tq) {
                Set<String> keys = new HashSet<>();
                tq.getOptions().forEach(o -> keys.addAll(o.weights().keySet()));
                keys.forEach(k -> asked.merge(WorkTrait.valueOf(k), 1, Integer::sum));
            }
        }
        check(Arrays.stream(WorkTrait.values()).allMatch(t -> asked.getOrDefault(t, 0) >= 2),
                "every work trait is asked about at least twice, so confidence can still be high " + asked);

        // Subject question: pick up to 3, "None of these stood out" on its own
        Student su = new Student("U", Branch.CSE, 5);
        Assessment sa = cat.buildAssessment(su);
        int si = -1;
        for (int i = 0; i < sa.size(); i++) if (sa.get(i) instanceof SubjectPreferenceQuestion) si = i;
        check(si >= 0, "semester-5 assessment has the subject question");
        SubjectPreferenceQuestion spq = (SubjectPreferenceQuestion) sa.get(si);
        List<Option> so = spq.getOptions();
        check(spq.getMaxChoices() == 3 && spq.getExclusiveOptionIndex() == so.size() - 1
                && so.get(so.size() - 1).text().equals("None of these stood out"), "subject question allows 3 picks plus a 'none' option");
        check(spq.getSubjects().stream().allMatch(x -> x.getSemester() < 5 && x.offeredTo(Branch.CSE)) && spq.getSubjects().size() <= 6,
                "subject options come from earlier semesters of the student's branch (" + spq.getSubjects().size() + ")");
        final int fsi = si;
        throwsEx(() -> sa.answer(fsi, List.of(so.get(0), so.get(1), so.get(2), so.get(3))), "more than three subjects is rejected");
        throwsEx(() -> sa.answer(fsi, List.of(so.get(0), so.get(so.size() - 1))), "'None of these stood out' cannot be combined with a subject");
        throwsEx(() -> sa.answer(fsi, List.of(so.get(0), so.get(0))), "the same subject twice is rejected");
        throwsEx(() -> sa.answer(fsi, List.of()), "an empty answer is rejected");
        throwsEx(() -> sa.answer(0, List.of(sa.get(0).getOptions().get(0), sa.get(0).getOptions().get(1))), "single-choice questions reject two answers");

        // Picked subjects become 'enjoyed' (1.0), the other listed ones neutral (0.5)
        List<Subject> forBackend = spq.getSubjects().stream().filter(x -> x.feedsRole("backend")).limit(3).toList();
        check(!forBackend.isEmpty(), "some listed subjects feed the backend role");
        answer(sa, be, Map.of(), 1);
        sa.answer(si, forBackend.stream().map(x -> so.get(spq.getSubjects().indexOf(x))).toList());
        su.recordAssessment(sa.evaluate(), LocalDate.now());
        check(forBackend.stream().allMatch(x -> su.getSubjectRating(x.getId()).orElse(-1) == 1.0),
                "every picked subject is recorded as enjoyed (" + forBackend.size() + " picked)");
        check(spq.getSubjects().stream().filter(x -> !forBackend.contains(x)).allMatch(x -> su.getSubjectRating(x.getId()).orElse(-1) == 0.5),
                "the other listed subjects are recorded as neutral");
        SubjectMatcher sm = new SubjectMatcher(cat, 0.12);
        double smBackend = sm.score(su, backend);
        check(smBackend > 0.5, "liking the subjects a role builds on raises its subject score (" + Math.round(smBackend * 100) / 100.0 + ")");
        Role apm = cat.getRole("apm");
        check(sm.score(su, apm) < smBackend, "a role that builds on other subjects scores lower on subjects");
        check(smBackend <= 0.6 || !sm.explain(su, backend, smBackend).isEmpty(), "a clear subject match is explained");

        Student sn = new Student("N", Branch.CSE, 5);
        Assessment na = answer(cat.buildAssessment(sn), be, Map.of(), 1);
        na.answer(si, List.of(so.get(so.size() - 1)));
        sn.recordAssessment(na.evaluate(), LocalDate.now());
        check(sn.getSubjectRatings().isEmpty() && sm.score(sn, backend) == 0.5, "'None of these stood out' records no ratings, so subjects stay neutral");

        // Retaking the career assessment keeps the skill check
        Student rk = new Student("K", Branch.CSE, 4);
        skillCheck(cat, rk, Map.of(SkillArea.PROGRAMMING, 3, SkillArea.DSA, 2), 2);
        rk.recordAssessment(answer(cat.buildAssessment(rk), be, Map.of(), 0).evaluate(), LocalDate.now());
        check(rk.hasSkillCheck() && rk.getSkill(SkillArea.PROGRAMMING) == 3 && rk.getSkill(SkillArea.DSA) == 2,
                "retaking the career assessment keeps existing skill levels");
        check(rk.getWeeklyHours() == 3, "retaking the career assessment updates weekly hours");

        // Assessment validation
        Assessment inc = cat.buildAssessment(new Student("X", Branch.CSE, 3));
        throwsEx(inc::evaluate, "incomplete assessment cannot be evaluated");
        throwsEx(() -> inc.answer(0, inc.get(1).getOptions().get(0)), "answer from another question is rejected");

        System.out.println("Roadmap planning");
        Student fresh = new Student("R", Branch.CSE, 3);
        PersonalRoadmap r0 = ctx.planner().plan(fresh, backend);
        check(r0.current().map(x -> x.stage().getId()).orElse("").equals("prog-1"), "fresh student starts at Programming foundations");
        check(r0.stages().stream().noneMatch(x -> x.status() == StageStatus.COVERED), "no skill check means nothing is assumed known");
        int w6 = r0.weeksNeeded();
        fresh.setWeeklyHours(12);
        PersonalRoadmap r12 = ctx.planner().plan(fresh, backend);
        check(r12.weeksNeeded() < w6 && Math.abs(r12.weeksNeeded() * 2 - w6) <= 2, "doubling weekly hours roughly halves duration (" + w6 + " -> " + r12.weeksNeeded() + " weeks)");
        fresh.setSkill(SkillArea.PROGRAMMING, 2);
        fresh.setSkill(SkillArea.DATABASES, 2);
        PersonalRoadmap rs = ctx.planner().plan(fresh, backend);
        Map<String, StageStatus> st = new HashMap<>();
        rs.stages().forEach(x -> st.put(x.stage().getId(), x.status()));
        check(st.get("prog-1") == StageStatus.COVERED && st.get("prog-oop") == StageStatus.COVERED && st.get("sql") == StageStatus.COVERED,
                "skill check marks known stages as covered");
        check(st.get("data-depth") != StageStatus.COVERED, "advanced database stage is still planned");
        check(rs.remainingHours() < r12.remainingHours(), "covered stages reduce remaining hours");
        check(rs.current().isPresent() && rs.current().get().stage().getId().equals("tools"), "next stage is the first one not covered (" + rs.current().map(x -> x.stage().getId()).orElse("-") + ")");
        check(st.get("backend-api") == StageStatus.WAITING, "stage with unfinished prerequisites is waiting");
        fresh.setStageDone("tools", true);
        fresh.setStageDone("web-http", true);
        fresh.setCriterionTicked("dsa-core#0", true);
        PersonalRoadmap rd = ctx.planner().plan(fresh, backend);
        check(rd.stages().stream().filter(x -> x.stage().getId().equals("tools")).findFirst().get().status() == StageStatus.DONE, "marking a stage done is reflected");
        check(rd.current().get().stage().getId().equals("dsa-core"), "progress moves the current stage forward");
        check(rd.current().get().criteriaTicked() == 1, "ticked completion points are counted");
        PersonalRoadmap sharedProgress = ctx.planner().plan(fresh, cat.getRole("sdet"));
        check(sharedProgress.stages().stream().filter(x -> x.stage().getId().equals("tools")).findFirst().get().status() == StageStatus.DONE,
                "a stage completed for one role counts for another role that shares it");
        Student ece = new Student("E", Branch.ECE, 3);
        PersonalRoadmap re = ctx.planner().plan(ece, backend);
        check(re.notes().stream().anyMatch(n -> n.contains("less common route")), "non-computing branch gets a bridge note");
        Student late = new Student("L", Branch.CSE, 7);
        late.setWeeklyHours(3);
        PersonalRoadmap rl = ctx.planner().plan(late, backend);
        check(!rl.fitsBeforeGraduation() && rl.notes().stream().anyMatch(n -> n.contains("runs past semester 8")), "late start with little time warns that it won't fit");
        PlannedStage iv = rl.stages().stream().filter(x -> x.stage().getId().equals("interview-swe")).findFirst().get();
        check(iv.whenLabel().startsWith("Alongside"), "semester 7: interview prep runs in parallel");
        Student first = new Student("Y", Branch.CSE, 1);
        check(ctx.planner().plan(first, backend).notes().stream().anyMatch(n -> n.contains("first year")), "first-year students get an exploration note");
        PersonalRoadmap cloudPlan = ctx.planner().plan(fresh, cat.getRole("cloud"));
        check(cloudPlan.stages().stream().anyMatch(x -> x.status() == StageStatus.OPTIONAL) && cloudPlan.optionalHours() > 0, "optional stages are kept out of the core schedule");

        System.out.println("Persistence");
        Student ps = ctx.student() == null ? null : ctx.student();
        ctx.createStudent("Asha", Branch.AIML, 5);
        Student me = ctx.student();
        me.recordAssessment(answer(cat.buildAssessment(me), p("DATA_REASONING", 1, "MATH_HEAVY", 1), Map.of(), 2).evaluate(), LocalDate.of(2026, 12, 15));
        skillCheck(cat, me, Map.of(SkillArea.PROGRAMMING, 2, SkillArea.MATH_STATS, 1), 2);
        me.track("ml-engineer");
        me.setStageDone("prog-py", true);
        me.setCriterionTicked("stats#1", true);
        me.noteResourceOpened("khan-stats");
        me.noteResourceOpened("pandas");
        me.toggleSaved("v-gsoc");
        ctx.persist();
        Student back = new FileDataStore(home).loadStudent().orElseThrow();
        check(back.getName().equals("Asha") && back.getBranch() == Branch.AIML && back.getSemester() == 5, "profile round-trips");
        check(back.getTraits().equals(me.getTraits()) || maxDiff(back.getTraits(), me.getTraits()) < 1e-3, "work-style answers round-trip");
        check(!me.getSkills().isEmpty() && back.getSkills().equals(me.getSkills()), "skill check round-trips");
        check(back.getWeeklyHours() == 10, "weekly hours round-trip");
        check(back.isStageDone("prog-py") && back.isCriterionTicked("stats#1"), "stage and criteria progress round-trip");
        check(back.getRecentResources().equals(List.of("pandas", "khan-stats")), "recently opened resources round-trip in order");
        check(back.isTracking("ml-engineer") && back.isSaved("v-gsoc"), "tracked roles and saved listings round-trip");
        check(ctx.engine().recommend(back, cat.getRoles()).get(0).score() == ctx.engine().recommend(me, cat.getRoles()).get(0).score(),
                "recommendations are identical after reload");
        Student skillOnly = back;
        Map<WorkTrait, Double> before = new EnumMap<>(skillOnly.getTraits());
        Assessment sc = cat.buildSkillCheck();
        for (int i = 0; i < sc.size(); i++) sc.answer(i, sc.get(i).getOptions().get(3));
        skillOnly.recordSkillCheck(sc.evaluate());
        check(skillOnly.getTraits().equals(before) && skillOnly.getSkill(SkillArea.DSA) == 3 && skillOnly.getWeeklyHours() == 15,
                "retaking the skill check updates skills and hours only");
        Files.writeString(home.resolve("profile.properties"), "name=Broken\nsemester=notanumber\n");
        check(new FileDataStore(home).loadStudent().isEmpty(), "a damaged profile is ignored instead of crashing");

        System.out.println("Data reliability");
        OpportunityRepository repo = ctx.opportunities();
        check(repo.verified().size() == 8 && repo.verified().stream().allMatch(o -> o.getOrigin() == Origin.VERIFIED
                && o.getProvenance().link().isPresent() && o.getProvenance().checkedOn().isPresent()), "8 verified programmes, each with a source link and check date");
        check(repo.listings().stream().allMatch(o -> o.getOrigin() == Origin.DEMO), "built-in listings are all labelled demo");
        check(repo.listings().stream().noneMatch(o -> o.getTitle().contains("Summer of Code") || o.getTitle().contains("Smart India")),
                "real programmes are not duplicated inside the demo set");
        check(!ctx.insights().isMeaningful(), "insights are flagged as not meaningful while only demo listings exist");
        throwsEx(() -> new Provenance(Origin.VERIFIED, "x", null, "", "", LocalDate.now()), "a 'verified' listing without a source link is rejected");
        Path csv = Paths.get(args.length > 0 ? args[0] : "data/opportunities-template.csv");
        ctx.setCuratorMode(true);
        var res = ctx.importSnapshot(csv);
        check(res.problems().isEmpty() && !res.opportunities().isEmpty(), "CSV template imports cleanly (" + res.opportunities().size() + " rows)");
        check(repo.listings().stream().allMatch(o -> o.getOrigin() == Origin.IMPORTED), "imported rows are labelled imported");
        check(repo.verified().size() == 8, "importing keeps verified programmes");
        check(ctx.insights().isMeaningful(), "insights become meaningful after a real import");
        ctx.restoreSampleData();
        ctx.setCuratorMode(false);
        throwsEx(() -> { try { ctx.importSnapshot(csv); } catch (java.io.IOException e) { throw new RuntimeException(e); } }, "students cannot import data");

        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed");
        System.exit(failed == 0 ? 0 : 1);
    }

    static double maxDiff(Map<WorkTrait, Double> a, Map<WorkTrait, Double> b) {
        double m = 0;
        for (var k : a.keySet()) m = Math.max(m, Math.abs(a.get(k) - b.getOrDefault(k, -9.0)));
        return a.keySet().equals(b.keySet()) ? m : 9;
    }
}

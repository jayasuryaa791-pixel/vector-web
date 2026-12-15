package com.vector.api.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.vector.json.Json;
import com.vector.service.ConflictException;
import com.vector.service.NotFoundException;
import com.vector.service.ServiceException;
import com.vector.service.UnauthorizedException;
import com.vector.service.ValidationException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The ONLY class that knows about the JDK's built-in HTTP server. It turns an
 * HttpExchange into an {@link ApiRequest}, runs the matching handler, and turns
 * the result or any exception into a JSON response. To move to Spring Boot,
 * replace this class (and Router) with controllers that call the same handlers.
 */
public class JdkHttpAdapter {
    public static final int MAX_BODY_BYTES = 1_048_576;
    /** Oversized bodies are read and discarded up to this size so the client can receive the 413 reply. */
    private static final long DRAIN_LIMIT = 8L * MAX_BODY_BYTES;
    private static final String PREFIX = "/api/";

    private final Router router;
    private final Path webRoot;
    private HttpServer server;
    private ExecutorService pool;

    public JdkHttpAdapter(Router router) {
        this(router, null);
    }

    public JdkHttpAdapter(Router router, Path webRoot) {
        this.router = router;
        this.webRoot = webRoot == null ? null : webRoot.toAbsolutePath().normalize();
    }

    public void start(String host, int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(host, port), 0);
        server.createContext("/", this::exchange);
        pool = Executors.newFixedThreadPool(8);
        server.setExecutor(pool);
        server.start();
    }

    public int port() {
        return server.getAddress().getPort();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            pool.shutdownNow();
        }
    }

    private void exchange(HttpExchange ex) throws IOException {
        if (webRoot != null && serveStatic(ex)) return;
        ApiResponse res;
        try {
            res = dispatch(ex);
        } catch (BadRequest e) {
            res = error(e.status(), e.code(), e.getMessage());
        } catch (ServiceException e) {
            res = error(statusFor(e), e.getCode(), e.getMessage());
        } catch (RuntimeException e) {
            // Log details on the server only; never send internals to the client.
            System.err.println("Unhandled error on " + ex.getRequestMethod() + " " + ex.getRequestURI().getRawPath());
            e.printStackTrace();
            res = error(500, "internal_error", "Something went wrong on the server");
        }
        send(ex, res);
    }

    private ApiResponse dispatch(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase(Locale.ROOT);
        String rawPath = ex.getRequestURI().getRawPath();
        if (rawPath == null || !rawPath.startsWith(PREFIX)) {
            throw new BadRequest(404, "not_found", "No such endpoint");
        }
        List<String> segments = decodeSegments(rawPath);
        Router.Match m = router.match(method, segments)
                .orElseThrow(() -> new BadRequest(404, "not_found", "No such endpoint"));
        if (!m.found()) {
            ex.getResponseHeaders().set("Allow", String.join(", ", m.allowed()));
            throw new BadRequest(405, "method_not_allowed", "Method " + method + " is not allowed here");
        }
        String body = readBody(ex);
        if (!body.isEmpty()) {
            String type = ex.getRequestHeaders().getFirst("Content-Type");
            String expected = m.bodyType();
            if (expected == null) {
                throw new BadRequest("unexpected_body", "This endpoint does not accept a request body");
            }
            if (type == null || !type.toLowerCase(Locale.ROOT).startsWith(expected)) {
                throw new BadRequest(415, "unsupported_media_type", "Content-Type must be " + expected);
            }
        }
        Map<String, String> headers = new LinkedHashMap<>();
        ex.getRequestHeaders().forEach((k, v) -> {
            if (!v.isEmpty()) {
                headers.put(k.toLowerCase(Locale.ROOT), v.get(0));
            }
        });
        ApiRequest req = new ApiRequest(method, rawPath, m.params(), parseQuery(ex.getRequestURI().getRawQuery()),
                headers, body);
        return m.handler().handle(req);
    }


    /** Serves the Vite production bundle and falls back to index.html for client-side routes. */
    private boolean serveStatic(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase(Locale.ROOT);
        String raw = ex.getRequestURI().getRawPath();
        if (raw == null || raw.startsWith(PREFIX)) return false;
        if (!method.equals("GET") && !method.equals("HEAD")) {
            sendStatic(ex, 405, new byte[0], "text/plain; charset=utf-8");
            return true;
        }
        String decoded;
        try { decoded = percentDecode(raw); }
        catch (BadRequest bad) { sendStatic(ex, 400, bad.getMessage().getBytes(StandardCharsets.UTF_8), "text/plain; charset=utf-8"); return true; }
        if (decoded.contains("\\") || decoded.indexOf('\0') >= 0) {
            sendStatic(ex, 400, new byte[0], "text/plain; charset=utf-8"); return true;
        }
        Path candidate = webRoot.resolve(decoded.replaceFirst("^/+", "")).normalize();
        if (!candidate.startsWith(webRoot)) { sendStatic(ex, 400, new byte[0], "text/plain; charset=utf-8"); return true; }
        if (Files.isDirectory(candidate)) candidate = candidate.resolve("index.html");
        if (!Files.isRegularFile(candidate)) candidate = webRoot.resolve("index.html");
        if (!Files.isRegularFile(candidate)) { sendStatic(ex, 404, new byte[0], "text/plain; charset=utf-8"); return true; }
        byte[] bytes = Files.readAllBytes(candidate);
        String name = candidate.getFileName().toString().toLowerCase(Locale.ROOT);
        String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                : name.endsWith(".js") ? "text/javascript; charset=utf-8"
                : name.endsWith(".css") ? "text/css; charset=utf-8"
                : name.endsWith(".svg") ? "image/svg+xml"
                : name.endsWith(".png") ? "image/png"
                : name.endsWith(".webp") ? "image/webp"
                : name.endsWith(".jpg") || name.endsWith(".jpeg") ? "image/jpeg"
                : name.endsWith(".ico") ? "image/x-icon"
                : name.endsWith(".woff2") ? "font/woff2" : "application/octet-stream";
        sendStatic(ex, 200, bytes, type);
        return true;
    }

    private static void sendStatic(HttpExchange ex, int status, byte[] bytes, String type) throws IOException {
        var h = ex.getResponseHeaders();
        h.set("X-Content-Type-Options", "nosniff"); h.set("Referrer-Policy", "no-referrer");
        h.set("X-Frame-Options", "DENY"); h.set("Content-Type", type);
        h.set("Cache-Control", type.startsWith("text/html") ? "no-store" : "public, max-age=3600");
        if (ex.getRequestMethod().equalsIgnoreCase("HEAD")) ex.sendResponseHeaders(status, -1);
        else { ex.sendResponseHeaders(status, bytes.length); try (OutputStream os = ex.getResponseBody()) { os.write(bytes); } }
        ex.close();
    }

    static int statusFor(ServiceException e) {
        if (e instanceof NotFoundException) {
            return 404;
        }
        if (e instanceof ConflictException) {
            return 409;
        }
        if (e instanceof UnauthorizedException) {
            return 401;
        }
        if (e instanceof ValidationException) {
            return 400;
        }
        return 400;
    }

    private static ApiResponse error(int status, String code, String message) {
        Map<String, Object> err = new LinkedHashMap<>();
        err.put("code", code);
        err.put("message", message);
        return new ApiResponse(status, Map.of("error", err));
    }

    private static String readBody(HttpExchange ex) throws IOException {
        String len = ex.getRequestHeaders().getFirst("Content-Length");
        long declared = -1;
        if (len != null) {
            try {
                declared = Long.parseLong(len.trim());
            } catch (NumberFormatException e) {
                throw new BadRequest("invalid_content_length", "Invalid Content-Length");
            }
        }
        if (declared > DRAIN_LIMIT) {
            ex.getResponseHeaders().set("Connection", "close");
            throw new BadRequest(413, "body_too_large", "Request body is larger than " + MAX_BODY_BYTES + " bytes");
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        long total = 0;
        try (InputStream in = ex.getRequestBody()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) != -1) {
                total += n;
                if (total <= MAX_BODY_BYTES) {
                    out.write(buf, 0, n);
                } else if (total > DRAIN_LIMIT) {
                    ex.getResponseHeaders().set("Connection", "close");
                    break;
                }
            }
        }
        if (total > MAX_BODY_BYTES) {
            throw new BadRequest(413, "body_too_large", "Request body is larger than " + MAX_BODY_BYTES + " bytes");
        }
        return decodeUtf8(out.toByteArray());
    }

    private static String decodeUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw new BadRequest("invalid_encoding", "Request body must be valid UTF-8");
        }
    }

    /** Splits and percent-decodes a raw path. Malformed escapes and NUL bytes are rejected. */
    static List<String> decodeSegments(String rawPath) {
        String trimmed = rawPath.replaceAll("^/+", "");
        if (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        List<String> out = new ArrayList<>();
        for (String seg : trimmed.split("/", -1)) {
            out.add(percentDecode(seg));
        }
        return out;
    }

    static String percentDecode(String s) {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '%') {
                if (i + 2 >= s.length()) {
                    throw new BadRequest("invalid_path", "Malformed percent-encoding in path");
                }
                int hi = Character.digit(s.charAt(i + 1), 16);
                int lo = Character.digit(s.charAt(i + 2), 16);
                if (hi < 0 || lo < 0) {
                    throw new BadRequest("invalid_path", "Malformed percent-encoding in path");
                }
                b.write(hi * 16 + lo);
                i += 2;
            } else {
                byte[] bytes = String.valueOf(c).getBytes(StandardCharsets.UTF_8);
                b.write(bytes, 0, bytes.length);
            }
        }
        String decoded = decodeUtf8(b.toByteArray());
        if (decoded.indexOf('\0') >= 0) {
            throw new BadRequest("invalid_path", "Path contains a NUL character");
        }
        return decoded;
    }

    static Map<String, String> parseQuery(String raw) {
        Map<String, String> q = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) {
            return q;
        }
        for (String pair : raw.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int eq = pair.indexOf('=');
            String k = percentDecode((eq < 0 ? pair : pair.substring(0, eq)).replace('+', ' '));
            String v = eq < 0 ? "" : percentDecode(pair.substring(eq + 1).replace('+', ' '));
            q.putIfAbsent(k, v);
        }
        return q;
    }

    private static void send(HttpExchange ex, ApiResponse res) throws IOException {
        var h = ex.getResponseHeaders();
        h.set("X-Content-Type-Options", "nosniff");
        h.set("Cache-Control", "no-store");
        h.set("Referrer-Policy", "no-referrer");
        h.set("X-Frame-Options", "DENY");
        if (res.body() == null || res.status() == 204) {
            ex.sendResponseHeaders(res.status(), -1);
            ex.close();
            return;
        }
        byte[] bytes = Json.write(res.body()).getBytes(StandardCharsets.UTF_8);
        h.set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(res.status(), bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}

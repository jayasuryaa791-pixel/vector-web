package com.vector.api;

import com.vector.api.handlers.CuratorHandlers;
import com.vector.api.handlers.MetaHandlers;
import com.vector.api.handlers.OpportunityHandlers;
import com.vector.api.handlers.ProfileHandlers;
import com.vector.api.handlers.RoadmapHandlers;
import com.vector.api.handlers.RoleHandlers;
import com.vector.api.http.JdkHttpAdapter;
import com.vector.api.http.Router;
import com.vector.service.JsonFileStudentRepository;
import com.vector.service.JdbcStudentRepository;
import com.vector.service.StudentRepository;
import com.vector.service.VectorService;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Starts the Vector API.
 *
 * <p>Configuration (environment variables):
 * <ul>
 *   <li>{@code VECTOR_PORT} (default 8080)</li>
 *   <li>{@code VECTOR_BIND} (default 127.0.0.1: only this computer can connect)</li>
 *   <li>{@code VECTOR_DATA_DIR} (default ./data-store)</li>
 *   <li>{@code VECTOR_CURATOR_TOKEN} (optional, at least 16 characters; curator actions are off without it)</li>
 * </ul>
 */
public final class ApiServer {
    private final JdkHttpAdapter adapter;
    private final VectorService service;

    public ApiServer(Path dataDir, String curatorToken) {
        this(dataDir, curatorToken, null, null, null, null);
    }

    public ApiServer(Path dataDir, String curatorToken, String databaseUrl, String databaseUser,
                     String databasePassword, Path webRoot) {
        StudentRepository repo = databaseUrl == null || databaseUrl.isBlank()
                ? new JsonFileStudentRepository(dataDir.resolve("profiles"))
                : new JdbcStudentRepository(databaseUrl, databaseUser, databasePassword);
        this.service = new VectorService(repo, dataDir.toAbsolutePath(), curatorToken);
        Router router = new Router();
        new MetaHandlers(service).register(router);
        new ProfileHandlers(service).register(router);
        new RoleHandlers(service).register(router);
        new RoadmapHandlers(service).register(router);
        new OpportunityHandlers(service).register(router);
        new CuratorHandlers(service).register(router);
        this.adapter = new JdkHttpAdapter(router, webRoot);
    }

    public ApiServer start(String host, int port) throws IOException {
        adapter.start(host, port);
        return this;
    }

    public int port() {
        return adapter.port();
    }

    public void stop() {
        adapter.stop();
    }

    public VectorService service() {
        return service;
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(env("VECTOR_PORT", "8080"));
        String host = env("VECTOR_BIND", "127.0.0.1");
        Path data = Paths.get(env("VECTOR_DATA_DIR", "data-store"));
        Files.createDirectories(data);
        String token = System.getenv("VECTOR_CURATOR_TOKEN");
        String databaseUrl = System.getenv("DATABASE_URL");
        String databaseUser = System.getenv("DATABASE_USER");
        String databasePassword = System.getenv("DATABASE_PASSWORD");
        String webDir = System.getenv("VECTOR_WEB_DIR");
        Path webRoot = webDir == null || webDir.isBlank() ? null : Paths.get(webDir);
        ApiServer server = new ApiServer(data, token, databaseUrl, databaseUser, databasePassword, webRoot).start(host, port);
        System.out.println("Vector API listening on http://" + host + ":" + server.port() + "/api/v1/health");
        System.out.println("Data folder: " + data.toAbsolutePath());
        if (!server.service().curatorEnabled()) {
            System.out.println("Curator actions are disabled (set VECTOR_CURATOR_TOKEN, at least "
                    + VectorService.MIN_TOKEN_LENGTH + " characters, to enable).");
        } else {
            System.out.println("Curator actions are enabled.");
        }
        System.out.println(databaseUrl == null || databaseUrl.isBlank() ? "Storage: local JSON files." : "Storage: PostgreSQL.");
        System.out.println("WARNING: profile IDs are not authentication; do not store sensitive information.");
        Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
    }

    private static String env(String key, String fallback) {
        String v = System.getenv(key);
        return v == null || v.isBlank() ? fallback : v;
    }
}

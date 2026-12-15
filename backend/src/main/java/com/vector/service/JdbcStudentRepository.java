package com.vector.service;

import com.vector.json.Json;
import com.vector.model.Student;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

/** PostgreSQL-backed profile storage. The profile payload uses the same versioned codec as local JSON storage. */
public final class JdbcStudentRepository implements StudentRepository {
    private final String jdbcUrl;
    private final String user;
    private final String password;

    public JdbcStudentRepository(String url, String user, String password) {
        DatabaseConfig config = parseDatabaseUrl(url);
        this.jdbcUrl = config.jdbcUrl();
        this.user = user == null || user.isBlank() ? config.user() : user;
        this.password = password == null || password.isBlank() ? config.password() : password;
        initialize();
    }

    /**
     * Neon supplies postgresql://user:password@host/database URLs. JDBC expects
     * credentials separately, so strip URL user-info and pass it to DriverManager.
     */
    private static DatabaseConfig parseDatabaseUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("DATABASE_URL is required");
        }

        String uriValue;
        if (value.startsWith("jdbc:postgresql://")) {
            uriValue = value.substring("jdbc:".length());
        } else if (value.startsWith("postgresql://")) {
            uriValue = value;
        } else if (value.startsWith("postgres://")) {
            uriValue = "postgresql://" + value.substring("postgres://".length());
        } else {
            throw new IllegalArgumentException("DATABASE_URL must be a PostgreSQL connection URL");
        }

        try {
            URI uri = URI.create(uriValue);
            String authority = uri.getRawAuthority();
            if (authority == null || uri.getHost() == null) {
                throw new IllegalArgumentException("DATABASE_URL must include a valid PostgreSQL host");
            }

            String parsedUser = null;
            String parsedPassword = null;
            int at = authority.lastIndexOf('@');
            if (at >= 0) {
                String userInfo = authority.substring(0, at);
                authority = authority.substring(at + 1);
                int colon = userInfo.indexOf(':');
                parsedUser = decodeUrlPart(colon < 0 ? userInfo : userInfo.substring(0, colon));
                if (colon >= 0) parsedPassword = decodeUrlPart(userInfo.substring(colon + 1));
            }

            String jdbcUrl = "jdbc:postgresql://" + authority
                    + (uri.getRawPath() == null ? "" : uri.getRawPath())
                    + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
            return new DatabaseConfig(jdbcUrl, parsedUser, parsedPassword);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid PostgreSQL DATABASE_URL", e);
        }
    }

    private static String decodeUrlPart(String value) {
        // URLDecoder treats '+' as a space; in URI user-info it is a literal plus.
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    private record DatabaseConfig(String jdbcUrl, String user, String password) {}

    private Connection connect() throws SQLException {
        if (user == null) return DriverManager.getConnection(jdbcUrl);
        return DriverManager.getConnection(jdbcUrl, user, password == null ? "" : password);
    }

    private void initialize() {
        try (Connection c = connect(); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS vector_profiles (profile_id CHAR(32) PRIMARY KEY, profile_json TEXT NOT NULL, updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW())");
        } catch (SQLException e) {
            throw new IllegalStateException("Could not initialize PostgreSQL profile storage", e);
        }
    }

    @Override public boolean exists(ProfileId id) {
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement("SELECT 1 FROM vector_profiles WHERE profile_id = ?")) {
            p.setString(1, id.value());
            try (ResultSet r = p.executeQuery()) { return r.next(); }
        } catch (SQLException e) { throw new IllegalStateException("Could not check profile", e); }
    }

    @Override public Optional<Student> find(ProfileId id) {
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement("SELECT profile_json FROM vector_profiles WHERE profile_id = ?")) {
            p.setString(1, id.value());
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return Optional.empty();
                return Optional.of(StudentCodec.decode(Json.parseObject(r.getString(1))));
            }
        } catch (SQLException | RuntimeException e) { throw new IllegalStateException("Could not load profile", e); }
    }

    @Override public void save(ProfileId id, Student student) {
        String json = Json.write(StudentCodec.encode(student));
        String sql = "INSERT INTO vector_profiles(profile_id, profile_json, updated_at) VALUES (?, ?, NOW()) "
                + "ON CONFLICT(profile_id) DO UPDATE SET profile_json = EXCLUDED.profile_json, updated_at = NOW()";
        try (Connection c = connect(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, id.value()); p.setString(2, json); p.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException("Could not save profile", e); }
    }
}

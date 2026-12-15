package com.vector.service;

import com.vector.json.Json;
import com.vector.model.Student;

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
        this.jdbcUrl = toJdbcUrl(url);
        this.user = user == null || user.isBlank() ? null : user;
        this.password = password == null || password.isBlank() ? null : password;
        initialize();
    }

    private static String toJdbcUrl(String value) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("DATABASE_URL is required");
        if (value.startsWith("jdbc:postgresql://")) return value;
        if (value.startsWith("postgresql://")) return "jdbc:" + value;
        if (value.startsWith("postgres://")) return "jdbc:postgresql://" + value.substring("postgres://".length());
        throw new IllegalArgumentException("DATABASE_URL must be a PostgreSQL connection URL");
    }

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

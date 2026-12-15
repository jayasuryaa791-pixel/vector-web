package com.vector.service;

import com.vector.json.Json;
import com.vector.model.Student;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/**
 * PROTOTYPE storage: one JSON file per profile in a single folder.
 *
 * <p>Safe against path traversal: a {@link ProfileId} can only be 32 hex
 * characters, and every resolved path is checked to stay directly inside the
 * storage folder. Symbolic links are refused. Writes go to a temporary file
 * first and are then moved into place, so a crash cannot leave a half-written
 * profile.
 *
 * <p>Not suitable for public deployment: no encryption, no backups, no
 * multi-server support. Replace with a database.
 */
public class JsonFileStudentRepository implements StudentRepository {
    private final Path dir;
    private final Object lock = new Object();

    public JsonFileStudentRepository(Path dir) {
        try {
            Files.createDirectories(dir);
            this.dir = dir.toRealPath();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot use storage folder " + dir, e);
        }
    }

    public Path getDirectory() {
        return dir;
    }

    Path fileFor(ProfileId id) {
        Path p = dir.resolve(id.value() + ".json").normalize();
        if (!dir.equals(p.getParent())) {
            throw new ValidationException("invalid_profile_id", "Profile id resolves outside the storage folder");
        }
        return p;
    }

    @Override
    public boolean exists(ProfileId id) {
        Path p = fileFor(id);
        return Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS);
    }

    @Override
    public Optional<Student> find(ProfileId id) {
        Path p = fileFor(id);
        synchronized (lock) {
            if (!Files.exists(p, LinkOption.NOFOLLOW_LINKS)) {
                return Optional.empty();
            }
            if (!Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)) {
                throw new IllegalStateException("Profile path is not a regular file");
            }
            try {
                String text = Files.readString(p, StandardCharsets.UTF_8);
                return Optional.of(StudentCodec.decode(Json.parseObject(text)));
            } catch (IOException e) {
                throw new UncheckedIOException("Could not read profile", e);
            } catch (RuntimeException e) {
                throw new IllegalStateException("Stored profile " + id + " is damaged: " + e.getMessage(), e);
            }
        }
    }

    @Override
    public void save(ProfileId id, Student student) {
        Path p = fileFor(id);
        String text = Json.write(StudentCodec.encode(student));
        synchronized (lock) {
            try {
                Path tmp = Files.createTempFile(dir, "profile-", ".tmp");
                Files.writeString(tmp, text, StandardCharsets.UTF_8);
                try {
                    Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Could not save profile", e);
            }
        }
    }
}

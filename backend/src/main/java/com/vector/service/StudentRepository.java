package com.vector.service;

import com.vector.model.Student;

import java.util.Optional;

/**
 * Where student profiles are kept. The web prototype stores JSON files; a
 * database-backed implementation can replace it without touching the service.
 */
public interface StudentRepository {
    Optional<Student> find(ProfileId id);

    void save(ProfileId id, Student student);

    boolean exists(ProfileId id);
}

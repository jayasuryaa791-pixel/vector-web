package com.vector.data;

import com.vector.model.Student;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Persistence boundary. The UI and engine only see this interface, so the
 * storage technology (files today, SQLite later) can change without touching them.
 */
public interface DataStore {

    Optional<Student> loadStudent();

    void saveStudent(Student student);

    Optional<Path> loadSnapshotPath();

    void saveSnapshotPath(Path path);

    void clearAll();

    /** Human-readable description of where data lives, for the Data screen. */
    String describeLocation();
}

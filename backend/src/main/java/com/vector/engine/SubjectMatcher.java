package com.vector.engine;

import com.vector.data.Catalog;
import com.vector.model.Role;
import com.vector.model.Student;
import com.vector.model.Subject;

import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Fit based on how the student found the VTU subjects this role relies on,
 * relative to how they found their subjects in general. Neutral when there is no evidence.
 */
public class SubjectMatcher extends RoleMatcher {
    private static final double NEUTRAL = 0.5;
    private final Catalog catalog;

    public SubjectMatcher(Catalog catalog, double weight) {
        super("Subjects you've studied", weight);
        this.catalog = catalog;
    }

    @Override
    public double score(Student student, Role role) {
        double sum = 0;
        int rated = 0;
        for (Subject s : catalog.subjectsFeeding(role.getId())) {
            OptionalDouble r = student.getSubjectRating(s.getId());
            if (r.isPresent()) {
                sum += r.getAsDouble();
                rated++;
            }
        }
        if (rated == 0) {
            return NEUTRAL;
        }
        // Compare with how the student rated subjects overall: enjoying every subject
        // equally says nothing about which role suits them.
        double overall = student.getSubjectRatings().values().stream().mapToDouble(Double::doubleValue).average().orElse(NEUTRAL);
        return clamp(NEUTRAL + (sum / rated - overall));
    }

    /** Number of rated subjects that feed this role. */
    public int evidence(Student student, Role role) {
        return (int) catalog.subjectsFeeding(role.getId()).stream()
                .filter(s -> student.getSubjectRating(s.getId()).isPresent()).count();
    }

    @Override
    public String explain(Student student, Role role, double score) {
        if (score <= NEUTRAL + 0.1) {
            return "";
        }
        List<String> liked = catalog.subjectsFeeding(role.getId()).stream()
                .filter(s -> student.getSubjectRating(s.getId()).orElse(0) >= 0.9)
                .sorted(Comparator.comparing(Subject::getSemester))
                .map(Subject::getName)
                .limit(2)
                .toList();
        if (liked.isEmpty()) {
            return "";
        }
        return "You enjoyed " + String.join(" and ", liked) + ", which this role builds on directly.";
    }
}

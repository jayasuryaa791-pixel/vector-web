package com.vector.engine;

import com.vector.model.Role;
import com.vector.model.Student;

/**
 * One way of judging how well a role fits a student. The recommendation engine
 * combines several matchers without knowing how any of them work.
 */
public abstract class RoleMatcher {
    private final String label;
    private final double weight;

    protected RoleMatcher(String label, double weight) {
        if (weight <= 0) {
            throw new IllegalArgumentException("Weight must be positive");
        }
        this.label = label;
        this.weight = weight;
    }

    public String getLabel() {
        return label;
    }

    public double getWeight() {
        return weight;
    }

    /** A score between 0 and 1. */
    public abstract double score(Student student, Role role);

    /** A short, human reason for the score, or an empty string if there is nothing worth saying. */
    public abstract String explain(Student student, Role role, double score);

    protected static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }
}

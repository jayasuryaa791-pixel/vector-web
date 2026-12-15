package com.vector.engine;

import com.vector.model.Role;
import com.vector.model.Student;

/** Fit based on whether the role is a common path from the student's branch. */
public class BranchMatcher extends RoleMatcher {

    public BranchMatcher(double weight) {
        super("Branch fit", weight);
    }

    @Override
    public double score(Student student, Role role) {
        return role.suits(student.getBranch()) ? 1.0 : 0.4;
    }

    @Override
    public String explain(Student student, Role role, double score) {
        return role.suits(student.getBranch())
                ? ""
                : "Less common from " + student.getBranch().getCode() + ", but reachable with focused effort.";
    }
}

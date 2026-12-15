package com.vector.engine;

import com.vector.model.Role;
import com.vector.model.Student;

/**
 * A small nudge from the curated demand rating. It is deliberately a minor
 * weight and is labelled as an editorial judgement: the app has no live hiring
 * data, so it must not pretend to measure the job market.
 */
public class DemandMatcher extends RoleMatcher {

    public DemandMatcher(double weight) {
        super("Editorial demand", weight);
    }

    @Override
    public double score(Student student, Role role) {
        return role.getDemand().getWeight();
    }

    @Override
    public String explain(Student student, Role role, double score) {
        return "";
    }
}

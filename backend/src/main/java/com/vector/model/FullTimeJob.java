package com.vector.model;

import java.time.LocalDate;
import java.util.List;

public class FullTimeJob extends Opportunity {
    private static final int FINAL_YEAR_START = 7;
    private final int experienceYears;

    public FullTimeJob(String id, String title, String organisation, String roleId, String location, WorkMode mode,
                       List<String> skills, String window, LocalDate postedOn, boolean sample, int experienceYears) {
        super(id, title, organisation, roleId, location, mode, skills, window, postedOn, sample);
        this.experienceYears = experienceYears;
    }

    @Override
    public String getKind() {
        return "Full-time job";
    }

    @Override
    public String getDetail() {
        return experienceYears == 0 ? "Graduate role for final-year students"
                : "Full-time role, " + experienceYears + "+ years of experience";
    }

    @Override
    public String getRequirementLabel() {
        return experienceYears == 0 ? "Final year" : experienceYears + "+ yrs exp";
    }

    @Override
    public Eligibility checkEligibility(Student student) {
        if (experienceYears > 0) {
            return Eligibility.notYet("Needs " + experienceYears + "+ years of experience. Shown so you can see "
                    + "where this role leads and which skills it builds on.");
        }
        if (student.getSemester() >= FINAL_YEAR_START) {
            return Eligibility.open("Graduate hiring is open to final-year students like you.");
        }
        return Eligibility.notYet("Graduate hiring opens in final year (semester " + FINAL_YEAR_START
                + "). The skills listed are what to build until then.");
    }
}

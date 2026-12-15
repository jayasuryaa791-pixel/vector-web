package com.vector.model;

import java.time.LocalDate;
import java.util.List;

public class Internship extends Opportunity {
    private final int minSemester;
    private final int durationMonths;

    public Internship(String id, String title, String organisation, String roleId, String location, WorkMode mode,
                      List<String> skills, String window, LocalDate postedOn, boolean sample,
                      int minSemester, int durationMonths) {
        super(id, title, organisation, roleId, location, mode, skills, window, postedOn, sample);
        this.minSemester = minSemester;
        this.durationMonths = durationMonths;
    }

    @Override
    public String getKind() {
        return "Internship";
    }

    @Override
    public String getDetail() {
        return durationMonths + "-month internship, open from semester " + minSemester;
    }

    @Override
    public String getRequirementLabel() {
        return "Sem " + minSemester + "+";
    }

    @Override
    public Eligibility checkEligibility(Student student) {
        if (student.getSemester() >= minSemester) {
            return Eligibility.open("You're in semester " + student.getSemester()
                    + ". This internship accepts students from semester " + minSemester + " onwards.");
        }
        int wait = minSemester - student.getSemester();
        return Eligibility.notYet("Opens from semester " + minSemester + ", " + wait
                + (wait == 1 ? " semester" : " semesters") + " away. Use it as a target for the skills listed.");
    }
}

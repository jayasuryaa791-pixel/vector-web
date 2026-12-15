package com.vector.model;

import java.time.LocalDate;
import java.util.List;

public class Hackathon extends Opportunity {
    private final int minSemester;
    private final int maxTeamSize;

    public Hackathon(String id, String title, String organisation, String roleId, String location, WorkMode mode,
                     List<String> skills, String window, LocalDate postedOn, boolean sample,
                     int minSemester, int maxTeamSize) {
        super(id, title, organisation, roleId, location, mode, skills, window, postedOn, sample);
        this.minSemester = Math.max(1, minSemester);
        this.maxTeamSize = maxTeamSize;
    }

    @Override
    public String getKind() {
        return "Hackathon";
    }

    @Override
    public String getDetail() {
        return "Teams of up to " + maxTeamSize + (minSemester <= 1 ? ", open to every semester"
                : ", from semester " + minSemester);
    }

    @Override
    public String getRequirementLabel() {
        return minSemester <= 1 ? "All semesters" : "Sem " + minSemester + "+";
    }

    @Override
    public Eligibility checkEligibility(Student student) {
        if (student.getSemester() >= minSemester) {
            return Eligibility.open("Hackathons are one of the fastest ways to test a role. Form a team of up to "
                    + maxTeamSize + " and build something.");
        }
        return Eligibility.notYet("Open from semester " + minSemester + ".");
    }
}

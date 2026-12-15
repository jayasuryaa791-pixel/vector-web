package com.vector.model;

import java.time.LocalDate;
import java.util.List;

public class OpenSourceProgram extends Opportunity {
    private final int minSemester;
    private final boolean stipended;

    public OpenSourceProgram(String id, String title, String organisation, String roleId, String location,
                             WorkMode mode, List<String> skills, String window, LocalDate postedOn, boolean sample,
                             int minSemester, boolean stipended) {
        super(id, title, organisation, roleId, location, mode, skills, window, postedOn, sample);
        this.minSemester = Math.max(1, minSemester);
        this.stipended = stipended;
    }

    @Override
    public String getKind() {
        return "Open source";
    }

    @Override
    public String getDetail() {
        return (stipended ? "Stipended programme" : "Unpaid contribution programme")
                + ", recommended from semester " + minSemester;
    }

    @Override
    public String getRequirementLabel() {
        return minSemester <= 1 ? "All semesters" : "Sem " + minSemester + "+";
    }

    @Override
    public Eligibility checkEligibility(Student student) {
        if (student.getSemester() >= minSemester) {
            return Eligibility.open("You can start contributing now. Pick a project, read its contributor "
                    + "guide and make a small first pull request.");
        }
        return Eligibility.notYet("Most contributors start around semester " + minSemester
                + ", once they're comfortable with Git and one language.");
    }
}

package com.vector.model;

import java.time.LocalDate;
import java.util.List;

/**
 * A recurring public programme or contest (for example GSoC or ICPC). Its rules
 * come from the official page, so eligibility here only says whether the semester
 * makes sense; the official rules always decide.
 */
public class Programme extends Opportunity {
    private final String kindLabel;
    private final String detail;
    private final int suggestedFromSemester;

    public Programme(String id, String title, String organisation, String roleId, WorkMode mode,
                     List<String> skills, String kindLabel, String detail, int suggestedFromSemester) {
        super(id, title, organisation, roleId, "", mode, skills, "", (LocalDate) null, false);
        this.kindLabel = kindLabel;
        this.detail = detail;
        this.suggestedFromSemester = Math.max(1, suggestedFromSemester);
    }

    @Override
    public String getKind() {
        return kindLabel;
    }

    @Override
    public String getDetail() {
        return detail;
    }

    @Override
    public String getRequirementLabel() {
        return "See official rules";
    }

    @Override
    public Eligibility checkEligibility(Student student) {
        String rules = getProvenance().eligibility().isEmpty() ? ""
                : " Official rules: " + getProvenance().eligibility();
        if (student.getSemester() >= suggestedFromSemester) {
            return Eligibility.open("Worth preparing for now." + rules);
        }
        return Eligibility.notYet("Most students are ready for this from around semester " + suggestedFromSemester
                + ". Use it as a target." + rules);
    }
}

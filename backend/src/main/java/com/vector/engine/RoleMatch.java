package com.vector.engine;

import com.vector.model.Role;

import java.util.List;
import java.util.Map;

/**
 * The result of matching one role against a student: how well the work fits,
 * why, what might not suit them, which skills are missing, how much to trust the
 * result, and which related roles are worth a look.
 */
public record RoleMatch(Role role, double score, Map<String, Double> breakdown, List<String> reasons,
                        List<String> concerns, List<SkillGap> gaps, double readiness,
                        Confidence confidence, String confidenceReason, List<Role> alternatives) {

    public RoleMatch {
        breakdown = Map.copyOf(breakdown);
        reasons = List.copyOf(reasons);
        concerns = List.copyOf(concerns);
        gaps = List.copyOf(gaps);
        alternatives = List.copyOf(alternatives);
    }

    public FitBand band() {
        return FitBand.of(score);
    }

    RoleMatch with(Confidence c, String why, List<Role> alts) {
        return new RoleMatch(role, score, breakdown, reasons, concerns, gaps, readiness, c, why, alts);
    }
}

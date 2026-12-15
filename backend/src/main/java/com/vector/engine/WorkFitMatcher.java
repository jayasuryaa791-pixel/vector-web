package com.vector.engine;

import com.vector.model.Role;
import com.vector.model.Student;
import com.vector.model.WorkTrait;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Compares the kind of work a student said they prefer with the kind of work a
 * role actually involves. Traits that matter most to the role count most, and a
 * trait the student was never asked about is left out rather than guessed.
 */
public class WorkFitMatcher extends RoleMatcher {

    public WorkFitMatcher(double weight) {
        super("Kind of work", weight);
    }

    @Override
    public double score(Student student, Role role) {
        if (!student.hasAssessment()) {
            return 0;
        }
        double diff = 0;
        double weights = 0;
        for (WorkTrait t : WorkTrait.values()) {
            OptionalDouble s = student.getTrait(t);
            if (s.isEmpty()) {
                continue;
            }
            double r = role.trait(t);
            double w = 0.5 + r;
            diff += w * Math.abs(s.getAsDouble() - r);
            weights += w;
        }
        double traitFit = weights == 0 ? 0.5 : 1 - diff / weights;
        return clamp(0.8 * traitFit + 0.2 * student.getDomainAffinity(role.getDomain()));
    }

    @Override
    public String explain(Student student, Role role, double score) {
        List<WorkTrait> shared = sharedTraits(student, role);
        if (shared.isEmpty()) {
            return "";
        }
        if (shared.size() == 1) {
            return "Your answers favoured " + shared.get(0).getLabel().toLowerCase() + ", and in this role "
                    + shared.get(0).getRoleSentence() + ".";
        }
        return "Your answers favoured " + shared.get(0).getLabel().toLowerCase() + " and "
                + shared.get(1).getLabel().toLowerCase() + ", both central to this role.";
    }

    /** Traits this role relies on that the student also preferred, strongest first. */
    public static List<WorkTrait> sharedTraits(Student student, Role role) {
        List<WorkTrait> out = new ArrayList<>();
        for (WorkTrait t : WorkTrait.values()) {
            if (role.trait(t) >= 0.6 && student.getTrait(t).orElse(0) >= 0.55) {
                out.add(t);
            }
        }
        out.sort(Comparator.comparingDouble((WorkTrait t) -> role.trait(t) * student.getTrait(t).orElse(0)).reversed());
        return out;
    }

    /** Honest reasons the role may not suit the student, based on clear mismatches. */
    public static List<String> concerns(Student student, Role role) {
        List<String> out = new ArrayList<>();
        for (WorkTrait t : WorkTrait.values()) {
            OptionalDouble s = student.getTrait(t);
            if (s.isEmpty()) {
                continue;
            }
            double r = role.trait(t);
            if (r >= 0.7 && s.getAsDouble() <= 0.3) {
                out.add("In this role " + t.getRoleSentence() + ", and your answers leaned away from that.");
            } else if (r <= 0.2 && s.getAsDouble() >= 0.7) {
                out.add("You seem to enjoy " + t.getLabel().toLowerCase() + ", which this role offers little of.");
            }
        }
        return out;
    }
}

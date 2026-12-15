package com.vector.assessment;

import com.vector.model.Domain;
import com.vector.model.SkillArea;
import com.vector.model.WorkTrait;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

/**
 * Collects the evidence from one sitting of the assessment. Scores are kept as
 * averages over the questions that could have shown them, so a trait no question
 * touched stays unknown instead of looking like a zero, and nothing is rescaled
 * to make the strongest answer look like 100%.
 */
public class ScoreSheet {
    private final Map<Domain, Double> domainSum = new EnumMap<>(Domain.class);
    private final Map<Domain, Integer> domainAsked = new EnumMap<>(Domain.class);
    private final Map<WorkTrait, Double> traitSum = new EnumMap<>(WorkTrait.class);
    private final Map<WorkTrait, Integer> traitAsked = new EnumMap<>(WorkTrait.class);
    private final Map<SkillArea, Integer> skills = new EnumMap<>(SkillArea.class);
    private final Map<String, Double> subjectRatings = new HashMap<>();
    private Integer weeklyHours;

    /** Records that a question offered a chance to show interest in this domain. */
    public void askedDomain(Domain d) {
        domainAsked.merge(d, 1, Integer::sum);
    }

    public void addDomain(Domain domain, double amount) {
        domainSum.merge(domain, amount, Double::sum);
    }

    /** Records that a question offered a chance to show this trait. */
    public void askedTrait(WorkTrait t) {
        traitAsked.merge(t, 1, Integer::sum);
    }

    public void addTrait(WorkTrait trait, double amount) {
        traitSum.merge(trait, amount, Double::sum);
    }

    public void setSkill(SkillArea area, int level) {
        if (level < 0 || level > SkillArea.MAX_LEVEL) {
            throw new IllegalArgumentException("Skill level must be 0-3");
        }
        skills.put(area, level);
    }

    public void rateSubject(String subjectId, double rating) {
        subjectRatings.put(subjectId, rating);
    }

    public void setWeeklyHours(int hours) {
        if (hours < 1 || hours > 40) {
            throw new IllegalArgumentException("Weekly hours must be 1-40");
        }
        this.weeklyHours = hours;
    }

    public OptionalInt getWeeklyHours() {
        return weeklyHours == null ? OptionalInt.empty() : OptionalInt.of(weeklyHours);
    }

    /** Average evidence for each trait that was asked about, clamped to 0..1. */
    public Map<WorkTrait, Double> traitScores() {
        Map<WorkTrait, Double> out = new EnumMap<>(WorkTrait.class);
        for (Map.Entry<WorkTrait, Integer> e : traitAsked.entrySet()) {
            double avg = traitSum.getOrDefault(e.getKey(), 0.0) / e.getValue();
            out.put(e.getKey(), Math.max(0, Math.min(1, avg)));
        }
        return out;
    }

    public Map<WorkTrait, Integer> traitEvidence() {
        return Collections.unmodifiableMap(traitAsked);
    }

    public Map<Domain, Double> domainScores() {
        Map<Domain, Double> out = new EnumMap<>(Domain.class);
        for (Map.Entry<Domain, Integer> e : domainAsked.entrySet()) {
            double avg = domainSum.getOrDefault(e.getKey(), 0.0) / e.getValue();
            out.put(e.getKey(), Math.max(0, Math.min(1, avg)));
        }
        return out;
    }

    public Map<SkillArea, Integer> getSkills() {
        return Collections.unmodifiableMap(skills);
    }

    public Map<String, Double> getSubjectRatings() {
        return Collections.unmodifiableMap(subjectRatings);
    }
}

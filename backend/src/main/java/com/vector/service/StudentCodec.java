package com.vector.service;

import com.vector.model.Branch;
import com.vector.model.Domain;
import com.vector.model.SkillArea;
import com.vector.model.Student;
import com.vector.model.WorkTrait;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts a {@link Student} to and from plain maps for storage. Uses only the
 * Student's public methods, so its validation rules apply when loading too: a
 * damaged or tampered file fails loudly instead of creating an invalid student.
 */
public final class StudentCodec {
    public static final int FORMAT_VERSION = 1;

    private StudentCodec() {
    }

    public static Map<String, Object> encode(Student s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("formatVersion", FORMAT_VERSION);
        m.put("name", s.getName());
        m.put("branch", s.getBranch().name());
        m.put("semester", s.getSemester());
        m.put("weeklyHours", s.getWeeklyHours());
        m.put("assessedOn", s.getAssessedOn().map(LocalDate::toString).orElse(null));
        m.put("traits", enumMap(s.getTraits()));
        m.put("traitEvidence", enumMap(s.getTraitEvidenceMap()));
        m.put("domains", enumMap(s.getDomainAffinities()));
        m.put("subjects", new LinkedHashMap<>(s.getSubjectRatings()));
        m.put("skills", enumMap(s.getSkills()));
        m.put("tracked", new ArrayList<>(s.getTrackedRoles()));
        m.put("stagesDone", sorted(s.getCompletedStages()));
        m.put("criteria", sorted(s.getTickedCriteria()));
        m.put("recentResources", new ArrayList<>(s.getRecentResources()));
        m.put("saved", sorted(s.getSavedOpportunities()));
        return m;
    }

    public static Student decode(Map<String, Object> m) {
        Object version = m.get("formatVersion");
        if (!(version instanceof Long ver) || ver != FORMAT_VERSION) {
            throw new IllegalArgumentException("Unsupported profile format");
        }
        Student s = new Student(str(m, "name"), Branch.valueOf(str(m, "branch")), (int) num(m, "semester"));
        s.setWeeklyHours((int) num(m, "weeklyHours"));
        Object assessed = m.get("assessedOn");
        if (assessed != null) {
            Map<WorkTrait, Double> traits = new EnumMap<>(WorkTrait.class);
            map(m, "traits").forEach((k, v) -> traits.put(WorkTrait.valueOf(k), unit(v)));
            Map<WorkTrait, Integer> evidence = new EnumMap<>(WorkTrait.class);
            map(m, "traitEvidence").forEach((k, v) -> evidence.put(WorkTrait.valueOf(k), (int) toLong(v)));
            Map<Domain, Double> domains = new EnumMap<>(Domain.class);
            map(m, "domains").forEach((k, v) -> domains.put(Domain.valueOf(k), unit(v)));
            Map<String, Double> subjects = new HashMap<>();
            map(m, "subjects").forEach((k, v) -> subjects.put(k, unit(v)));
            s.restoreAssessment(traits, evidence, domains, subjects, LocalDate.parse((String) assessed));
        }
        map(m, "skills").forEach((k, v) -> s.setSkill(SkillArea.valueOf(k), (int) toLong(v)));
        for (String id : list(m, "tracked")) {
            s.track(id);
        }
        list(m, "stagesDone").forEach(id -> s.setStageDone(id, true));
        list(m, "criteria").forEach(k -> s.setCriterionTicked(k, true));
        List<String> recent = new ArrayList<>(list(m, "recentResources"));
        Collections.reverse(recent);
        recent.forEach(s::noteResourceOpened);
        list(m, "saved").forEach(s::toggleSaved);
        return s;
    }

    private static <E extends Enum<E>, V> Map<String, Object> enumMap(Map<E, V> in) {
        Map<String, Object> out = new LinkedHashMap<>();
        in.forEach((k, v) -> out.put(k.name(), v));
        return out;
    }

    private static List<String> sorted(java.util.Set<String> set) {
        List<String> l = new ArrayList<>(set);
        Collections.sort(l);
        return l;
    }

    private static String str(Map<String, Object> m, String key) {
        if (!(m.get(key) instanceof String v)) {
            throw new IllegalArgumentException("Profile field '" + key + "' is missing or not text");
        }
        return v;
    }

    private static long num(Map<String, Object> m, String key) {
        return toLong(m.get(key));
    }

    private static long toLong(Object v) {
        if (!(v instanceof Long l)) {
            throw new IllegalArgumentException("Expected a whole number in profile");
        }
        return l;
    }

    private static double unit(Object v) {
        double d = v instanceof Long l ? l : v instanceof Double x ? x : Double.NaN;
        if (!(d >= 0 && d <= 1)) {
            throw new IllegalArgumentException("Expected a number between 0 and 1 in profile");
        }
        return d;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v == null) {
            return Map.of();
        }
        if (!(v instanceof Map)) {
            throw new IllegalArgumentException("Profile field '" + key + "' must be an object");
        }
        return (Map<String, Object>) v;
    }

    private static List<String> list(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v == null) {
            return List.of();
        }
        if (!(v instanceof List<?> l) || !l.stream().allMatch(x -> x instanceof String)) {
            throw new IllegalArgumentException("Profile field '" + key + "' must be a list of text");
        }
        return l.stream().map(x -> (String) x).toList();
    }
}

package com.vector.data;

import com.vector.model.Branch;
import com.vector.model.Domain;
import com.vector.model.SkillArea;
import com.vector.model.WorkTrait;
import com.vector.model.Student;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Collectors;

/** Stores the student profile as a small properties file in the user's home folder. */
public class FileDataStore implements DataStore {
    private static final String FILE_NAME = "profile.properties";
    private final Path dir;
    private final Path file;

    public FileDataStore() {
        this(Paths.get(System.getProperty("vector.home",
                Paths.get(System.getProperty("user.home"), ".vector").toString())));
    }

    public FileDataStore(Path dir) {
        this.dir = dir;
        this.file = dir.resolve(FILE_NAME);
    }

    @Override
    public Optional<Student> loadStudent() {
        Properties p = read();
        String name = p.getProperty("name");
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        try {
            Student s = new Student(name, Branch.valueOf(p.getProperty("branch", "CSE")),
                    Integer.parseInt(p.getProperty("semester", "1")));
            String assessed = p.getProperty("assessedOn", "");
            if (!assessed.isBlank()) {
                Map<Domain, Double> domains = new EnumMap<>(Domain.class);
                decodeMap(p.getProperty("domains", "")).forEach((k, v) -> domains.put(Domain.valueOf(k), v));
                Map<WorkTrait, Double> traits = new EnumMap<>(WorkTrait.class);
                decodeMap(p.getProperty("traits", "")).forEach((k, v) -> traits.put(WorkTrait.valueOf(k), v));
                Map<WorkTrait, Integer> evidence = new EnumMap<>(WorkTrait.class);
                decodeMap(p.getProperty("traitEvidence", "")).forEach((k, v) -> evidence.put(WorkTrait.valueOf(k), v.intValue()));
                s.restoreAssessment(traits, evidence, domains,
                        decodeMap(p.getProperty("subjects", "")), LocalDate.parse(assessed));
            }
            decodeMap(p.getProperty("skills", "")).forEach((k, v) -> s.setSkill(SkillArea.valueOf(k), v.intValue()));
            s.setWeeklyHours(Integer.parseInt(p.getProperty("weeklyHours", String.valueOf(Student.DEFAULT_WEEKLY_HOURS))));
            for (String id : list(p.getProperty("tracked", ""))) {
                s.track(id);
            }
            for (String id : list(p.getProperty("stagesDone", ""))) {
                s.setStageDone(id, true);
            }
            for (String key : list(p.getProperty("criteria", ""))) {
                s.setCriterionTicked(key, true);
            }
            java.util.List<String> recent = new java.util.ArrayList<>(list(p.getProperty("recent", "")));
            java.util.Collections.reverse(recent);
            recent.forEach(s::noteResourceOpened);
            for (String id : list(p.getProperty("saved", ""))) {
                s.toggleSaved(id);
            }
            return Optional.of(s);
        } catch (RuntimeException e) {
            // A damaged profile should never stop the app from starting.
            System.err.println("Could not read profile, starting fresh: " + e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void saveStudent(Student s) {
        Properties p = read();
        p.setProperty("name", s.getName());
        p.setProperty("branch", s.getBranch().name());
        p.setProperty("semester", Integer.toString(s.getSemester()));
        p.setProperty("assessedOn", s.getAssessedOn().map(LocalDate::toString).orElse(""));
        p.remove("roles");
        p.remove("completed");
        p.setProperty("weeklyHours", Integer.toString(s.getWeeklyHours()));
        Map<String, Double> traits = new HashMap<>();
        s.getTraits().forEach((k, v) -> traits.put(k.name(), v));
        p.setProperty("traits", encodeMap(traits));
        Map<String, Double> evidence = new HashMap<>();
        s.getTraitEvidenceMap().forEach((k, v) -> evidence.put(k.name(), v.doubleValue()));
        p.setProperty("traitEvidence", encodeMap(evidence));
        Map<String, Double> skills = new HashMap<>();
        s.getSkills().forEach((k, v) -> skills.put(k.name(), v.doubleValue()));
        p.setProperty("skills", encodeMap(skills));
        Map<String, Double> domains = new HashMap<>();
        s.getDomainAffinities().forEach((k, v) -> domains.put(k.name(), v));
        p.setProperty("domains", encodeMap(domains));
        p.setProperty("subjects", encodeMap(s.getSubjectRatings()));
        p.setProperty("tracked", String.join(",", s.getTrackedRoles()));
        p.setProperty("stagesDone", String.join(",", s.getCompletedStages()));
        p.setProperty("criteria", String.join(",", s.getTickedCriteria()));
        p.setProperty("recent", String.join(",", s.getRecentResources()));
        p.setProperty("saved", String.join(",", s.getSavedOpportunities()));
        write(p);
    }

    @Override
    public Optional<Path> loadSnapshotPath() {
        String v = read().getProperty("snapshot", "");
        return v.isBlank() ? Optional.empty() : Optional.of(Paths.get(v));
    }

    @Override
    public void saveSnapshotPath(Path path) {
        Properties p = read();
        p.setProperty("snapshot", path == null ? "" : path.toAbsolutePath().toString());
        write(p);
    }

    @Override
    public void clearAll() {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public String describeLocation() {
        return file.toAbsolutePath().toString();
    }

    private Properties read() {
        Properties p = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                p.load(r);
            } catch (IOException e) {
                System.err.println("Could not read " + file + ": " + e.getMessage());
            }
        }
        return p;
    }

    private void write(Properties p) {
        try {
            Files.createDirectories(dir);
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                p.store(w, "Vector profile");
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save profile to " + file, e);
        }
    }

    private static String encodeMap(Map<String, Double> map) {
        return map.entrySet().stream()
                .map(e -> e.getKey() + "=" + Double.toString(e.getValue()))
                .collect(Collectors.joining(";"));
    }

    private static Map<String, Double> decodeMap(String text) {
        Map<String, Double> map = new HashMap<>();
        for (String part : text.split(";")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                map.put(part.substring(0, eq), Double.parseDouble(part.substring(eq + 1)));
            }
        }
        return map;
    }

    private static java.util.List<String> list(String text) {
        return Arrays.stream(text.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
    }
}

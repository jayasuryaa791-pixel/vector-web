package com.vector.roadmap;

import com.vector.model.SkillArea;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * All learning resources, stages and per-role paths, loaded from a plain-text
 * file so the content can be reviewed and corrected without touching code.
 * Loading fails loudly if a stage references an unknown resource or prerequisite,
 * or if a path orders a stage before one of its prerequisites.
 */
public final class RoadmapLibrary {
    /** Date on which every URL in the bundled library was opened and checked. */
    public static final LocalDate VERIFIED_ON = LocalDate.of(2026, 12, 15);
    private static final String RESOURCE_FILE = "/com/vector/data/roadmaps.txt";

    private final Map<String, LearningResource> resources;
    private final Map<String, RoadmapStage> stages;
    private final Map<String, List<RoadmapStage>> paths;

    private RoadmapLibrary(Map<String, LearningResource> resources, Map<String, RoadmapStage> stages,
                           Map<String, List<RoadmapStage>> paths) {
        this.resources = resources;
        this.stages = stages;
        this.paths = paths;
    }

    /** Loads the library bundled with the application. */
    public static RoadmapLibrary loadBundled() {
        try (InputStream in = RoadmapLibrary.class.getResourceAsStream(RESOURCE_FILE)) {
            if (in == null) {
                throw new IllegalStateException("Roadmap library missing from the application: " + RESOURCE_FILE);
            }
            return parse(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the roadmap library", e);
        }
    }

    public static RoadmapLibrary parse(Reader source) throws IOException {
        List<Section> sections = readSections(source);
        Map<String, LearningResource> resources = new LinkedHashMap<>();
        for (Section s : sections) {
            if (s.kind.equals("resource")) {
                resources.put(s.id, new LearningResource(s.id, s.require("title"), s.get("provider"),
                        URI.create(s.require("url")), ResourceType.valueOf(s.require("type")),
                        Cost.valueOf(s.require("cost")), s.get("note"),
                        s.has("verified") ? LocalDate.parse(s.get("verified")) : VERIFIED_ON));
            }
        }
        Map<String, RoadmapStage> stages = new LinkedHashMap<>();
        for (Section s : sections) {
            if (s.kind.equals("stage")) {
                List<LearningResource> res = new ArrayList<>();
                for (String rid : s.list("resources")) {
                    LearningResource r = resources.get(rid);
                    if (r == null) {
                        throw new IllegalStateException("Stage " + s.id + " references unknown resource " + rid);
                    }
                    res.add(r);
                }
                stages.put(s.id, new RoadmapStage(s.id, s.require("title"), SkillArea.valueOf(s.require("area")),
                        Integer.parseInt(s.require("level")), Integer.parseInt(s.require("hours")),
                        Boolean.parseBoolean(s.get("optional")), s.list("prereq"), s.list("concepts"),
                        s.list("exercises"), s.get("project"), s.get("deliver"), s.list("criteria"),
                        s.get("career"), s.get("vtu"), res));
            }
        }
        for (RoadmapStage st : stages.values()) {
            for (String p : st.getPrerequisites()) {
                if (!stages.containsKey(p)) {
                    throw new IllegalStateException("Stage " + st.getId() + " has unknown prerequisite " + p);
                }
            }
        }
        Map<String, List<RoadmapStage>> paths = new LinkedHashMap<>();
        for (Section s : sections) {
            if (s.kind.equals("path")) {
                List<RoadmapStage> list = new ArrayList<>();
                Set<String> seen = new HashSet<>();
                for (String sid : s.list("stages")) {
                    RoadmapStage st = stages.get(sid);
                    if (st == null) {
                        throw new IllegalStateException("Path " + s.id + " references unknown stage " + sid);
                    }
                    for (String p : st.getPrerequisites()) {
                        if (!seen.contains(p)) {
                            throw new IllegalStateException("Path " + s.id + " puts " + sid
                                    + " before its prerequisite " + p);
                        }
                    }
                    seen.add(sid);
                    list.add(st);
                }
                paths.put(s.id, List.copyOf(list));
            }
        }
        return new RoadmapLibrary(resources, stages, paths);
    }

    public List<RoadmapStage> pathFor(String roleId) {
        List<RoadmapStage> p = paths.get(roleId);
        if (p == null) {
            throw new IllegalArgumentException("No roadmap for role " + roleId);
        }
        return p;
    }

    public boolean hasPath(String roleId) {
        return paths.containsKey(roleId);
    }

    public Set<String> roleIds() {
        return paths.keySet();
    }

    public Optional<RoadmapStage> stage(String id) {
        return Optional.ofNullable(stages.get(id));
    }

    public Collection<RoadmapStage> stages() {
        return stages.values();
    }

    public Collection<LearningResource> resources() {
        return resources.values();
    }

    public Optional<LearningResource> resource(String id) {
        return Optional.ofNullable(resources.get(id));
    }

    /**
     * Where on a role's path a skill area reaches the given level: the first stage
     * that builds it that far, or, if no stage does, the role's capstone project,
     * which is where the last level is earned in practice.
     */
    public Optional<RoadmapStage> stageFor(String roleId, SkillArea area, int level) {
        List<RoadmapStage> path = pathFor(roleId);
        return path.stream()
                .filter(s -> s.getArea() == area && s.getLevel() >= level)
                .findFirst()
                .or(() -> path.stream().filter(s -> s.getId().endsWith("-capstone")).findFirst())
                .or(() -> path.stream().filter(s -> s.getArea() == area).reduce((a, b) -> b));
    }

    // ------------------------------------------------------------- parsing

    private static final class Section {
        final String kind;
        final String id;
        final Map<String, String> fields = new LinkedHashMap<>();

        Section(String kind, String id) {
            this.kind = kind;
            this.id = id;
        }

        boolean has(String key) {
            return fields.containsKey(key) && !fields.get(key).isBlank();
        }

        String get(String key) {
            return fields.getOrDefault(key, "");
        }

        String require(String key) {
            if (!has(key)) {
                throw new IllegalStateException(kind + " " + id + " is missing '" + key + "'");
            }
            return get(key);
        }

        List<String> list(String key) {
            if (!has(key)) {
                return List.of();
            }
            return Arrays.stream(get(key).split(";")).map(String::trim).filter(x -> !x.isEmpty()).toList();
        }
    }

    private static List<Section> readSections(Reader source) throws IOException {
        List<Section> out = new ArrayList<>();
        Section current = null;
        BufferedReader r = new BufferedReader(source);
        String line;
        int n = 0;
        while ((line = r.readLine()) != null) {
            n++;
            String t = line.strip();
            if (t.isEmpty() || t.startsWith("#")) {
                continue;
            }
            if (t.startsWith("[") && t.endsWith("]")) {
                String[] parts = t.substring(1, t.length() - 1).trim().split("\\s+", 2);
                if (parts.length != 2) {
                    throw new IllegalStateException("Line " + n + ": section needs a kind and an id");
                }
                current = new Section(parts[0], parts[1]);
                out.add(current);
                continue;
            }
            int eq = t.indexOf('=');
            if (eq <= 0 || current == null) {
                throw new IllegalStateException("Line " + n + ": expected key=value inside a section");
            }
            current.fields.put(t.substring(0, eq).trim(), t.substring(eq + 1).trim());
        }
        return out;
    }
}

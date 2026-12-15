package com.vector.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** A real-world job role: what the work is, what it needs, and how to get there. Immutable. */
public final class Role {
    private final String id;
    private final String title;
    private final Domain domain;
    private final String summary;
    private final String dayInLife;
    private final List<String> responsibilities;
    private final List<SkillRequirement> skills;
    private final List<String> employers;
    private final List<String> entryTitles;
    private final Demand demand;
    private final Set<Branch> branches;
    private final Map<WorkTrait, Double> traits;
    private final Map<SkillArea, Integer> skillTargets;
    private final List<String> related;

    private Role(Builder b) {
        this.id = b.id;
        this.title = b.title;
        this.domain = b.domain;
        this.summary = b.summary;
        this.dayInLife = b.dayInLife;
        this.responsibilities = List.copyOf(b.responsibilities);
        this.skills = List.copyOf(b.skills);
        this.employers = List.copyOf(b.employers);
        this.entryTitles = List.copyOf(b.entryTitles);
        this.demand = b.demand;
        this.branches = Set.copyOf(b.branches);
        this.traits = Collections.unmodifiableMap(new EnumMap<>(b.traits));
        this.skillTargets = Collections.unmodifiableMap(new EnumMap<>(b.skillTargets));
        this.related = List.copyOf(b.related);
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public Domain getDomain() {
        return domain;
    }

    public String getSummary() {
        return summary;
    }

    public String getDayInLife() {
        return dayInLife;
    }

    public List<String> getResponsibilities() {
        return responsibilities;
    }

    public List<SkillRequirement> getSkills() {
        return skills;
    }

    public List<SkillRequirement> skillsAtLevel(int level) {
        return skills.stream().filter(s -> s.level() == level).toList();
    }

    public List<String> getEmployers() {
        return employers;
    }

    public List<String> getEntryTitles() {
        return entryTitles;
    }

    public Demand getDemand() {
        return demand;
    }

    public boolean suits(Branch branch) {
        return branches.contains(branch);
    }

    /** How much of each kind of work this role involves, from 0 to 1. */
    public Map<WorkTrait, Double> getTraits() {
        return traits;
    }

    public double trait(WorkTrait t) {
        return traits.getOrDefault(t, 0.0);
    }

    /** The level in each skill area typically expected for an entry-level hire. */
    public Map<SkillArea, Integer> getSkillTargets() {
        return skillTargets;
    }

    /** Ids of roles that share a lot of skills with this one, easiest to move between. */
    public List<String> getRelated() {
        return related;
    }

    public static Builder builder(String id, String title, Domain domain) {
        return new Builder(id, title, domain);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Role r && r.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return title;
    }

    /** Fluent builder used by the seed catalog to keep role definitions readable. */
    public static final class Builder {
        private final String id;
        private final String title;
        private final Domain domain;
        private String summary = "";
        private String dayInLife = "";
        private final List<String> responsibilities = new ArrayList<>();
        private final List<SkillRequirement> skills = new ArrayList<>();
        private final List<String> employers = new ArrayList<>();
        private final List<String> entryTitles = new ArrayList<>();
        private Demand demand = Demand.STEADY;
        private Set<Branch> branches = EnumSet.noneOf(Branch.class);
        private final Map<WorkTrait, Double> traits = new EnumMap<>(WorkTrait.class);
        private final Map<SkillArea, Integer> skillTargets = new EnumMap<>(SkillArea.class);
        private final List<String> related = new ArrayList<>();

        private Builder(String id, String title, Domain domain) {
            this.id = Objects.requireNonNull(id);
            this.title = Objects.requireNonNull(title);
            this.domain = Objects.requireNonNull(domain);
        }

        public Builder summary(String text) {
            this.summary = text;
            return this;
        }

        public Builder day(String text) {
            this.dayInLife = text;
            return this;
        }

        public Builder responsibilities(String... items) {
            responsibilities.addAll(List.of(items));
            return this;
        }

        public Builder skill(String name, int level) {
            skills.add(new SkillRequirement(name, level));
            return this;
        }

        public Builder employers(String... names) {
            employers.addAll(List.of(names));
            return this;
        }

        public Builder entryTitles(String... names) {
            entryTitles.addAll(List.of(names));
            return this;
        }

        public Builder demand(Demand d) {
            this.demand = d;
            return this;
        }

        public Builder branches(Set<Branch> set) {
            this.branches = EnumSet.copyOf(set);
            return this;
        }

        /** Pairs of trait name and weight, e.g. {@code traits("UNDER_THE_HOOD", 0.9, "VISIBLE_RESULTS", 0.3)}. */
        public Builder traits(Object... pairs) {
            for (int i = 0; i + 1 < pairs.length; i += 2) {
                double w = ((Number) pairs[i + 1]).doubleValue();
                if (w < 0 || w > 1) {
                    throw new IllegalArgumentException("Trait weight must be 0-1");
                }
                traits.put(WorkTrait.valueOf(pairs[i].toString()), w);
            }
            return this;
        }

        public Builder needs(SkillArea area, int level) {
            if (level < 1 || level > SkillArea.MAX_LEVEL || !area.isAssessed()) {
                throw new IllegalArgumentException("Invalid skill target for " + id);
            }
            skillTargets.put(area, level);
            return this;
        }

        public Builder related(String... ids) {
            related.addAll(List.of(ids));
            return this;
        }

        public Role build() {
            if (branches.isEmpty()) {
                throw new IllegalStateException("Role " + id + " must list at least one branch");
            }
            if (traits.isEmpty() || skillTargets.isEmpty()) {
                throw new IllegalStateException("Role " + id + " needs a work profile and skill targets");
            }
            return new Role(this);
        }
    }
}

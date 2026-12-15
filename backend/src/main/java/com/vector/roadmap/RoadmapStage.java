package com.vector.roadmap;

import com.vector.model.SkillArea;

import java.util.List;
import java.util.Objects;

/**
 * One stage of a learning journey: what to learn, in what order, how to practise,
 * what to build, how to know you are done, and why it matters for the career.
 * Stages are shared between roles, so finishing "SQL" counts for every role that needs it.
 */
public final class RoadmapStage {
    private final String id;
    private final String title;
    private final SkillArea area;
    private final int level;
    private final int hours;
    private final boolean optional;
    private final List<String> prerequisites;
    private final List<String> concepts;
    private final List<String> exercises;
    private final String project;
    private final String deliverable;
    private final List<String> criteria;
    private final String careerLink;
    private final String vtuLink;
    private final List<LearningResource> resources;

    RoadmapStage(String id, String title, SkillArea area, int level, int hours, boolean optional,
                 List<String> prerequisites, List<String> concepts, List<String> exercises,
                 String project, String deliverable, List<String> criteria,
                 String careerLink, String vtuLink, List<LearningResource> resources) {
        this.id = Objects.requireNonNull(id);
        this.title = Objects.requireNonNull(title);
        this.area = Objects.requireNonNull(area);
        if (hours <= 0) {
            throw new IllegalArgumentException("Stage " + id + " needs a positive hour estimate");
        }
        if (resources.isEmpty()) {
            throw new IllegalArgumentException("Stage " + id + " needs at least one resource");
        }
        if (criteria.isEmpty()) {
            throw new IllegalArgumentException("Stage " + id + " needs completion criteria");
        }
        this.level = level;
        this.hours = hours;
        this.optional = optional;
        this.prerequisites = List.copyOf(prerequisites);
        this.concepts = List.copyOf(concepts);
        this.exercises = List.copyOf(exercises);
        this.project = project;
        this.deliverable = deliverable;
        this.criteria = List.copyOf(criteria);
        this.careerLink = careerLink;
        this.vtuLink = vtuLink;
        this.resources = List.copyOf(resources);
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public SkillArea getArea() { return area; }
    /** The level in {@link #getArea()} this stage brings you to; 0 for role-specific material. */
    public int getLevel() { return level; }
    public int getHours() { return hours; }
    public boolean isOptional() { return optional; }
    public List<String> getPrerequisites() { return prerequisites; }
    public List<String> getConcepts() { return concepts; }
    public List<String> getExercises() { return exercises; }
    public String getProject() { return project; }
    public String getDeliverable() { return deliverable; }
    public List<String> getCriteria() { return criteria; }
    public String getCareerLink() { return careerLink; }
    public String getVtuLink() { return vtuLink; }
    public List<LearningResource> getResources() { return resources; }

    /** Key used to store whether one completion criterion has been ticked. */
    public String criterionKey(int index) {
        return id + "#" + index;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RoadmapStage s && s.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return title;
    }
}

package com.vector.model;

import com.vector.assessment.ScoreSheet;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;

/**
 * A student and everything the app learns about them. All state is private and
 * changes only through intention-revealing methods that validate their input.
 */
public class Student extends User {
    public static final int MAX_TRACKED_ROLES = 3;
    public static final int DEFAULT_WEEKLY_HOURS = 6;
    private static final int RECENT_LIMIT = 6;

    private Branch branch;
    private int semester;
    private int weeklyHours = DEFAULT_WEEKLY_HOURS;
    private LocalDate assessedOn;
    private final Map<WorkTrait, Double> traits = new EnumMap<>(WorkTrait.class);
    private final Map<WorkTrait, Integer> traitEvidence = new EnumMap<>(WorkTrait.class);
    private final Map<Domain, Double> domainAffinity = new EnumMap<>(Domain.class);
    private final Map<SkillArea, Integer> skills = new EnumMap<>(SkillArea.class);
    private final Map<String, Double> subjectRatings = new HashMap<>();
    private final List<String> trackedRoles = new ArrayList<>();
    private final Set<String> completedStages = new HashSet<>();
    private final Set<String> tickedCriteria = new HashSet<>();
    private final Set<String> savedOpportunities = new HashSet<>();
    private final LinkedList<String> recentResources = new LinkedList<>();

    public Student(String name, Branch branch, int semester) {
        super(name);
        setBranch(branch);
        setSemester(semester);
    }

    @Override
    public String getRoleLabel() {
        return "Student";
    }

    @Override
    public boolean canManageData() {
        return false;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        if (branch == null) {
            throw new IllegalArgumentException("Branch is required");
        }
        this.branch = branch;
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException("Semester must be between 1 and 8");
        }
        this.semester = semester;
    }

    public int getYear() {
        return (semester + 1) / 2;
    }

    public int getWeeklyHours() {
        return weeklyHours;
    }

    public void setWeeklyHours(int hours) {
        if (hours < 1 || hours > 40) {
            throw new IllegalArgumentException("Weekly hours must be between 1 and 40");
        }
        this.weeklyHours = hours;
    }

    // ---- Assessment -------------------------------------------------------

    /** Stores a completed assessment. Skill levels and weekly hours are only replaced if the sitting asked about them. */
    public void recordAssessment(ScoreSheet sheet, LocalDate date) {
        traits.clear();
        traits.putAll(sheet.traitScores());
        traitEvidence.clear();
        traitEvidence.putAll(sheet.traitEvidence());
        domainAffinity.clear();
        domainAffinity.putAll(sheet.domainScores());
        subjectRatings.clear();
        subjectRatings.putAll(sheet.getSubjectRatings());
        skills.putAll(sheet.getSkills());
        sheet.getWeeklyHours().ifPresent(this::setWeeklyHours);
        this.assessedOn = date;
    }

    /** Stores only the skill check and weekly time, leaving interests and work-style answers untouched. */
    public void recordSkillCheck(ScoreSheet sheet) {
        skills.putAll(sheet.getSkills());
        sheet.getWeeklyHours().ifPresent(this::setWeeklyHours);
    }

    /** Used by persistence to rebuild a previously recorded assessment. */
    public void restoreAssessment(Map<WorkTrait, Double> traitScores, Map<WorkTrait, Integer> evidence,
                                  Map<Domain, Double> domains, Map<String, Double> subjects, LocalDate date) {
        traits.clear();
        traits.putAll(traitScores);
        traitEvidence.clear();
        traitEvidence.putAll(evidence);
        domainAffinity.clear();
        domainAffinity.putAll(domains);
        subjectRatings.clear();
        subjectRatings.putAll(subjects);
        this.assessedOn = date;
    }

    public boolean hasAssessment() {
        return assessedOn != null;
    }

    public Optional<LocalDate> getAssessedOn() {
        return Optional.ofNullable(assessedOn);
    }

    /** Preference for a kind of work, or empty if the assessment never asked about it. */
    public OptionalDouble getTrait(WorkTrait trait) {
        Double v = traits.get(trait);
        return v == null ? OptionalDouble.empty() : OptionalDouble.of(v);
    }

    public int getTraitEvidence(WorkTrait trait) {
        return traitEvidence.getOrDefault(trait, 0);
    }

    public Map<WorkTrait, Double> getTraits() {
        return Collections.unmodifiableMap(traits);
    }

    public Map<WorkTrait, Integer> getTraitEvidenceMap() {
        return Collections.unmodifiableMap(traitEvidence);
    }

    public double getDomainAffinity(Domain domain) {
        return domainAffinity.getOrDefault(domain, 0.0);
    }

    public Map<Domain, Double> getDomainAffinities() {
        return Collections.unmodifiableMap(domainAffinity);
    }

    public OptionalDouble getSubjectRating(String subjectId) {
        Double v = subjectRatings.get(subjectId);
        return v == null ? OptionalDouble.empty() : OptionalDouble.of(v);
    }

    public Map<String, Double> getSubjectRatings() {
        return Collections.unmodifiableMap(subjectRatings);
    }

    // ---- Skills -------------------------------------------------------------

    public int getSkill(SkillArea area) {
        return skills.getOrDefault(area, 0);
    }

    public boolean hasSkillCheck() {
        return !skills.isEmpty();
    }

    public void setSkill(SkillArea area, int level) {
        if (!area.isAssessed()) {
            throw new IllegalArgumentException("Not a skill-check area: " + area);
        }
        if (level < 0 || level > SkillArea.MAX_LEVEL) {
            throw new IllegalArgumentException("Skill level must be 0-3");
        }
        skills.put(area, level);
    }

    public Map<SkillArea, Integer> getSkills() {
        return Collections.unmodifiableMap(skills);
    }

    // ---- Tracked roles -------------------------------------------------------

    /** Starts tracking a role's roadmap. Returns false if it was already tracked. */
    public boolean track(String roleId) {
        if (trackedRoles.contains(roleId)) {
            return false;
        }
        if (trackedRoles.size() >= MAX_TRACKED_ROLES) {
            throw new IllegalStateException("You can follow up to " + MAX_TRACKED_ROLES
                    + " roadmaps at a time. Stop following one to add another.");
        }
        trackedRoles.add(roleId);
        return true;
    }

    public void untrack(String roleId) {
        trackedRoles.remove(roleId);
    }

    public boolean isTracking(String roleId) {
        return trackedRoles.contains(roleId);
    }

    public List<String> getTrackedRoles() {
        return Collections.unmodifiableList(trackedRoles);
    }

    // ---- Roadmap progress (stages are shared between roles) ----------------

    public void setStageDone(String stageId, boolean done) {
        if (done) {
            completedStages.add(stageId);
        } else {
            completedStages.remove(stageId);
        }
    }

    public boolean isStageDone(String stageId) {
        return completedStages.contains(stageId);
    }

    public Set<String> getCompletedStages() {
        return Collections.unmodifiableSet(completedStages);
    }

    public void setCriterionTicked(String key, boolean ticked) {
        if (ticked) {
            tickedCriteria.add(key);
        } else {
            tickedCriteria.remove(key);
        }
    }

    public boolean isCriterionTicked(String key) {
        return tickedCriteria.contains(key);
    }

    public Set<String> getTickedCriteria() {
        return Collections.unmodifiableSet(tickedCriteria);
    }

    /** Remembers that a resource was opened, so it can be found again quickly. Most recent first. */
    public void noteResourceOpened(String resourceId) {
        recentResources.remove(resourceId);
        recentResources.addFirst(resourceId);
        while (recentResources.size() > RECENT_LIMIT) {
            recentResources.removeLast();
        }
    }

    public List<String> getRecentResources() {
        return Collections.unmodifiableList(recentResources);
    }

    // ---- Saved opportunities ----------------------------------------------

    /** Toggles whether an opportunity is saved. Returns the new state. */
    public boolean toggleSaved(String opportunityId) {
        if (!savedOpportunities.remove(opportunityId)) {
            savedOpportunities.add(opportunityId);
            return true;
        }
        return false;
    }

    public boolean isSaved(String opportunityId) {
        return savedOpportunities.contains(opportunityId);
    }

    public Set<String> getSavedOpportunities() {
        return Collections.unmodifiableSet(savedOpportunities);
    }
}

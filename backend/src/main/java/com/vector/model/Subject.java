package com.vector.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** A university subject, and how it is used in real job roles. */
public final class Subject {
    private final String id;
    private final String name;
    private final int semester;
    private final Set<Branch> branches;
    private final String summary;
    private final Map<String, String> roleUsage = new LinkedHashMap<>();

    public Subject(String id, String name, int semester, Set<Branch> branches, String summary) {
        if (semester < 1 || semester > 8) {
            throw new IllegalArgumentException("Semester must be between 1 and 8");
        }
        this.id = id;
        this.name = name;
        this.semester = semester;
        this.branches = Set.copyOf(branches);
        this.summary = summary;
    }

    /** Records that this subject is used in a role, with a sentence on how. Used while seeding. */
    public Subject feeds(String roleId, String usage) {
        roleUsage.put(roleId, usage);
        return this;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getSemester() {
        return semester;
    }

    public String getSummary() {
        return summary;
    }

    public boolean offeredTo(Branch branch) {
        return branches.contains(branch);
    }

    public boolean feedsRole(String roleId) {
        return roleUsage.containsKey(roleId);
    }

    public String usageIn(String roleId) {
        return roleUsage.getOrDefault(roleId, "");
    }

    public Map<String, String> getRoleUsage() {
        return Collections.unmodifiableMap(roleUsage);
    }

    @Override
    public String toString() {
        return name;
    }
}

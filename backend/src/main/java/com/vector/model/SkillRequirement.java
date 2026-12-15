package com.vector.model;

/** A skill a role asks for, with how important it is (3 essential, 2 important, 1 useful). */
public record SkillRequirement(String name, int level) {

    public SkillRequirement {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Skill name required");
        }
        if (level < 1 || level > 3) {
            throw new IllegalArgumentException("Skill level must be 1-3");
        }
    }

    public String levelLabel() {
        return switch (level) {
            case 3 -> "Essential";
            case 2 -> "Important";
            default -> "Useful";
        };
    }
}

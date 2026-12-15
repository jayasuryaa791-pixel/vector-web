package com.vector.model;

/**
 * Characteristics of the work itself. Roles are described by how much of each
 * trait the job involves; students reveal their preferences through scenario and
 * work-style questions. These describe work, not personality.
 */
public enum WorkTrait {
    VISIBLE_RESULTS("Building things people see and touch", "the work is mostly visible to users"),
    UNDER_THE_HOOD("Making the hidden machinery work", "most of the work is invisible plumbing"),
    DATA_REASONING("Answering questions with data", "much of the work is reasoning from data"),
    MATH_HEAVY("Working with mathematics", "the work leans on maths and statistics"),
    HARDWARE("Working close to physical hardware", "the work involves physical devices or chips"),
    ADVERSARIAL("Finding what breaks", "the job is to find flaws before others do"),
    RELIABILITY("Keeping systems running", "the job includes keeping systems up, sometimes on call"),
    PEOPLE("Coordinating people and decisions", "a lot of the day is spent with people, not code");

    private final String label;
    private final String roleSentence;

    WorkTrait(String label, String roleSentence) {
        this.label = label;
        this.roleSentence = roleSentence;
    }

    public String getLabel() {
        return label;
    }

    /** Short clause describing a role high in this trait. */
    public String getRoleSentence() {
        return roleSentence;
    }

    @Override
    public String toString() {
        return label;
    }
}

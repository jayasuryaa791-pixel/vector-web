package com.vector.model;

/** Broad career domains that group related job roles. */
public enum Domain {
    SOFTWARE("Software Engineering",
            "Design and build the applications and services people use every day."),
    DATA_AI("Data & AI",
            "Turn data into decisions, and decisions into models that learn."),
    INFRASTRUCTURE("Cloud & Infrastructure",
            "Keep systems fast, scalable and running, from servers to deployment pipelines."),
    SECURITY("Cybersecurity",
            "Protect systems and people by finding weaknesses before attackers do."),
    HARDWARE("Hardware & Embedded",
            "Work where software meets silicon: devices, chips and real-time systems."),
    PRODUCT_QUALITY("Product & Quality",
            "Decide what gets built, and make sure it works the way users expect.");

    private final String label;
    private final String description;

    Domain(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return label;
    }
}

package com.vector.model;

public enum WorkMode {
    ONSITE("On-site"),
    HYBRID("Hybrid"),
    REMOTE("Remote");

    private final String label;

    WorkMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static WorkMode parse(String text) {
        String t = text == null ? "" : text.trim().toLowerCase();
        if (t.startsWith("remote")) {
            return REMOTE;
        }
        if (t.startsWith("hybrid")) {
            return HYBRID;
        }
        return ONSITE;
    }
}

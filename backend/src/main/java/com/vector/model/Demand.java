package com.vector.model;

/** Editorial demand rating for a role. Not computed from listings. */
public enum Demand {
    HIGH("High demand", 1.0),
    STEADY("Steady demand", 0.75),
    EMERGING("Emerging", 0.6);

    private final String label;
    private final double weight;

    Demand(String label, double weight) {
        this.label = label;
        this.weight = weight;
    }

    public String getLabel() {
        return label;
    }

    public double getWeight() {
        return weight;
    }
}

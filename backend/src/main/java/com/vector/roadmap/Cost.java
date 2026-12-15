package com.vector.roadmap;

/** Whether a resource costs money. Free resources are always offered first. */
public enum Cost {
    FREE("Free"), FREEMIUM("Free tier"), PAID("Paid");

    private final String label;

    Cost(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

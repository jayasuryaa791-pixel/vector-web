package com.vector.model;

/** Where a listing came from. Shown on every listing so demo data can never pass as real. */
public enum Origin {
    VERIFIED("Verified", "Checked against the official page on the date shown"),
    IMPORTED("Imported", "From a snapshot file a curator imported; as accurate as that file"),
    DEMO("Demo · fictional", "Made up to show how the app works. Not a real opening");

    private final String label;
    private final String explanation;

    Origin(String label, String explanation) {
        this.label = label;
        this.explanation = explanation;
    }

    public String getLabel() {
        return label;
    }

    public String getExplanation() {
        return explanation;
    }
}

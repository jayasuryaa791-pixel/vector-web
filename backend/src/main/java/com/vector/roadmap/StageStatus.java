package com.vector.roadmap;

/** Where a stage stands for one student. */
public enum StageStatus {
    DONE("Done"),
    COVERED("Already covered"),
    CURRENT("Up next"),
    READY("Ready"),
    WAITING("Needs earlier stages"),
    OPTIONAL("Optional");

    private final String label;

    StageStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isFinished() {
        return this == DONE || this == COVERED;
    }
}

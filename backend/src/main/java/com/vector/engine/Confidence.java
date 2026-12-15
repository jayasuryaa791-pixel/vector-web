package com.vector.engine;

/** How much weight to put on a match. Never more than a starting point for exploring. */
public enum Confidence {
    LOW("Low confidence", "Treat this as one idea among several."),
    MEDIUM("Moderate confidence", "A reasonable lead to explore further."),
    HIGH("Clearer signal", "Your answers point here consistently, but try the work before deciding.");

    private final String label;
    private final String advice;

    Confidence(String label, String advice) {
        this.label = label;
        this.advice = advice;
    }

    public String getLabel() {
        return label;
    }

    public String getAdvice() {
        return advice;
    }
}

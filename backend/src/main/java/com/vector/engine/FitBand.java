package com.vector.engine;

/** A coarse description of fit. Bands avoid the false precision of a percentage. */
public enum FitBand {
    STRONG("Strong fit", 0.76), GOOD("Good fit", 0.66), PARTIAL("Partial fit", 0.55), WEAK("Weak fit", 0);

    private final String label;
    private final double threshold;

    FitBand(String label, double threshold) {
        this.label = label;
        this.threshold = threshold;
    }

    public String getLabel() {
        return label;
    }

    public static FitBand of(double score) {
        for (FitBand b : values()) {
            if (score >= b.threshold) {
                return b;
            }
        }
        return WEAK;
    }
}

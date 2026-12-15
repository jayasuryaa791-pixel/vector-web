package com.vector.model;

/** Whether a student can act on an opportunity now, and a human explanation of why. */
public record Eligibility(boolean eligible, String reason) {

    public static Eligibility open(String reason) {
        return new Eligibility(true, reason);
    }

    public static Eligibility notYet(String reason) {
        return new Eligibility(false, reason);
    }
}

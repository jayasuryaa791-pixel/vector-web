package com.vector.model;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Where a listing's facts come from: origin, the source and its link, eligibility
 * and deadline exactly as the source states them, and when someone last checked.
 */
public record Provenance(Origin origin, String sourceName, String applyUrl, String eligibility,
                         String deadline, LocalDate verifiedOn) {

    public static final Provenance DEMO = new Provenance(Origin.DEMO, "Built-in demo data", null,
            "", "", null);

    public Provenance {
        sourceName = sourceName == null ? "" : sourceName;
        eligibility = eligibility == null ? "" : eligibility;
        deadline = deadline == null ? "" : deadline;
        if (applyUrl != null && applyUrl.isBlank()) {
            applyUrl = null;
        }
        if (applyUrl != null && !(applyUrl.startsWith("https://") || applyUrl.startsWith("http://"))) {
            throw new IllegalArgumentException("Apply link must be a web address: " + applyUrl);
        }
        if (origin == Origin.VERIFIED && (applyUrl == null || verifiedOn == null)) {
            throw new IllegalArgumentException("A verified listing needs a source link and a verification date");
        }
    }

    public static Provenance imported(String source, String url, String eligibility, String deadline, LocalDate asOf) {
        return new Provenance(Origin.IMPORTED, source, url, eligibility, deadline, asOf);
    }

    public Optional<String> link() {
        return Optional.ofNullable(applyUrl);
    }

    public Optional<LocalDate> checkedOn() {
        return Optional.ofNullable(verifiedOn);
    }
}

package com.vector.roadmap;

import java.net.URI;
import java.time.LocalDate;
import java.util.Objects;

/** A specific, checked learning resource with a working URL. Immutable. */
public record LearningResource(String id, String title, String provider, URI url,
                               ResourceType type, Cost cost, String note, LocalDate verifiedOn) {

    public LearningResource {
        Objects.requireNonNull(id);
        Objects.requireNonNull(title);
        Objects.requireNonNull(url);
        if (!"https".equals(url.getScheme())) {
            throw new IllegalArgumentException("Resource " + id + " must use https: " + url);
        }
        note = note == null ? "" : note;
    }

    public boolean isFree() {
        return cost == Cost.FREE;
    }
}

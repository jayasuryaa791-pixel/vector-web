package com.vector.data;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Describes where the opportunity data came from and how old it is. Shown wherever data is shown. */
public record DatasetInfo(String label, LocalDate asOf, boolean sample, String note) {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy");

    public String asOfText() {
        return asOf == null ? "undated" : asOf.format(FORMAT);
    }

    public String badge() {
        return sample ? "Sample data" : "Imported snapshot";
    }
}

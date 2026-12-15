package com.vector.data;

import com.vector.model.Opportunity;
import com.vector.model.Student;
import com.vector.model.WorkMode;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Simple counts computed from the imported listings snapshot. When only demo data
 * is loaded these numbers describe fictional listings, so the UI must not present
 * them as market facts; {@link #isMeaningful()} tells it which case applies.
 */
public class MarketInsights {
    private final OpportunityRepository repo;
    private final Catalog catalog;

    public MarketInsights(OpportunityRepository repo, Catalog catalog) {
        this.repo = repo;
        this.catalog = catalog;
    }

    /** True only when the listings come from a real imported snapshot. */
    public boolean isMeaningful() {
        return !repo.listingsAreDemo() && !repo.listings().isEmpty();
    }

    /** Listing counts per role title, highest first. */
    public Map<String, Integer> listingsByRole(int limit) {
        return sortDesc(repo.countsByRole().entrySet().stream()
                .collect(Collectors.toMap(e -> catalog.findRole(e.getKey()).map(r -> r.getTitle()).orElse(e.getKey()),
                        Map.Entry::getValue, Integer::sum)), limit);
    }

    /** How often each skill is asked for, highest first. */
    public Map<String, Integer> topSkills(int limit) {
        Map<String, Integer> counts = new HashMap<>();
        Map<String, String> display = new HashMap<>();
        for (Opportunity o : repo.listings()) {
            for (String s : o.getSkills()) {
                String key = s.toLowerCase();
                counts.merge(key, 1, Integer::sum);
                display.putIfAbsent(key, s);
            }
        }
        Map<String, Integer> named = new HashMap<>();
        counts.forEach((k, v) -> named.put(display.get(k), v));
        return sortDesc(named, limit);
    }

    public Map<String, Integer> byKind() {
        return sortDesc(repo.listings().stream().collect(Collectors.toMap(Opportunity::getKind, o -> 1, Integer::sum)), 10);
    }

    public int total() {
        return repo.listings().size();
    }

    public int rolesRepresented() {
        return repo.countsByRole().size();
    }

    public long openTo(Student s) {
        return repo.listings().stream().filter(o -> o.checkEligibility(s).eligible()).count();
    }

    public int flexibleSharePercent() {
        List<Opportunity> all = repo.listings();
        if (all.isEmpty()) {
            return 0;
        }
        long flex = all.stream().filter(o -> o.getMode() != WorkMode.ONSITE).count();
        return (int) Math.round(100.0 * flex / all.size());
    }

    private static Map<String, Integer> sortDesc(Map<String, Integer> map, int limit) {
        return map.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }
}

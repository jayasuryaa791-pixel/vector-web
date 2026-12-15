package com.vector.data;

import com.vector.model.Opportunity;
import com.vector.model.Origin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Holds two kinds of data, kept apart on purpose: verified recurring programmes,
 * which are always present, and the current listings dataset, which is either the
 * built-in demo set or a snapshot a curator imported.
 */
public class OpportunityRepository {
    private final List<Opportunity> verified = new ArrayList<>();
    private final List<Opportunity> listings = new ArrayList<>();
    private DatasetInfo info;

    public OpportunityRepository(List<Opportunity> verifiedProgrammes, List<Opportunity> initial, DatasetInfo info) {
        for (Opportunity o : verifiedProgrammes) {
            if (o.getOrigin() != Origin.VERIFIED) {
                throw new IllegalArgumentException(o.getId() + " is not verified");
            }
        }
        verified.addAll(verifiedProgrammes);
        replace(initial, info);
    }

    /** Replaces the listings dataset. Verified programmes are untouched. */
    public final void replace(List<Opportunity> list, DatasetInfo newInfo) {
        listings.clear();
        listings.addAll(list);
        listings.sort(Comparator.comparing(Opportunity::getPostedOn,
                Comparator.nullsLast(Comparator.reverseOrder())));
        this.info = newInfo;
    }

    public List<Opportunity> verified() {
        return List.copyOf(verified);
    }

    public List<Opportunity> listings() {
        return List.copyOf(listings);
    }

    /** Verified programmes first, then listings. */
    public List<Opportunity> all() {
        List<Opportunity> out = new ArrayList<>(verified);
        out.addAll(listings);
        return out;
    }

    public DatasetInfo getInfo() {
        return info;
    }

    /** True when the listings dataset is the built-in demo set rather than real imported data. */
    public boolean listingsAreDemo() {
        return info.sample();
    }

    public int size() {
        return verified.size() + listings.size();
    }

    public Optional<Opportunity> find(String id) {
        return all().stream().filter(o -> o.getId().equals(id)).findFirst();
    }

    /** Listing counts per role in the listings dataset (programmes excluded). */
    public Map<String, Integer> countsByRole() {
        Map<String, Integer> map = new HashMap<>();
        for (Opportunity o : listings) {
            if (!o.isGeneral()) {
                map.merge(o.getRoleId(), 1, Integer::sum);
            }
        }
        return map;
    }

    public int countForRole(String roleId) {
        return countsByRole().getOrDefault(roleId, 0);
    }
}

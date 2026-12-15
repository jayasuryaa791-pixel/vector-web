package com.vector.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Something a student can apply to or take part in. Each kind of opportunity
 * decides for itself who is eligible and how its requirement is described.
 */
public abstract class Opportunity {
    private final String id;
    private final String title;
    private final String organisation;
    private final String roleId;
    private final String location;
    private final WorkMode mode;
    private final List<String> skills;
    private final String window;
    private final LocalDate postedOn;
    private Provenance provenance;

    protected Opportunity(String id, String title, String organisation, String roleId, String location,
                          WorkMode mode, List<String> skills, String window, LocalDate postedOn, boolean sample) {
        this.id = Objects.requireNonNull(id);
        this.title = Objects.requireNonNull(title);
        this.organisation = Objects.requireNonNull(organisation);
        this.roleId = roleId == null ? "" : roleId;
        this.location = location == null ? "" : location;
        this.mode = mode == null ? WorkMode.ONSITE : mode;
        this.skills = List.copyOf(skills);
        this.window = window == null ? "" : window;
        this.postedOn = postedOn;
        this.provenance = sample ? Provenance.DEMO : Provenance.imported("", null, "", "", postedOn);
    }

    /**
     * Attaches the source details. Called once by whoever creates the listing
     * (a loader or importer); returns this listing for convenience.
     */
    public Opportunity withProvenance(Provenance p) {
        this.provenance = Objects.requireNonNull(p);
        return this;
    }

    public Provenance getProvenance() {
        return provenance;
    }

    public Origin getOrigin() {
        return provenance.origin();
    }

    /** True when this listing applies to many roles rather than one. */
    public boolean isGeneral() {
        return roleId.isEmpty();
    }

    /** Display name of this kind, for example "Internship". */
    public abstract String getKind();

    /** One line describing the shape of the opportunity, for example "6-month internship". */
    public abstract String getDetail();

    /** Short requirement label for tables, for example "Sem 5+". */
    public abstract String getRequirementLabel();

    /** Whether the given student can act on this now, and why. */
    public abstract Eligibility checkEligibility(Student student);

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getOrganisation() {
        return organisation;
    }

    public String getRoleId() {
        return roleId;
    }

    public String getLocation() {
        return location;
    }

    public WorkMode getMode() {
        return mode;
    }

    public String getPlace() {
        return mode == WorkMode.REMOTE ? "Remote" : location + " · " + mode.getLabel();
    }

    public List<String> getSkills() {
        return skills;
    }

    public String getWindow() {
        return window;
    }

    public LocalDate getPostedOn() {
        return postedOn;
    }

    public boolean isSample() {
        return provenance.origin() == Origin.DEMO;
    }
}

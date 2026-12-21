package com.vector.api.mapper;

import com.vector.assessment.Option;
import com.vector.assessment.Question;
import com.vector.data.DatasetInfo;
import com.vector.data.MarketInsights;
import com.vector.engine.RoleMatch;
import com.vector.engine.SkillGap;
import com.vector.model.Branch;
import com.vector.model.Domain;
import com.vector.model.Eligibility;
import com.vector.model.Opportunity;
import com.vector.model.Provenance;
import com.vector.model.Role;
import com.vector.model.SkillArea;
import com.vector.model.SkillRequirement;
import com.vector.model.Student;
import com.vector.model.Subject;
import com.vector.model.WorkTrait;
import com.vector.roadmap.LearningResource;
import com.vector.roadmap.PersonalRoadmap;
import com.vector.roadmap.PlannedStage;
import com.vector.roadmap.RoadmapLibrary;
import com.vector.roadmap.RoadmapStage;
import com.vector.service.ProfileId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Turns domain objects into the JSON shapes documented in the API contract.
 * Only presentation data leaves the server: answer weights, for example, are
 * never sent, so scores can only come from the Java engine.
 */
public final class Dto {
    private Dto() {
    }

    /** Builds an ordered map from alternating keys and values. */
    public static Map<String, Object> obj(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    private static <T> List<Object> list(Iterable<T> items, Function<T, Object> f) {
        List<Object> out = new ArrayList<>();
        for (T t : items) {
            out.add(f.apply(t));
        }
        return out;
    }

    private static String date(LocalDate d) {
        return d == null ? null : d.toString();
    }

    private static double round(double v) {
        return Math.round(v * 1000) / 1000.0;
    }

    // ------------------------------------------------------------------- meta

    public static Map<String, Object> branch(Branch b) {
        return obj("code", b.name(), "label", b.getCode(), "fullName", b.getFullName(), "computing", b.isComputing());
    }

    public static Map<String, Object> domain(Domain d) {
        return obj("code", d.name(), "label", d.getLabel(), "description", d.getDescription());
    }

    public static Map<String, Object> skillArea(SkillArea a) {
        List<Object> anchors = new ArrayList<>();
        for (int i = 0; i <= SkillArea.MAX_LEVEL; i++) {
            anchors.add(a.anchor(i));
        }
        return obj("code", a.name(), "label", a.getLabel(), "anchors", anchors);
    }

    public static Map<String, Object> trait(WorkTrait t) {
        return obj("code", t.name(), "label", t.getLabel());
    }

    // ---------------------------------------------------------------- profile

    public static Map<String, Object> profile(ProfileId id, Student s, RoadmapLibrary lib) {
        Map<String, Object> skills = new LinkedHashMap<>();
        s.getSkills().forEach((k, v) -> skills.put(k.name(), v));
        Map<String, Object> traits = new LinkedHashMap<>();
        s.getTraits().forEach((k, v) -> traits.put(k.name(), round(v)));
        List<Object> recent = new ArrayList<>();
        for (String rid : s.getRecentResources()) {
            lib.resource(rid).ifPresent(r -> recent.add(obj("id", r.id(), "title", r.title(), "url", r.url().toString())));
        }
        return obj("id", id.value(), "name", s.getName(), "branch", branch(s.getBranch()), "semester", s.getSemester(),
                "weeklyHours", s.getWeeklyHours(), "hasAssessment", s.hasAssessment(),
                "assessedOn", s.getAssessedOn().map(LocalDate::toString).orElse(null),
                "hasSkillCheck", s.hasSkillCheck(), "skills", skills, "traits", traits,
                "trackedRoles", new ArrayList<>(s.getTrackedRoles()),
                "savedOpportunities", new ArrayList<>(new java.util.TreeSet<>(s.getSavedOpportunities())),
                "recentResources", recent);
    }

    // ------------------------------------------------------------- assessment

    public static Map<String, Object> question(Question q) {
        List<Object> opts = new ArrayList<>();
        List<Option> options = q.getOptions();
        for (int i = 0; i < options.size(); i++) {
            opts.add(obj("index", i, "text", options.get(i).text()));
        }
        String type = q.getClass().getSimpleName().replace("Question", "");
        return obj("id", q.getId(), "type", Character.toLowerCase(type.charAt(0)) + type.substring(1),
                "category", q.getCategory(), "prompt", q.getPrompt(), "hint", q.getHint(), "options", opts,
                "maxChoices", q.getMaxChoices(),
                "exclusiveOption", q.getExclusiveOptionIndex() < 0 ? null : q.getExclusiveOptionIndex());
    }

    // ------------------------------------------------------------------ roles

    public static Map<String, Object> roleSummary(Role r) {
        return obj("id", r.getId(), "title", r.getTitle(), "domain", obj("code", r.getDomain().name(), "label", r.getDomain().getLabel()));
    }

    public static Map<String, Object> roleDetail(Role r, List<Subject> subjects, Function<String, Role> lookup) {
        Map<String, Object> m = roleSummary(r);
        Map<String, Object> traits = new LinkedHashMap<>();
        r.getTraits().forEach((k, v) -> traits.put(k.name(), v));
        Map<String, Object> targets = new LinkedHashMap<>();
        r.getSkillTargets().forEach((k, v) -> targets.put(k.name(), v));
        m.put("summary", r.getSummary());
        m.put("dayInLife", r.getDayInLife());
        m.put("responsibilities", r.getResponsibilities());
        m.put("skills", list(r.getSkills(), (SkillRequirement s) -> obj("name", s.name(), "level", s.level(), "levelLabel", s.levelLabel())));
        m.put("skillTargets", targets);
        m.put("traits", traits);
        m.put("related", list(r.getRelated(), id -> roleSummary(lookup.apply(id))));
        m.put("entryTitles", r.getEntryTitles());
        m.put("employers", r.getEmployers());
        m.put("employersNote", "Examples of organisations where this kind of role exists. Not a list of current openings or a claim about who is hiring now.");
        m.put("demand", obj("code", r.getDemand().name(), "label", r.getDemand().getLabel(),
                "note", "Editorial judgement by the app's authors, not a market statistic."));
        m.put("branches", list(List.of(Branch.values()).stream().filter(r::suits).toList(), b -> b.name()));
        m.put("subjects", list(subjects, s -> obj("id", s.getId(), "name", s.getName(), "semester", s.getSemester(),
                "usage", s.usageIn(r.getId()))));
        return m;
    }

    public static Map<String, Object> match(RoleMatch m) {
        return obj("role", roleSummary(m.role()), "score", round(m.score()),
                "band", obj("code", m.band().name(), "label", m.band().getLabel()),
                "confidence", obj("code", m.confidence().name(), "label", m.confidence().getLabel(),
                        "advice", m.confidence().getAdvice(), "reason", m.confidenceReason()),
                "reasons", m.reasons(), "concerns", m.concerns(),
                "gaps", list(m.gaps(), (SkillGap g) -> obj("area", obj("code", g.area().name(), "label", g.area().getLabel()),
                        "have", g.have(), "need", g.need(), "stage", g.stageTitle().isEmpty() ? null : g.stageTitle())),
                "readiness", round(m.readiness()),
                "alternatives", list(m.alternatives(), Dto::roleSummary));
    }

    // ---------------------------------------------------------------- roadmap

    public static Map<String, Object> resource(LearningResource r) {
        return obj("id", r.id(), "title", r.title(), "provider", r.provider(), "url", r.url().toString(),
                "type", obj("code", r.type().name(), "label", r.type().getLabel()),
                "cost", obj("code", r.cost().name(), "label", r.cost().getLabel()),
                "note", r.note(), "verifiedOn", date(r.verifiedOn()));
    }

    public static Map<String, Object> roadmap(PersonalRoadmap p, Student s, RoadmapLibrary lib) {
        List<Object> stages = new ArrayList<>();
        for (PlannedStage ps : p.stages()) {
            RoadmapStage st = ps.stage();
            List<Object> criteria = new ArrayList<>();
            for (int i = 0; i < st.getCriteria().size(); i++) {
                criteria.add(obj("index", i, "text", st.getCriteria().get(i), "ticked", s.isCriterionTicked(st.criterionKey(i))));
            }
            stages.add(obj("id", st.getId(), "title", st.getTitle(),
                    "status", obj("code", ps.status().name(), "label", ps.status().getLabel()),
                    "startWeek", ps.startWeek(), "endWeek", ps.endWeek(), "whenLabel", ps.whenLabel(),
                    "hours", st.getHours(), "optional", st.isOptional(),
                    "area", obj("code", st.getArea().name(), "label", st.getArea().getLabel(), "assessed", st.getArea().isAssessed()),
                    "level", st.getLevel(),
                    "prerequisites", list(st.getPrerequisites(), id -> obj("id", id,
                            "title", lib.stage(id).map(RoadmapStage::getTitle).orElse(id))),
                    "missingPrerequisites", ps.missingPrerequisites(), "adaptationNote", ps.adaptationNote(),
                    "concepts", st.getConcepts(), "exercises", st.getExercises(),
                    "project", st.getProject(), "deliverable", st.getDeliverable(),
                    "criteria", criteria, "criteriaTicked", ps.criteriaTicked(),
                    "careerLink", st.getCareerLink(), "vtuLink", st.getVtuLink(),
                    "resources", list(st.getResources(), Dto::resource)));
        }
        return obj("role", roleSummary(p.role()), "tracked", s.isTracking(p.role().getId()),
                "weeklyHours", p.weeklyHours(), "remainingHours", p.remainingHours(), "optionalHours", p.optionalHours(),
                "weeksNeeded", p.weeksNeeded(), "weeksUntilGraduation", p.weeksUntilGraduation(),
                "finishLabel", p.finishLabel(), "fitsBeforeGraduation", p.fitsBeforeGraduation(),
                "hoursNeededToFinishInTime", p.hoursNeededToFinishInTime(),
                "progress", round(p.progress()), "finishedCount", p.finishedCount(), "stageCount", p.stages().size(),
                "currentStageId", p.current().map(c -> c.stage().getId()).orElse(null),
                "notes", p.notes(), "resourcesVerifiedOn", RoadmapLibrary.VERIFIED_ON.toString(), "stages", stages);
    }

    public static Map<String, Object> roadmapSummary(PersonalRoadmap p) {
        PlannedStage cur = p.current().orElse(null);
        return obj("role", roleSummary(p.role()), "progress", round(p.progress()), "finishedCount", p.finishedCount(),
                "stageCount", p.stages().size(), "weeksNeeded", p.weeksNeeded(),
                "current", cur == null ? null : obj("id", cur.stage().getId(), "title", cur.stage().getTitle(),
                        "whenLabel", cur.whenLabel(), "firstResource", cur.stage().getResources().get(0).title()));
    }

    // ---------------------------------------------------------- opportunities

    public static Map<String, Object> dataset(DatasetInfo d) {
        return obj("label", d.label(), "asOf", date(d.asOf()), "demo", d.sample(), "note", d.note());
    }

    public static Map<String, Object> opportunity(Opportunity o, Student s, Function<String, Role> lookup) {
        Provenance p = o.getProvenance();
        Map<String, Object> m = obj("id", o.getId(), "kind", o.getKind(), "title", o.getTitle(),
                "organisation", o.getOrganisation(), "general", o.isGeneral(),
                "role", o.isGeneral() ? null : roleSummary(lookup.apply(o.getRoleId())),
                "detail", o.getDetail(), "requirement", o.getRequirementLabel(),
                "location", o.getLocation(), "mode", o.getMode().getLabel(), "skills", o.getSkills(),
                "window", o.getWindow(), "postedOn", date(o.getPostedOn()),
                "origin", obj("code", o.getOrigin().name(), "label", o.getOrigin().getLabel(), "explanation", o.getOrigin().getExplanation()),
                "provenance", obj("sourceName", p.sourceName(), "applyUrl", p.applyUrl(), "eligibility", p.eligibility(),
                        "deadline", p.deadline(), "verifiedOn", date(p.verifiedOn())));
        if (s != null) {
            Eligibility e = o.checkEligibility(s);
            m.put("forYou", obj("eligible", e.eligible(), "reason", e.reason(), "saved", s.isSaved(o.getId())));
        }
        return m;
    }

    // ------------------------------------------------------------------ market

    public static Map<String, Object> statistics(MarketInsights mi, boolean demo) {
        return obj("demo", demo, "total", mi.total(), "rolesRepresented", mi.rolesRepresented(),
                "flexibleSharePercent", mi.flexibleSharePercent(),
                "listingsByRole", counts(mi.listingsByRole(8)), "topSkills", counts(mi.topSkills(8)),
                "byKind", counts(mi.byKind()));
    }

    private static List<Object> counts(Map<String, Integer> m) {
        List<Object> out = new ArrayList<>();
        m.forEach((k, v) -> out.add(obj("label", k, "count", v)));
        return out;
    }

    // ---------------------------------------------------------------- subjects

    public static Map<String, Object> subject(Subject s, Function<String, Role> lookup) {
        List<Object> roles = new ArrayList<>();
        s.getRoleUsage().forEach((rid, usage) -> roles.add(obj("role", roleSummary(lookup.apply(rid)), "usage", usage)));
        return obj("id", s.getId(), "name", s.getName(), "semester", s.getSemester(), "summary", s.getSummary(), "roles", roles);
    }
}

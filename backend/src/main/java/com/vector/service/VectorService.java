package com.vector.service;

import com.vector.assessment.Assessment;
import com.vector.assessment.Question;
import com.vector.assessment.Option;
import com.vector.data.Catalog;
import com.vector.data.CsvOpportunityImporter;
import com.vector.data.DatasetInfo;
import com.vector.data.MarketInsights;
import com.vector.data.OpportunityRepository;
import com.vector.data.SampleOpportunities;
import com.vector.data.SeedCatalog;
import com.vector.data.VerifiedProgrammes;
import com.vector.engine.BranchMatcher;
import com.vector.engine.DemandMatcher;
import com.vector.engine.RecommendationEngine;
import com.vector.engine.RoleMatch;
import com.vector.engine.SubjectMatcher;
import com.vector.engine.WorkFitMatcher;
import com.vector.model.Branch;
import com.vector.model.Opportunity;
import com.vector.model.Role;
import com.vector.model.Student;
import com.vector.model.Subject;
import com.vector.roadmap.PersonalRoadmap;
import com.vector.roadmap.RoadmapLibrary;
import com.vector.roadmap.RoadmapPlanner;
import com.vector.roadmap.RoadmapStage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Everything the web app can do, expressed in domain terms. It loads a student,
 * calls the existing domain classes, and saves the student again. It knows
 * nothing about HTTP or JSON responses, so a Spring controller could call it
 * exactly as the current HTTP handlers do.
 */
public class VectorService {
    public static final int MIN_TOKEN_LENGTH = 16;
    public static final int MAX_NAME_LENGTH = 60;
    public static final int MAX_CSV_CHARS = 1_000_000;
    private static final Pattern SLUG = Pattern.compile("[a-z0-9][a-z0-9-]{0,63}");
    private static final String SNAPSHOT_FILE = "snapshot.csv";

    public enum AssessmentMode { FULL, SKILLS }

    public record CreatedProfile(ProfileId id, Student student) {
    }

    public record ProfileUpdate(String name, String branch, Integer semester, Integer weeklyHours) {
    }

    public record OpportunityView(List<Opportunity> verified, List<Opportunity> listings,
                                  DatasetInfo dataset, boolean listingsAreDemo, boolean demoIncluded) {
    }

    public record MarketView(boolean meaningful, boolean demoPreview, DatasetInfo dataset,
                             MarketInsights insights, Collection<Role> roles) {
    }

    public record ImportOutcome(int imported, List<String> problems, boolean applied) {
    }

    private final Catalog catalog;
    private final RoadmapLibrary library;
    private final RoadmapPlanner planner;
    private final RecommendationEngine engine;
    private final OpportunityRepository opportunities;
    private final MarketInsights insights;
    private final StudentRepository students;
    private final Path dataDir;
    private final byte[] curatorToken;
    private final Object mutex = new Object();

    /**
     * @param curatorToken secret for curator actions; empty or shorter than
     *                     {@value #MIN_TOKEN_LENGTH} characters disables them
     */
    public VectorService(StudentRepository students, Path dataDir, String curatorToken) {
        this.students = students;
        this.dataDir = dataDir;
        this.catalog = SeedCatalog.create();
        this.library = RoadmapLibrary.loadBundled();
        for (Role r : catalog.getRoles()) {
            if (!library.hasPath(r.getId())) {
                throw new IllegalStateException("Role " + r.getId() + " has no roadmap path");
            }
        }
        this.planner = new RoadmapPlanner(library);
        this.opportunities = new OpportunityRepository(VerifiedProgrammes.create(),
                SampleOpportunities.create(), SampleOpportunities.INFO);
        // Same matchers and weights as the desktop app's AppContext.
        this.engine = new RecommendationEngine(List.of(
                new WorkFitMatcher(0.73),
                new SubjectMatcher(catalog, 0.12),
                new BranchMatcher(0.10),
                new DemandMatcher(0.05)), catalog, library);
        this.insights = new MarketInsights(opportunities, catalog);
        this.curatorToken = curatorToken != null && curatorToken.length() >= MIN_TOKEN_LENGTH
                ? curatorToken.getBytes(StandardCharsets.UTF_8) : null;
        loadSavedSnapshot();
    }

    public boolean curatorEnabled() {
        return curatorToken != null;
    }

    public Catalog catalog() {
        return catalog;
    }

    public RoadmapLibrary library() {
        return library;
    }

    // --------------------------------------------------------------- profiles

    public CreatedProfile createProfile(String name, String branch, Integer semester) {
        Student s = guard(() -> new Student(cleanName(name), parseBranch(branch), requireInt(semester, "semester")));
        ProfileId id;
        synchronized (mutex) {
            do {
                id = ProfileId.random();
            } while (students.exists(id));
            students.save(id, s);
        }
        return new CreatedProfile(id, s);
    }

    public Student profile(ProfileId id) {
        return students.find(id).orElseThrow(() -> new NotFoundException("profile_not_found", "No profile with that id"));
    }

    public Student updateProfile(ProfileId id, ProfileUpdate u) {
        return mutate(id, s -> {
            if (u.name() != null) {
                s.rename(cleanName(u.name()));
            }
            if (u.branch() != null) {
                s.setBranch(parseBranch(u.branch()));
            }
            if (u.semester() != null) {
                s.setSemester(u.semester());
            }
            if (u.weeklyHours() != null) {
                s.setWeeklyHours(u.weeklyHours());
            }
        });
    }

    // ------------------------------------------------------------- assessment

    public Assessment assessment(ProfileId id, AssessmentMode mode) {
        Student s = profile(id);
        return mode == AssessmentMode.SKILLS ? catalog.buildSkillCheck() : catalog.buildAssessment(s);
    }

    /** Scores answers given as question id to a single option index each. */
    public Student submitAssessment(ProfileId id, AssessmentMode mode, Map<String, Integer> answers) {
        Map<String, List<Integer>> lists = new LinkedHashMap<>();
        answers.forEach((k, v) -> lists.put(k, v == null ? null : List.of(v)));
        return submitAnswers(id, mode, lists);
    }

    /**
     * Scores answers given as question id to the chosen option indexes. Every
     * question must be answered exactly once; a multi-choice question (such as the
     * subject question) accepts up to its own limit of options.
     */
    public Student submitAnswers(ProfileId id, AssessmentMode mode, Map<String, List<Integer>> answers) {
        return mutate(id, s -> {
            Assessment a = mode == AssessmentMode.SKILLS ? catalog.buildSkillCheck() : catalog.buildAssessment(s);
            Set<String> expected = new HashSet<>();
            for (int i = 0; i < a.size(); i++) {
                expected.add(a.get(i).getId());
            }
            if (!expected.equals(answers.keySet())) {
                Set<String> missing = new HashSet<>(expected);
                missing.removeAll(answers.keySet());
                Set<String> unknown = new HashSet<>(answers.keySet());
                unknown.removeAll(expected);
                throw new ValidationException("answers_mismatch", "Answers must cover exactly the questions asked."
                        + (missing.isEmpty() ? "" : " Missing: " + missing.size() + ".")
                        + (unknown.isEmpty() ? "" : " Unknown: " + unknown.size() + ".")
                        + " Reload the questions if your profile changed.");
            }
            for (int i = 0; i < a.size(); i++) {
                Question q = a.get(i);
                List<Option> opts = q.getOptions();
                List<Integer> indexes = answers.get(q.getId());
                if (indexes == null || indexes.isEmpty()) {
                    throw new ValidationException("invalid_answer", "Answer for " + q.getId() + " is missing");
                }
                List<Option> chosen = new ArrayList<>();
                for (Integer idx : indexes) {
                    if (idx == null || idx < 0 || idx >= opts.size()) {
                        throw new ValidationException("invalid_answer", "Answer for " + q.getId()
                                + " must be an option index from 0 to " + (opts.size() - 1));
                    }
                    chosen.add(opts.get(idx));
                }
                try {
                    a.answer(i, chosen);
                } catch (IllegalArgumentException e) {
                    throw new ValidationException("invalid_answer", "Answer for " + q.getId() + ": " + e.getMessage());
                }
            }
            if (mode == AssessmentMode.SKILLS) {
                s.recordSkillCheck(a.evaluate());
            } else {
                s.recordAssessment(a.evaluate(), LocalDate.now());
            }
        });
    }

    public List<RoleMatch> recommendations(ProfileId id) {
        return engine.recommend(profile(id), catalog.getRoles());
    }

    public RecommendationEngine engine() {
        return engine;
    }

    // ------------------------------------------------------------------ roles

    public Collection<Role> roles() {
        return catalog.getRoles();
    }

    public Role role(String roleId) {
        checkSlug(roleId, "role");
        return catalog.findRole(roleId).orElseThrow(() -> new NotFoundException("role_not_found", "No role with that id"));
    }

    /** This student's match for one role, ranked against all roles so confidence is meaningful. */
    public RoleMatch matchFor(ProfileId id, Role role) {
        return recommendations(id).stream().filter(m -> m.role().equals(role)).findFirst().orElseThrow();
    }

    public List<Subject> subjectsFeeding(String roleId) {
        return catalog.subjectsFeeding(roleId);
    }

    public List<Subject> subjects(String branch, Integer semester) {
        Branch b = parseBranch(branch);
        int sem = requireInt(semester, "semester");
        if (sem < 1 || sem > 8) {
            throw new ValidationException("invalid_semester", "Semester must be between 1 and 8");
        }
        return catalog.subjectsFor(b, sem);
    }

    // --------------------------------------------------------------- roadmaps

    public Student follow(ProfileId id, String roleId) {
        Role r = role(roleId);
        return mutate(id, s -> {
            if (s.isTracking(r.getId())) {
                return;
            }
            if (s.getTrackedRoles().size() >= Student.MAX_TRACKED_ROLES) {
                throw new ConflictException("too_many_roadmaps", "You can follow up to "
                        + Student.MAX_TRACKED_ROLES + " roadmaps. Stop following one first.");
            }
            s.track(r.getId());
        });
    }

    public Student unfollow(ProfileId id, String roleId) {
        Role r = role(roleId);
        return mutate(id, s -> {
            if (!s.isTracking(r.getId())) {
                throw new NotFoundException("not_following", "You are not following that roadmap");
            }
            s.untrack(r.getId());
        });
    }

    public PersonalRoadmap roadmap(ProfileId id, String roleId) {
        Role r = role(roleId);
        return planner.plan(profile(id), r);
    }

    public PersonalRoadmap roadmap(Student s, Role r) {
        return planner.plan(s, r);
    }

    public Student setStageDone(ProfileId id, String stageId, boolean done) {
        RoadmapStage st = stage(stageId);
        return mutate(id, s -> s.setStageDone(st.getId(), done));
    }

    public Student setCriterion(ProfileId id, String stageId, int index, boolean ticked) {
        RoadmapStage st = stage(stageId);
        if (index < 0 || index >= st.getCriteria().size()) {
            throw new NotFoundException("criterion_not_found", "Stage " + st.getId() + " has criteria 0 to "
                    + (st.getCriteria().size() - 1));
        }
        return mutate(id, s -> s.setCriterionTicked(st.criterionKey(index), ticked));
    }

    public Student resourceOpened(ProfileId id, String resourceId) {
        checkSlug(resourceId, "resource");
        library.resource(resourceId).orElseThrow(() -> new NotFoundException("resource_not_found", "No resource with that id"));
        return mutate(id, s -> s.noteResourceOpened(resourceId));
    }

    private RoadmapStage stage(String stageId) {
        checkSlug(stageId, "stage");
        return library.stage(stageId).orElseThrow(() -> new NotFoundException("stage_not_found", "No stage with that id"));
    }

    // ---------------------------------------------------------- opportunities

    public OpportunityView opportunities(boolean includeDemo) {
        synchronized (mutex) {
            boolean demo = opportunities.listingsAreDemo();
            List<Opportunity> listings = demo && !includeDemo ? List.of() : opportunities.listings();
            return new OpportunityView(opportunities.verified(), listings, opportunities.getInfo(), demo, demo && includeDemo);
        }
    }

    public Student setSaved(ProfileId id, String opportunityId, boolean saved) {
        checkSlug(opportunityId, "opportunity");
        synchronized (mutex) {
            opportunities.find(opportunityId)
                    .orElseThrow(() -> new NotFoundException("opportunity_not_found", "No opportunity with that id"));
        }
        return mutate(id, s -> {
            if (s.isSaved(opportunityId) != saved) {
                s.toggleSaved(opportunityId);
            }
        });
    }

    public MarketView market(boolean demoPreview) {
        synchronized (mutex) {
            boolean meaningful = insights.isMeaningful();
            return new MarketView(meaningful, !meaningful && demoPreview, opportunities.getInfo(), insights, catalog.getRoles());
        }
    }

    // ----------------------------------------------------------------- curator

    public ImportOutcome curatorImport(String token, String csv) {
        requireCurator(token);
        if (csv == null || csv.isBlank()) {
            throw new ValidationException("empty_csv", "The CSV body is empty");
        }
        if (csv.length() > MAX_CSV_CHARS) {
            throw new ValidationException("csv_too_large", "The CSV is larger than the allowed size");
        }
        synchronized (mutex) {
            try {
                Path tmp = Files.createTempFile(dataDir, "import-", ".csv");
                try {
                    Files.writeString(tmp, csv, StandardCharsets.UTF_8);
                    CsvOpportunityImporter.Result r = new CsvOpportunityImporter(catalog).read(tmp);
                    if (r.opportunities().isEmpty()) {
                        return new ImportOutcome(0, r.problems(), false);
                    }
                    Files.move(tmp, dataDir.resolve(SNAPSHOT_FILE), StandardCopyOption.REPLACE_EXISTING);
                    apply(r);
                    return new ImportOutcome(r.opportunities().size(), r.problems(), true);
                } finally {
                    Files.deleteIfExists(tmp);
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Could not store the snapshot", e);
            }
        }
    }

    public void curatorReset(String token) {
        requireCurator(token);
        synchronized (mutex) {
            try {
                Files.deleteIfExists(dataDir.resolve(SNAPSHOT_FILE));
            } catch (IOException e) {
                throw new UncheckedIOException("Could not remove the snapshot", e);
            }
            opportunities.replace(SampleOpportunities.create(), SampleOpportunities.INFO);
        }
    }

    private void requireCurator(String token) {
        if (curatorToken == null) {
            throw new UnauthorizedException("curator_disabled",
                    "Curator actions are disabled because no curator token is configured on the server");
        }
        byte[] given = token == null ? new byte[0] : token.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(curatorToken, given)) {
            throw new UnauthorizedException("invalid_curator_token", "Missing or wrong curator token");
        }
    }

    private void loadSavedSnapshot() {
        Path p = dataDir.resolve(SNAPSHOT_FILE);
        if (!Files.isRegularFile(p)) {
            return;
        }
        try {
            CsvOpportunityImporter.Result r = new CsvOpportunityImporter(catalog).read(p);
            if (!r.opportunities().isEmpty()) {
                apply(r);
            }
        } catch (IOException e) {
            System.err.println("Saved snapshot could not be read: " + e.getMessage());
        }
    }

    private void apply(CsvOpportunityImporter.Result r) {
        opportunities.replace(r.opportunities(), new DatasetInfo("Imported snapshot", r.latestPosting(), false,
                "Imported by a curator. Listings are as accurate as the file they came from, dated by their most "
                        + "recent posting. Check each apply link before relying on it."));
    }

    // ----------------------------------------------------------------- helpers

    private interface Change {
        void apply(Student s);
    }

    /** Loads, changes and saves one student atomically. Domain validation errors become ValidationExceptions. */
    private Student mutate(ProfileId id, Change change) {
        synchronized (mutex) {
            Student s = profile(id);
            guard(() -> {
                change.apply(s);
                return null;
            });
            students.save(id, s);
            return s;
        }
    }

    private static <T> T guard(java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (ServiceException e) {
            throw e;
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new ValidationException("invalid_input", e.getMessage());
        }
    }

    private static String cleanName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("invalid_name", "Name is required");
        }
        String n = name.strip();
        if (n.length() > MAX_NAME_LENGTH) {
            throw new ValidationException("invalid_name", "Name must be at most " + MAX_NAME_LENGTH + " characters");
        }
        if (n.codePoints().anyMatch(Character::isISOControl)) {
            throw new ValidationException("invalid_name", "Name cannot contain control characters");
        }
        return n;
    }

    private static Branch parseBranch(String code) {
        if (code == null) {
            throw new ValidationException("invalid_branch", "Branch is required");
        }
        for (Branch b : Branch.values()) {
            if (b.name().equals(code)) {
                return b;
            }
        }
        throw new ValidationException("invalid_branch", "Branch must be one of " + List.of(Branch.values()).stream().map(Enum::name).toList());
    }

    private static int requireInt(Integer v, String field) {
        if (v == null) {
            throw new ValidationException("invalid_" + field, field + " is required");
        }
        return v;
    }

    private static void checkSlug(String id, String kind) {
        if (id == null || !SLUG.matcher(id).matches()) {
            throw new ValidationException("invalid_" + kind + "_id", "Invalid " + kind + " id");
        }
    }

    public Optional<Opportunity> findOpportunity(String id) {
        synchronized (mutex) {
            return opportunities.find(id);
        }
    }
}

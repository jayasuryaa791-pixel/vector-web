package com.vector.data;

import com.vector.engine.BranchMatcher;
import com.vector.engine.DemandMatcher;
import com.vector.engine.WorkFitMatcher;
import com.vector.engine.RecommendationEngine;
import com.vector.engine.RoleMatch;
import com.vector.engine.SubjectMatcher;
import com.vector.model.Branch;
import com.vector.model.Curator;
import com.vector.model.Student;
import com.vector.model.User;
import com.vector.roadmap.PersonalRoadmap;
import com.vector.roadmap.RoadmapLibrary;
import com.vector.roadmap.RoadmapPlanner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Wires the application together and is the single source of truth for shared state. */
public class AppContext {
    private final Catalog catalog;
    private final OpportunityRepository opportunities;
    private final DataStore store;
    private final RecommendationEngine engine;
    private final MarketInsights insights;
    private final RoadmapLibrary library;
    private final RoadmapPlanner planner;
    private final Curator curator = new Curator("Data curator");
    private final List<Runnable> listeners = new ArrayList<>();
    private Student student;
    private User activeUser;
    private List<String> lastImportProblems = List.of();

    public AppContext(DataStore store) {
        this.store = store;
        this.catalog = SeedCatalog.create();
        this.library = RoadmapLibrary.loadBundled();
        this.planner = new RoadmapPlanner(library);
        for (var r : catalog.getRoles()) {
            if (!library.hasPath(r.getId())) {
                throw new IllegalStateException("Role " + r.getId() + " has no roadmap path");
            }
        }
        this.opportunities = new OpportunityRepository(VerifiedProgrammes.create(),
                SampleOpportunities.create(), SampleOpportunities.INFO);
        this.engine = new RecommendationEngine(List.of(
                new WorkFitMatcher(0.73),
                new SubjectMatcher(catalog, 0.12),
                new BranchMatcher(0.10),
                new DemandMatcher(0.05)), catalog, library);
        this.insights = new MarketInsights(opportunities, catalog);
        this.student = store.loadStudent().orElse(null);
        this.activeUser = student;
        store.loadSnapshotPath().filter(Files::exists).ifPresent(p -> {
            try {
                applySnapshot(p);
            } catch (IOException e) {
                System.err.println("Saved snapshot could not be loaded: " + e.getMessage());
            }
        });
    }

    public Catalog catalog() {
        return catalog;
    }

    public OpportunityRepository opportunities() {
        return opportunities;
    }

    public MarketInsights insights() {
        return insights;
    }

    public RecommendationEngine engine() {
        return engine;
    }

    public RoadmapLibrary library() {
        return library;
    }

    public RoadmapPlanner planner() {
        return planner;
    }

    public PersonalRoadmap roadmapFor(String roleId) {
        return planner.plan(student, catalog.getRole(roleId));
    }

    public DataStore store() {
        return store;
    }

    public boolean needsOnboarding() {
        return student == null;
    }

    public Student student() {
        return student;
    }

    public void createStudent(String name, Branch branch, int semester) {
        student = new Student(name, branch, semester);
        activeUser = student;
        persist();
        notifyChanged();
    }

    public User activeUser() {
        return activeUser;
    }

    public boolean isCuratorMode() {
        return activeUser == curator;
    }

    public void setCuratorMode(boolean on) {
        activeUser = on ? curator : student;
        notifyChanged();
    }

    public List<RoleMatch> recommendations() {
        return engine.recommend(student, catalog.getRoles());
    }

    /** Saves the student without asking views to rebuild. */
    public void persist() {
        if (student != null) {
            store.saveStudent(student);
        }
    }

    public void onChange(Runnable listener) {
        listeners.add(listener);
    }

    public void notifyChanged() {
        for (Runnable r : List.copyOf(listeners)) {
            r.run();
        }
    }

    public List<String> lastImportProblems() {
        return lastImportProblems;
    }

    /** Imports a CSV snapshot. Only a user who can manage data may do this. */
    public CsvOpportunityImporter.Result importSnapshot(Path file) throws IOException {
        if (!activeUser.canManageData()) {
            throw new IllegalStateException("Switch to curator mode to import data.");
        }
        CsvOpportunityImporter.Result result = applySnapshot(file);
        if (!result.opportunities().isEmpty()) {
            store.saveSnapshotPath(file);
        }
        notifyChanged();
        return result;
    }

    private CsvOpportunityImporter.Result applySnapshot(Path file) throws IOException {
        CsvOpportunityImporter.Result result = new CsvOpportunityImporter(catalog).read(file);
        lastImportProblems = result.problems();
        if (!result.opportunities().isEmpty()) {
            String name = file.getFileName().toString();
            opportunities.replace(result.opportunities(), new DatasetInfo(
                    "Imported snapshot · " + name, result.latestPosting(), false,
                    "Imported from " + name + ". Listings are as accurate as the file they came from, "
                            + "dated by their most recent posting. Check each apply link before relying on it."));
        }
        return result;
    }

    public void restoreSampleData() {
        if (!activeUser.canManageData()) {
            throw new IllegalStateException("Switch to curator mode to change data.");
        }
        opportunities.replace(SampleOpportunities.create(), SampleOpportunities.INFO);
        store.saveSnapshotPath(null);
        lastImportProblems = List.of();
        notifyChanged();
    }

    public void resetEverything() {
        store.clearAll();
        student = null;
        activeUser = null;
        opportunities.replace(SampleOpportunities.create(), SampleOpportunities.INFO);
    }
}

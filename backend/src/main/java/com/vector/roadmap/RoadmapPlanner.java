package com.vector.roadmap;

import com.vector.model.Role;
import com.vector.model.SkillArea;
import com.vector.model.Student;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Turns a role's stage list into a personal plan. It adapts to:
 * what the student already knows (skill check), their branch, their semester,
 * the hours they can give each week, and the progress they have recorded.
 */
public class RoadmapPlanner {
    static final int FINAL_SEMESTER = 8;
    /** Assume we are roughly half-way through the current semester. */
    static final int WEEKS_LEFT_IN_CURRENT = 12;
    /** A semester plus its share of breaks, in calendar weeks. */
    static final int WEEKS_PER_SEMESTER = 24;
    private static final int PLACEMENT_SEMESTER = 6;

    private final RoadmapLibrary library;

    public RoadmapPlanner(RoadmapLibrary library) {
        this.library = library;
    }

    public RoadmapLibrary getLibrary() {
        return library;
    }

    public PersonalRoadmap plan(Student student, Role role) {
        List<RoadmapStage> path = library.pathFor(role.getId());
        int weekly = student.getWeeklyHours();
        Set<String> finished = new HashSet<>();
        int coveredCount = 0;
        int coveredHours = 0;
        for (RoadmapStage s : path) {
            if (student.isStageDone(s.getId())) {
                finished.add(s.getId());
            } else if (isCovered(student, s)) {
                finished.add(s.getId());
                coveredCount++;
                coveredHours += s.getHours();
            }
        }

        List<PlannedStage> out = new ArrayList<>();
        double cursorHours = 0;
        int remaining = 0;
        int optionalHours = 0;
        boolean currentAssigned = false;
        boolean parallelInterviews = student.getSemester() >= PLACEMENT_SEMESTER;

        for (RoadmapStage s : path) {
            int ticked = (int) java.util.stream.IntStream.range(0, s.getCriteria().size())
                    .filter(i -> student.isCriterionTicked(s.criterionKey(i))).count();
            List<String> missing = s.getPrerequisites().stream()
                    .filter(p -> !finished.contains(p))
                    .map(p -> library.stage(p).map(RoadmapStage::getTitle).orElse(p))
                    .toList();

            if (student.isStageDone(s.getId())) {
                out.add(new PlannedStage(s, StageStatus.DONE, 0, 0, "Completed", ticked, List.of(), ""));
                continue;
            }
            if (isCovered(student, s)) {
                out.add(new PlannedStage(s, StageStatus.COVERED, 0, 0, "Skim and confirm", ticked, List.of(),
                        "Your skill check says you can already " + s.getArea().anchor(student.getSkill(s.getArea()))
                                .toLowerCase().replaceFirst("^i ", "") + ". Check the completion list; if it holds, mark it done."));
                continue;
            }
            int hours = remainingHours(s, ticked);
            if (s.isOptional()) {
                optionalHours += hours;
                out.add(new PlannedStage(s, StageStatus.OPTIONAL, 0, 0, "If you have time", ticked, missing,
                        "Optional. Useful, but the core path does not depend on it."));
                continue;
            }
            boolean interview = s.getId().startsWith("interview-");
            if (interview && parallelInterviews) {
                int weeks = (int) Math.ceil((double) hours / Math.max(1, weekly / 2.0));
                String when = missing.isEmpty() ? "Start now, alongside other stages" : "Alongside other stages, once ready";
                StageStatus st = missing.isEmpty() ? StageStatus.READY : StageStatus.WAITING;
                if (!currentAssigned && missing.isEmpty()) {
                    st = StageStatus.CURRENT;
                    currentAssigned = true;
                }
                out.add(new PlannedStage(s, st, 1, weeks, when, ticked, missing,
                        "You're in semester " + student.getSemester()
                                + ", so placement preparation runs in parallel instead of waiting for the end of the path."));
                remaining += hours;
                continue;
            }
            int start = (int) Math.floor(cursorHours / weekly) + 1;
            cursorHours += hours;
            int end = Math.max(start, (int) Math.ceil(cursorHours / weekly));
            remaining += hours;
            StageStatus status;
            if (!missing.isEmpty()) {
                status = StageStatus.WAITING;
            } else if (!currentAssigned) {
                status = StageStatus.CURRENT;
                currentAssigned = true;
            } else {
                status = StageStatus.READY;
            }
            String note = ticked > 0 ? ticked + " of " + s.getCriteria().size()
                    + " completion points ticked, so less time is planned." : "";
            out.add(new PlannedStage(s, status, start, end, when(student.getSemester(), start, end), ticked, missing, note));
        }

        int weeksNeeded = (int) Math.ceil(cursorHours / weekly);
        int weeksLeft = weeksUntilGraduation(student.getSemester());
        String finish = weeksNeeded == 0 ? "Core path complete" : "around " + semesterLabel(student.getSemester(), weeksNeeded);

        List<String> notes = new ArrayList<>();
        if (student.getSemester() <= 2) {
            notes.add("You're in first year. Treat the first two or three stages as exploration: they are useful for every role, so you lose nothing if you change direction.");
        }
        if (!role.suits(student.getBranch())) {
            notes.add("From " + student.getBranch().getCode() + " this is a less common route. The plan does not assume "
                    + "coursework you may not have, so programming starts from the beginning unless your skill check says otherwise.");
        }
        if (student.hasSkillCheck()) {
            if (coveredCount > 0) {
                notes.add(coveredCount + (coveredCount == 1 ? " stage is" : " stages are") + " marked as already covered from your skill check, saving about "
                        + coveredHours + " hours. Skim them to be sure.");
            }
        } else {
            notes.add("You haven't done the skill check yet, so the plan assumes you are starting from scratch.");
        }
        if (weeksNeeded > 0) {
            notes.add("At " + weekly + " hours a week the core path takes about " + weeksNeeded + " weeks, finishing "
                    + finish + ".");
            if (weeksNeeded > weeksLeft) {
                int needed = (int) Math.ceil((double) remaining / Math.max(1, weeksLeft));
                notes.add("That runs past semester 8. About " + needed
                        + " hours a week would finish in time, or skip the optional stages and focus on one capstone.");
            }
        }
        return new PersonalRoadmap(role, out, weekly, remaining, optionalHours, weeksNeeded, weeksLeft, finish, notes);
    }

    static boolean isCovered(Student student, RoadmapStage s) {
        SkillArea area = s.getArea();
        return area.isAssessed() && s.getLevel() > 0 && student.getSkill(area) >= s.getLevel();
    }

    /** Hours still needed for a stage; each ticked completion point removes a share of up to half the time. */
    static int remainingHours(RoadmapStage s, int ticked) {
        double share = s.getCriteria().isEmpty() ? 0 : (double) ticked / s.getCriteria().size();
        return (int) Math.ceil(s.getHours() * (1 - 0.5 * share));
    }

    static int weeksUntilGraduation(int semester) {
        return WEEKS_LEFT_IN_CURRENT + (FINAL_SEMESTER - semester) * WEEKS_PER_SEMESTER;
    }

    /** The semester a given week (counting from now) falls in. */
    static int semesterAt(int currentSemester, int week) {
        if (week <= WEEKS_LEFT_IN_CURRENT) {
            return currentSemester;
        }
        return currentSemester + (int) Math.ceil((week - WEEKS_LEFT_IN_CURRENT) / (double) WEEKS_PER_SEMESTER);
    }

    static String semesterLabel(int currentSemester, int week) {
        int s = semesterAt(currentSemester, week);
        return s > FINAL_SEMESTER ? "after semester 8" : "semester " + s;
    }

    static String when(int currentSemester, int start, int end) {
        int a = semesterAt(currentSemester, start);
        int b = semesterAt(currentSemester, end);
        String weeks = start == end ? "Week " + start : "Weeks " + start + "–" + end;
        String sem;
        if (a > FINAL_SEMESTER) {
            sem = "after Sem 8";
        } else if (a == b) {
            sem = "Sem " + a;
        } else {
            sem = "Sem " + a + "–" + (b > FINAL_SEMESTER ? "8+" : String.valueOf(b));
        }
        return weeks + " · " + sem;
    }
}

package com.vector.roadmap;

import com.vector.model.Role;

import java.util.List;
import java.util.Optional;

/** A role's roadmap adapted to one student's semester, branch, skills and weekly time. */
public record PersonalRoadmap(Role role, List<PlannedStage> stages, int weeklyHours,
                              int remainingHours, int optionalHours, int weeksNeeded,
                              int weeksUntilGraduation, String finishLabel, List<String> notes) {

    public PersonalRoadmap {
        stages = List.copyOf(stages);
        notes = List.copyOf(notes);
    }

    public boolean fitsBeforeGraduation() {
        return weeksNeeded <= weeksUntilGraduation;
    }

    /** Hours per week needed to finish the core path by the end of semester 8. */
    public int hoursNeededToFinishInTime() {
        if (weeksUntilGraduation <= 0) {
            return remainingHours;
        }
        return (int) Math.ceil((double) remainingHours / weeksUntilGraduation);
    }

    public Optional<PlannedStage> current() {
        return stages.stream().filter(p -> p.status() == StageStatus.CURRENT).findFirst();
    }

    public long finishedCount() {
        return stages.stream().filter(p -> p.status().isFinished()).count();
    }

    public long coreCount() {
        return stages.stream().filter(p -> !p.stage().isOptional()).count();
    }

    /** Share of core (non-optional) stages finished or already covered. */
    public double progress() {
        long core = coreCount();
        if (core == 0) {
            return 0;
        }
        long done = stages.stream().filter(p -> !p.stage().isOptional() && p.status().isFinished()).count();
        return (double) done / core;
    }
}

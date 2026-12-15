package com.vector.roadmap;

import java.util.List;

/**
 * A stage placed on one student's timeline. {@code startWeek} and {@code endWeek}
 * count from today; both are 0 for stages that need no more time.
 */
public record PlannedStage(RoadmapStage stage, StageStatus status, int startWeek, int endWeek,
                           String whenLabel, int criteriaTicked, List<String> missingPrerequisites,
                           String adaptationNote) {

    public PlannedStage {
        missingPrerequisites = List.copyOf(missingPrerequisites);
        adaptationNote = adaptationNote == null ? "" : adaptationNote;
    }

    public int criteriaTotal() {
        return stage.getCriteria().size();
    }

    public boolean isScheduled() {
        return endWeek > 0;
    }
}

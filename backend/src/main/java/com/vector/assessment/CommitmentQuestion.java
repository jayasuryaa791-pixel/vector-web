package com.vector.assessment;

import java.util.List;

/** How much time a student can realistically give each week. Used to pace the roadmap, not to judge. */
public class CommitmentQuestion extends Question {
    private static final String HOURS = "hours";

    public CommitmentQuestion() {
        super("commitment", "Outside classes and assignments, how much time can you realistically give each week?",
                List.of(Option.of("About 3 hours: busy semester, steady progress", HOURS, 3),
                        Option.of("About 6 hours: an hour most days", HOURS, 6),
                        Option.of("About 10 hours: this is a real priority for me", HOURS, 10),
                        Option.of("15 hours or more: I want to go fast", HOURS, 15)));
    }

    @Override
    public String getCategory() {
        return "Time you have";
    }

    @Override
    public String getHint() {
        return "Be honest. A plan you can keep beats an ambitious one you drop. You can change this later.";
    }

    @Override
    public void apply(Option chosen, ScoreSheet sheet) {
        sheet.setWeeklyHours(chosen.weights().get(HOURS).intValue());
    }
}

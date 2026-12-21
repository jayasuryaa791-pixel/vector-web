package com.vector.assessment;

import java.util.List;

/**
 * A question in the career assessment. Every question type turns the chosen
 * option into evidence differently, by overriding {@link #apply}.
 */
public abstract class Question {
    private final String id;
    private final String prompt;
    private final List<Option> options;

    protected Question(String id, String prompt, List<Option> options) {
        if (options == null || options.size() < 2) {
            throw new IllegalArgumentException("A question needs at least two options");
        }
        this.id = id;
        this.prompt = prompt;
        this.options = List.copyOf(options);
    }

    public String getId() {
        return id;
    }

    public String getPrompt() {
        return prompt;
    }

    public List<Option> getOptions() {
        return options;
    }

    /** Short category name shown above the prompt. */
    public abstract String getCategory();

    /** Optional guidance shown under the prompt. */
    public String getHint() {
        return "";
    }

    /** Adds the evidence carried by the chosen option to the score sheet. */
    public abstract void apply(Option chosen, ScoreSheet sheet);

    /** How many options a student may pick. Most questions take exactly one. */
    public int getMaxChoices() {
        return 1;
    }

    /** Index of an option that must be chosen on its own (such as "None of these"), or -1. */
    public int getExclusiveOptionIndex() {
        return -1;
    }

    /**
     * Checks that a set of chosen options is a valid answer to this question.
     * Single-choice questions accept exactly one of their own options.
     */
    public void validateChoices(List<Option> chosen) {
        if (chosen == null || chosen.isEmpty()) {
            throw new IllegalArgumentException("Choose an answer");
        }
        if (chosen.size() > getMaxChoices()) {
            throw new IllegalArgumentException(getMaxChoices() == 1
                    ? "Choose only one answer" : "Choose at most " + getMaxChoices() + " answers");
        }
        if (new java.util.HashSet<>(chosen).size() != chosen.size()) {
            throw new IllegalArgumentException("The same answer was chosen twice");
        }
        for (Option o : chosen) {
            if (!options.contains(o)) {
                throw new IllegalArgumentException("Option does not belong to this question");
            }
        }
        int exclusive = getExclusiveOptionIndex();
        if (exclusive >= 0 && chosen.size() > 1 && chosen.contains(options.get(exclusive))) {
            throw new IllegalArgumentException("\"" + options.get(exclusive).text() + "\" cannot be combined with other answers");
        }
    }

    /**
     * Adds the evidence from all chosen options. Single-choice questions simply
     * apply their one option; multi-choice questions override this.
     */
    public void applyChoices(List<Option> chosen, ScoreSheet sheet) {
        validateChoices(chosen);
        apply(chosen.get(0), sheet);
    }
}

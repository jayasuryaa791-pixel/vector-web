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
}

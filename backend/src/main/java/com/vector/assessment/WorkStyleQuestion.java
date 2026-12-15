package com.vector.assessment;

import java.util.List;

/** Working conditions and trade-offs that differ a lot between roles. */
public class WorkStyleQuestion extends TraitQuestion {

    public WorkStyleQuestion(String id, String prompt, List<Option> options) {
        super(id, prompt, options);
    }

    @Override
    protected double strength() {
        return 0.85;
    }

    @Override
    public String getCategory() {
        return "Work style";
    }

    @Override
    public String getHint() {
        return "Think about an ordinary week of work, not a highlight.";
    }
}

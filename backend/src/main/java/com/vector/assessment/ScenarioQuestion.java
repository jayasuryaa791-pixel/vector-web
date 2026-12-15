package com.vector.assessment;

import java.util.List;

/** A realistic problem situation. What you reach for first says a lot about the work you enjoy. */
public class ScenarioQuestion extends TraitQuestion {

    public ScenarioQuestion(String id, String prompt, List<Option> options) {
        super(id, prompt, options);
    }

    @Override
    protected double strength() {
        return 1.0;
    }

    @Override
    public String getCategory() {
        return "Problem-solving scenario";
    }

    @Override
    public String getHint() {
        return "Choose what you would genuinely want to do first, not the 'right' answer.";
    }
}

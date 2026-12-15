package com.vector.assessment;

import com.vector.model.WorkTrait;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Base for questions whose answers reveal which kinds of work a student prefers.
 * Every trait mentioned by any option counts as "asked", so choosing one option
 * is also mild evidence against the traits the other options offered.
 */
public abstract class TraitQuestion extends Question {

    protected TraitQuestion(String id, String prompt, List<Option> options) {
        super(id, prompt, options);
    }

    /** How strongly this kind of question counts compared with others. */
    protected abstract double strength();

    @Override
    public final void apply(Option chosen, ScoreSheet sheet) {
        Set<WorkTrait> offered = new HashSet<>();
        for (Option o : getOptions()) {
            for (String key : o.weights().keySet()) {
                offered.add(WorkTrait.valueOf(key));
            }
        }
        offered.forEach(sheet::askedTrait);
        for (Map.Entry<String, Double> e : chosen.weights().entrySet()) {
            sheet.addTrait(WorkTrait.valueOf(e.getKey()), e.getValue() * strength());
        }
    }
}

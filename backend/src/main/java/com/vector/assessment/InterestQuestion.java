package com.vector.assessment;

import com.vector.model.Domain;

import java.util.List;
import java.util.Map;

/** Technical interest: which area of computing pulls you in. Option weights are keyed by {@link Domain}. */
public class InterestQuestion extends Question {

    public InterestQuestion(String id, String prompt, List<Option> options) {
        super(id, prompt, options);
    }

    @Override
    public String getCategory() {
        return "Technical interests";
    }

    @Override
    public String getHint() {
        return "Pick what you would choose with a free weekend, not what sounds impressive.";
    }

    @Override
    public void apply(Option chosen, ScoreSheet sheet) {
        for (Option o : getOptions()) {
            for (String key : o.weights().keySet()) {
                sheet.askedDomain(Domain.valueOf(key));
            }
        }
        for (Map.Entry<String, Double> e : chosen.weights().entrySet()) {
            sheet.addDomain(Domain.valueOf(e.getKey()), e.getValue());
        }
    }
}

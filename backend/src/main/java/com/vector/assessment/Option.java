package com.vector.assessment;

import java.util.Map;

/** One answer to a question, with the signal it carries (keys depend on the question type). */
public record Option(String text, Map<String, Double> weights) {

    public Option {
        weights = Map.copyOf(weights);
    }

    public static Option of(String text, Object... keyValuePairs) {
        java.util.Map<String, Double> map = new java.util.LinkedHashMap<>();
        for (int i = 0; i + 1 < keyValuePairs.length; i += 2) {
            map.put(keyValuePairs[i].toString(), ((Number) keyValuePairs[i + 1]).doubleValue());
        }
        return new Option(text, map);
    }
}

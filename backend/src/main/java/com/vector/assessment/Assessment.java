package com.vector.assessment;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** One sitting of the career assessment: an ordered set of questions and the answers given so far. */
public class Assessment {
    private final List<Question> questions;
    private final Map<Integer, List<Option>> answers = new HashMap<>();

    public Assessment(List<Question> questions) {
        if (questions.isEmpty()) {
            throw new IllegalArgumentException("Assessment needs questions");
        }
        this.questions = List.copyOf(questions);
    }

    public int size() {
        return questions.size();
    }

    public Question get(int index) {
        return questions.get(index);
    }

    public void answer(int index, Option option) {
        answer(index, List.of(option));
    }

    /** Records one or more chosen options; the question decides how many it accepts. */
    public void answer(int index, List<Option> chosen) {
        questions.get(index).validateChoices(chosen);
        answers.put(index, List.copyOf(chosen));
    }

    public Optional<Option> getAnswer(int index) {
        List<Option> chosen = answers.get(index);
        return chosen == null ? Optional.empty() : Optional.of(chosen.get(0));
    }

    public List<Option> getChoices(int index) {
        return answers.getOrDefault(index, List.of());
    }

    public boolean isAnswered(int index) {
        return answers.containsKey(index);
    }

    public boolean isComplete() {
        return answers.size() == questions.size();
    }

    public ScoreSheet evaluate() {
        if (!isComplete()) {
            throw new IllegalStateException("Answer every question first");
        }
        ScoreSheet sheet = new ScoreSheet();
        for (int i = 0; i < questions.size(); i++) {
            questions.get(i).applyChoices(answers.get(i), sheet);
        }
        return sheet;
    }
}

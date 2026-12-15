package com.vector.assessment;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** One sitting of the career assessment: an ordered set of questions and the answers given so far. */
public class Assessment {
    private final List<Question> questions;
    private final Map<Integer, Option> answers = new HashMap<>();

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
        if (!questions.get(index).getOptions().contains(option)) {
            throw new IllegalArgumentException("Option does not belong to this question");
        }
        answers.put(index, option);
    }

    public Optional<Option> getAnswer(int index) {
        return Optional.ofNullable(answers.get(index));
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
            questions.get(i).apply(answers.get(i), sheet);
        }
        return sheet;
    }
}

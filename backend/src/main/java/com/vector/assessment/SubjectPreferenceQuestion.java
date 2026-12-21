package com.vector.assessment;

import com.vector.model.Subject;

import java.util.ArrayList;
import java.util.List;

/**
 * One question that lists subjects the student has already studied and lets them
 * pick up to three they enjoyed. Picked subjects are recorded as enjoyed (1.0) and
 * the other listed subjects as neutral (0.5), so the subject matcher can compare
 * them. "None of these stood out" records nothing, which keeps subjects neutral.
 */
public class SubjectPreferenceQuestion extends Question {
    public static final String ID = "subjects-enjoyed";
    public static final int MAX_CHOICES = 3;
    static final double ENJOYED = 1.0;
    static final double NEUTRAL = 0.5;
    private static final String NONE = "None of these stood out";

    private final List<Subject> subjects;

    public SubjectPreferenceQuestion(List<Subject> subjects) {
        super(ID, "Which subjects have you enjoyed studying so far?", options(subjects));
        this.subjects = List.copyOf(subjects);
    }

    private static List<Option> options(List<Subject> subjects) {
        if (subjects == null || subjects.isEmpty()) {
            throw new IllegalArgumentException("List at least one subject");
        }
        List<Option> list = new ArrayList<>();
        for (Subject s : subjects) {
            list.add(Option.of(s.getName(), s.getId(), ENJOYED));
        }
        list.add(Option.of(NONE));
        return list;
    }

    public List<Subject> getSubjects() {
        return subjects;
    }

    @Override
    public String getCategory() {
        return "Your subjects";
    }

    @Override
    public String getHint() {
        return "Pick up to three. Think about the material itself, not the teacher or your marks.";
    }

    @Override
    public int getMaxChoices() {
        return Math.min(MAX_CHOICES, subjects.size());
    }

    @Override
    public int getExclusiveOptionIndex() {
        return getOptions().size() - 1;
    }

    @Override
    public void apply(Option chosen, ScoreSheet sheet) {
        applyChoices(List.of(chosen), sheet);
    }

    @Override
    public void applyChoices(List<Option> chosen, ScoreSheet sheet) {
        validateChoices(chosen);
        if (chosen.contains(getOptions().get(getExclusiveOptionIndex()))) {
            return;
        }
        for (int i = 0; i < subjects.size(); i++) {
            sheet.rateSubject(subjects.get(i).getId(), chosen.contains(getOptions().get(i)) ? ENJOYED : NEUTRAL);
        }
    }
}

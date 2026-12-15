package com.vector.assessment;

import com.vector.model.Subject;

import java.util.List;

/** Asks how a student found a VTU subject they have already studied. */
public class SubjectQuestion extends Question {
    private static final String VALUE = "value";
    private final Subject subject;

    public SubjectQuestion(Subject subject) {
        super("subject-" + subject.getId(),
                "How did you find " + subject.getName() + "?",
                List.of(Option.of("I enjoyed the subject itself", VALUE, 1.0),
                        Option.of("It was fine", VALUE, 0.5),
                        Option.of("I didn't enjoy it", VALUE, 0.0),
                        Option.of("I haven't really studied it yet")));
        this.subject = subject;
    }

    public Subject getSubject() {
        return subject;
    }

    @Override
    public String getCategory() {
        return "Your subjects · Semester " + subject.getSemester();
    }

    @Override
    public String getHint() {
        return "Think about the material, not the teacher or your marks.";
    }

    @Override
    public void apply(Option chosen, ScoreSheet sheet) {
        Double value = chosen.weights().get(VALUE);
        if (value != null) {
            sheet.rateSubject(subject.getId(), value);
        }
    }
}

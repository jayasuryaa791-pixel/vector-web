package com.vector.data;

import com.vector.assessment.Assessment;
import com.vector.assessment.CommitmentQuestion;
import com.vector.assessment.SkillCheckQuestion;
import com.vector.assessment.Question;
import com.vector.assessment.SubjectPreferenceQuestion;
import com.vector.model.Branch;
import com.vector.model.Domain;
import com.vector.model.Role;
import com.vector.model.SkillArea;
import com.vector.model.Student;
import com.vector.model.Subject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Read-only reference content: roles, subjects and assessment questions. */
public class Catalog {
    private static final int MAX_SUBJECT_OPTIONS = 6;

    private final Map<String, Role> roles = new LinkedHashMap<>();
    private final List<Subject> subjects;
    private final List<Question> interestQuestions;
    private final List<Question> scenarioQuestions;
    private final List<Question> workStyleQuestions;

    public Catalog(List<Role> roles, List<Subject> subjects, List<Question> interestQuestions,
                   List<Question> scenarioQuestions, List<Question> workStyleQuestions) {
        for (Role r : roles) {
            this.roles.put(r.getId(), r);
        }
        this.subjects = List.copyOf(subjects);
        this.interestQuestions = List.copyOf(interestQuestions);
        this.scenarioQuestions = List.copyOf(scenarioQuestions);
        this.workStyleQuestions = List.copyOf(workStyleQuestions);
        validateLinks();
    }

    private void validateLinks() {
        for (Subject s : subjects) {
            for (String roleId : s.getRoleUsage().keySet()) {
                if (!roles.containsKey(roleId)) {
                    throw new IllegalStateException("Subject " + s.getId() + " links to unknown role " + roleId);
                }
            }
        }
        for (Role r : roles.values()) {
            for (String rel : r.getRelated()) {
                if (!roles.containsKey(rel) || rel.equals(r.getId())) {
                    throw new IllegalStateException("Role " + r.getId() + " has invalid related role " + rel);
                }
            }
        }
    }

    public Collection<Role> getRoles() {
        return roles.values();
    }

    public Optional<Role> findRole(String id) {
        return Optional.ofNullable(roles.get(id));
    }

    public Role getRole(String id) {
        Role r = roles.get(id);
        if (r == null) {
            throw new IllegalArgumentException("Unknown role: " + id);
        }
        return r;
    }

    public List<Role> rolesIn(Domain domain) {
        return roles.values().stream().filter(r -> r.getDomain() == domain).toList();
    }

    public List<Subject> getSubjects() {
        return subjects;
    }

    public List<Subject> subjectsFor(Branch branch, int semester) {
        return subjects.stream().filter(s -> s.getSemester() == semester && s.offeredTo(branch)).toList();
    }

    public List<Subject> subjectsFeeding(String roleId) {
        return subjects.stream().filter(s -> s.feedsRole(roleId))
                .sorted(Comparator.comparingInt(Subject::getSemester)).toList();
    }

    /**
     * Builds the career assessment: technical interest, problem-solving scenarios,
     * work style, one question on subjects already studied, and the time the student
     * can give. The subject question lists subjects from earlier semesters of the
     * student's own branch, so it is left out in the first semester. Current skills
     * are asked separately in the skill check ({@link #buildSkillCheck()}).
     */
    public Assessment buildAssessment(Student student) {
        List<Question> list = new ArrayList<>(interestQuestions);
        list.addAll(scenarioQuestions);
        list.addAll(workStyleQuestions);
        List<Subject> studied = subjectsStudied(student);
        if (!studied.isEmpty()) {
            list.add(new SubjectPreferenceQuestion(studied));
        }
        list.add(new CommitmentQuestion());
        return new Assessment(list);
    }

    /** Subjects from earlier semesters of the student's branch, the ones feeding the most roles first. */
    public List<Subject> subjectsStudied(Student student) {
        return subjects.stream()
                .filter(s -> s.offeredTo(student.getBranch()) && s.getSemester() < student.getSemester())
                .sorted(Comparator.comparingInt((Subject s) -> s.getRoleUsage().size()).reversed()
                        .thenComparing(Subject::getSemester))
                .limit(MAX_SUBJECT_OPTIONS)
                .sorted(Comparator.comparingInt(Subject::getSemester))
                .toList();
    }

    /** Just the skill check and weekly time, for updating a roadmap without redoing everything. */
    public Assessment buildSkillCheck() {
        List<Question> list = new ArrayList<>();
        for (SkillArea a : SkillArea.assessed()) {
            list.add(new SkillCheckQuestion(a));
        }
        list.add(new CommitmentQuestion());
        return new Assessment(list);
    }

    public int questionCount(Student student) {
        return buildAssessment(student).size();
    }
}

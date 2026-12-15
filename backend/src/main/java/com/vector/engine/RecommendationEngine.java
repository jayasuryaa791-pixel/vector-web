package com.vector.engine;

import com.vector.data.Catalog;
import com.vector.model.Role;
import com.vector.model.SkillArea;
import com.vector.model.Student;
import com.vector.model.WorkTrait;
import com.vector.roadmap.RoadmapLibrary;
import com.vector.roadmap.RoadmapStage;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Combines independent {@link RoleMatcher}s into a ranked list of roles, then adds
 * the context a student needs to use the result well: confidence, skill gaps and
 * related alternatives. Current skill level is reported separately and never
 * lowers the fit, so beginners are not steered away from roles they would enjoy.
 */
public class RecommendationEngine {
    private static final double CLEAR_MARGIN = 0.04;
    private static final double THIN_MARGIN = 0.015;
    private static final double FLAT_PROFILE = 0.15;

    private final List<RoleMatcher> matchers;
    private final Catalog catalog;
    private final RoadmapLibrary library;

    public RecommendationEngine(List<RoleMatcher> matchers, Catalog catalog, RoadmapLibrary library) {
        if (matchers.isEmpty()) {
            throw new IllegalArgumentException("At least one matcher is required");
        }
        this.matchers = List.copyOf(matchers);
        this.catalog = catalog;
        this.library = library;
    }

    public List<RoleMatcher> getMatchers() {
        return matchers;
    }

    /** Scores one role without ranking context. Confidence is left LOW until {@link #recommend} compares roles. */
    public RoleMatch match(Student student, Role role) {
        double total = 0;
        double weights = 0;
        Map<String, Double> breakdown = new LinkedHashMap<>();
        List<double[]> contributions = new ArrayList<>();
        List<String> explanations = new ArrayList<>();
        for (RoleMatcher m : matchers) {
            double s = m.score(student, role);
            breakdown.put(m.getLabel(), s);
            total += s * m.getWeight();
            weights += m.getWeight();
            contributions.add(new double[]{s * m.getWeight(), explanations.size()});
            explanations.add(m.explain(student, role, s));
        }
        contributions.sort((a, b) -> Double.compare(b[0], a[0]));
        List<String> reasons = new ArrayList<>();
        for (double[] c : contributions) {
            String text = explanations.get((int) c[1]);
            if (!text.isEmpty() && reasons.size() < 3) {
                reasons.add(text);
            }
        }
        List<String> concerns = new ArrayList<>(WorkFitMatcher.concerns(student, role));
        if (!role.suits(student.getBranch())) {
            concerns.add("Less common from " + student.getBranch().getCode()
                    + ": expect more self-study, since your coursework covers less of it.");
        }
        List<SkillGap> gaps = gaps(student, role);
        return new RoleMatch(role, total / weights, breakdown, reasons, concerns, gaps, readiness(student, role),
                Confidence.LOW, "Not compared with other roles yet.", List.of());
    }

    public List<RoleMatch> recommend(Student student, Collection<Role> roles) {
        List<RoleMatch> raw = new ArrayList<>();
        for (Role r : roles) {
            raw.add(match(student, r));
        }
        raw.sort(Comparator.comparingDouble(RoleMatch::score).reversed());
        double flatness = traitSpread(student);
        List<RoleMatch> out = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            RoleMatch m = raw.get(i);
            double above = i == 0 ? Double.MAX_VALUE : raw.get(i - 1).score() - m.score();
            double below = i + 1 < raw.size() ? m.score() - raw.get(i + 1).score() : Double.MAX_VALUE;
            double margin = Math.min(above, below);
            double coverage = evidenceCoverage(student, m.role());
            Confidence c;
            String why;
            if (!student.hasAssessment()) {
                c = Confidence.LOW;
                why = "Based only on your branch and subjects. Take the assessment for a real signal.";
            } else if (flatness < FLAT_PROFILE) {
                c = Confidence.LOW;
                why = "Your answers were spread fairly evenly across very different kinds of work, so no role stands out clearly.";
            } else if (coverage < 0.6) {
                c = Confidence.LOW;
                why = "Few of your answers touched on what matters most in this role.";
            } else if (margin < THIN_MARGIN) {
                c = Confidence.LOW;
                why = "It scored almost the same as its neighbours in the list, so the order here is not meaningful.";
            } else if (margin >= CLEAR_MARGIN && coverage >= 0.99) {
                c = Confidence.HIGH;
                why = "Several different questions pointed the same way, and it stands clearly apart from nearby roles.";
            } else {
                c = Confidence.MEDIUM;
                why = "Your answers support it, but similar roles scored close by.";
            }
            out.add(m.with(c, why, alternatives(m.role(), raw, i)));
        }
        return out;
    }

    /** Related roles worth considering instead, best-scoring first, excluding roles ranked above this one. */
    private List<Role> alternatives(Role role, List<RoleMatch> ranked, int index) {
        List<Role> out = new ArrayList<>();
        for (RoleMatch other : ranked) {
            if (role.getRelated().contains(other.role().getId()) && out.size() < 3) {
                out.add(other.role());
            }
        }
        return out;
    }

    public List<SkillGap> gaps(Student student, Role role) {
        List<SkillGap> out = new ArrayList<>();
        for (Map.Entry<SkillArea, Integer> e : role.getSkillTargets().entrySet()) {
            int have = student.getSkill(e.getKey());
            if (have < e.getValue()) {
                String stage = library != null && library.hasPath(role.getId())
                        ? library.stageFor(role.getId(), e.getKey(), e.getValue()).map(RoadmapStage::getTitle).orElse("")
                        : "";
                out.add(new SkillGap(e.getKey(), have, e.getValue(), stage));
            }
        }
        out.sort(Comparator.comparingInt(SkillGap::size).reversed().thenComparing(g -> g.area().ordinal()));
        return out;
    }

    /** Share of the entry-level skill targets already met, from 0 to 1. */
    public double readiness(Student student, Role role) {
        double sum = 0;
        for (Map.Entry<SkillArea, Integer> e : role.getSkillTargets().entrySet()) {
            sum += Math.min(1.0, (double) student.getSkill(e.getKey()) / e.getValue());
        }
        return role.getSkillTargets().isEmpty() ? 0 : sum / role.getSkillTargets().size();
    }

    /** Fraction of the role's important traits that at least two answers gave evidence about. */
    private static double evidenceCoverage(Student student, Role role) {
        int important = 0;
        int covered = 0;
        for (WorkTrait t : WorkTrait.values()) {
            if (role.trait(t) >= 0.5) {
                important++;
                if (student.getTraitEvidence(t) >= 2) {
                    covered++;
                }
            }
        }
        return important == 0 ? 0 : (double) covered / important;
    }

    /** Standard deviation of the student's trait scores: low means no clear preference. */
    private static double traitSpread(Student student) {
        var values = student.getTraits().values();
        if (values.size() < 2) {
            return 0;
        }
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double var = values.stream().mapToDouble(v -> (v - mean) * (v - mean)).average().orElse(0);
        return Math.sqrt(var);
    }

    public Catalog getCatalog() {
        return catalog;
    }
}

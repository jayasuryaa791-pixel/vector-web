package com.vector.assessment;

import com.vector.model.SkillArea;

import java.util.ArrayList;
import java.util.List;

/**
 * Asks what a student can already do in one skill area. Each option is a
 * concrete, checkable description, which is far more reliable than asking
 * people to rate themselves out of ten.
 */
public class SkillCheckQuestion extends Question {
    private static final String LEVEL = "level";
    private final SkillArea area;

    public SkillCheckQuestion(SkillArea area) {
        super("skill-" + area.name().toLowerCase(), "Which is closest to where you are in " + area.getLabel().toLowerCase() + "?",
                options(area));
        if (!area.isAssessed()) {
            throw new IllegalArgumentException("Area is not part of the skill check: " + area);
        }
        this.area = area;
    }

    private static List<Option> options(SkillArea area) {
        List<Option> list = new ArrayList<>();
        for (int level = 0; level <= SkillArea.MAX_LEVEL; level++) {
            list.add(Option.of(area.anchor(level), LEVEL, level));
        }
        return list;
    }

    public SkillArea getArea() {
        return area;
    }

    @Override
    public String getCategory() {
        return "What you can already do";
    }

    @Override
    public String getHint() {
        return "Pick the highest statement that is fully true today. This only shapes your roadmap; it does not lower any match.";
    }

    @Override
    public void apply(Option chosen, ScoreSheet sheet) {
        sheet.setSkill(area, chosen.weights().get(LEVEL).intValue());
    }
}

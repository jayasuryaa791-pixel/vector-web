package com.vector.engine;

import com.vector.model.SkillArea;

/** A skill area where the student is below the entry-level target for a role, and where the roadmap covers it. */
public record SkillGap(SkillArea area, int have, int need, String stageTitle) {

    public int size() {
        return need - have;
    }
}

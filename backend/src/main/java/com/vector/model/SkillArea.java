package com.vector.model;

import java.util.List;

/**
 * Broad skill areas the skill check asks about. Each level has a concrete,
 * observable description so students rate what they can do, not how confident
 * they feel. {@link #SPECIALIST} marks role-specific material that the short
 * skill check does not measure, so it is never assumed to be known.
 */
public enum SkillArea {
    PROGRAMMING("Programming",
            "I haven't written programs on my own yet",
            "I can write small programs with loops, functions and arrays, looking things up as I go",
            "I've built a multi-file program with classes and can debug it myself",
            "I've built a project other people used, and I'm comfortable reading unfamiliar code"),
    DSA("Data structures & algorithms",
            "Nothing beyond what was covered in class",
            "I can use arrays, strings, stacks, queues and hash maps to solve easy problems",
            "I can solve most medium problems on trees, recursion and BFS/DFS",
            "I regularly solve medium and hard problems, including dynamic programming, within time limits"),
    WEB("Web development",
            "I haven't built anything for the web",
            "I've made static pages with HTML and CSS",
            "I've built a site with JavaScript that calls an API, or written a basic backend endpoint",
            "I've built and deployed a full web app with both a frontend and a backend"),
    DATABASES("Databases & SQL",
            "I haven't written SQL",
            "I can write simple SELECT queries with WHERE",
            "I can design tables and write JOINs and GROUP BY confidently",
            "I understand indexes and transactions, and I've sped up a slow query"),
    MATH_STATS("Maths & statistics",
            "Maths feels like a hurdle right now",
            "Comfortable with school-level maths and basic probability",
            "Comfortable with mean and variance, distributions and matrices, and can apply them",
            "Comfortable with linear algebra, calculus and statistical reasoning, including derivations"),
    SYSTEMS("Linux, tools & networks",
            "I mostly use a graphical OS and rarely open a terminal",
            "I can move around a terminal and use Git to commit and push",
            "I use Linux regularly: permissions, processes, shell scripts, SSH",
            "I've set up a server or deployed a service and can debug DNS, ports and firewalls"),
    ELECTRONICS("Electronics & hardware",
            "Nothing beyond school physics",
            "I understand basic circuits and logic gates from coursework",
            "I've built microcontroller projects (Arduino, ESP32) with sensors",
            "I've used protocols like I2C or SPI, read datasheets, or written HDL"),
    SPECIALIST("Role-specific skills", "", "", "", "");

    public static final int MAX_LEVEL = 3;

    private final String label;
    private final List<String> anchors;

    SkillArea(String label, String... anchors) {
        this.label = label;
        this.anchors = List.of(anchors);
    }

    public String getLabel() {
        return label;
    }

    /** The concrete description for a level from 0 to 3. */
    public String anchor(int level) {
        return anchors.get(Math.max(0, Math.min(MAX_LEVEL, level)));
    }

    public boolean isAssessed() {
        return this != SPECIALIST;
    }

    public static List<SkillArea> assessed() {
        return List.of(PROGRAMMING, DSA, WEB, DATABASES, MATH_STATS, SYSTEMS, ELECTRONICS);
    }

    @Override
    public String toString() {
        return label;
    }
}

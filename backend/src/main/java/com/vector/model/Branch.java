package com.vector.model;

import java.util.EnumSet;
import java.util.Set;

/** Engineering branches offered at VTU-affiliated colleges that the app supports. */
public enum Branch {
    CSE("CSE", "Computer Science & Engineering", true),
    ISE("ISE", "Information Science & Engineering", true),
    AIML("AIML", "Artificial Intelligence & Machine Learning", true),
    DS("CSE-DS", "Computer Science & Engineering (Data Science)", true),
    ECE("ECE", "Electronics & Communication Engineering", false),
    EEE("EEE", "Electrical & Electronics Engineering", false);

    private final String code;
    private final String fullName;
    private final boolean computing;

    Branch(String code, String fullName, boolean computing) {
        this.code = code;
        this.fullName = fullName;
        this.computing = computing;
    }

    public String getCode() {
        return code;
    }

    public String getFullName() {
        return fullName;
    }

    public boolean isComputing() {
        return computing;
    }

    public static Set<Branch> computing() {
        return EnumSet.of(CSE, ISE, AIML, DS);
    }

    public static Set<Branch> electronics() {
        return EnumSet.of(ECE, EEE);
    }

    public static Set<Branch> all() {
        return EnumSet.allOf(Branch.class);
    }

    @Override
    public String toString() {
        return code + "  ·  " + fullName;
    }
}

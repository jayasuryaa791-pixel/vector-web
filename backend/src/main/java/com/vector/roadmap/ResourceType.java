package com.vector.roadmap;

/** The kind of learning resource, shown so students can mix reading, watching and practice. */
public enum ResourceType {
    DOCS("Official docs"), COURSE("Course"), BOOK("Book"), VIDEO("Video"),
    PRACTICE("Practice"), GUIDE("Guide"), TOOL("Tool"), CERT("Certification");

    private final String label;

    ResourceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

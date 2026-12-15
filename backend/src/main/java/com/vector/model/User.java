package com.vector.model;

/**
 * Base type for anyone using the application. Subclasses decide what the user
 * is called in the interface and what they are allowed to do.
 */
public abstract class User {
    private String name;

    protected User(String name) {
        rename(name);
    }

    public final String getName() {
        return name;
    }

    public final void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        this.name = newName.strip();
    }

    public String getInitials() {
        String[] parts = name.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty() && sb.length() < 2) {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        return sb.toString();
    }

    /** How this kind of user is labelled in the interface. */
    public abstract String getRoleLabel();

    /** Whether this user may import or replace the opportunity dataset. */
    public abstract boolean canManageData();
}

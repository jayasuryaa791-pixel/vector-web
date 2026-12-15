package com.vector.model;

/** A user who maintains the opportunity dataset (for example a placement-cell volunteer). */
public class Curator extends User {

    public Curator(String name) {
        super(name);
    }

    @Override
    public String getRoleLabel() {
        return "Data curator";
    }

    @Override
    public boolean canManageData() {
        return true;
    }
}

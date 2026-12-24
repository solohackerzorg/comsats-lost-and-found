package com.comsats.lostandfound.ui;

/**
 * Who is using the program.
 *
 * <p>Students can report items, search and file claims. Administrators
 * (the lost and found desk) can also approve claims, mark items returned
 * and delete records.</p>
 */
public enum Role {
    STUDENT("Student"),
    ADMIN("Administrator");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }
}

package com.comsats.lostandfound.model;

/** Decision state of an ownership claim. */
public enum ClaimStatus {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    private final String label;

    ClaimStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static ClaimStatus fromLabel(String text) {
        for (ClaimStatus status : values()) {
            if (status.label.equalsIgnoreCase(text.trim()) || status.name().equalsIgnoreCase(text.trim())) {
                return status;
            }
        }
        // Unknown text must not silently reopen a decided claim as pending.
        throw new IllegalArgumentException("Unknown claim status: " + text);
    }
}

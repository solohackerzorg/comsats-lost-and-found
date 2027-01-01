package com.comsats.lostandfound.model;

/** Life cycle of a reported item. */
public enum ItemStatus {
    OPEN("Open"),
    CLAIM_PENDING("Claim Pending"),
    RETURNED("Returned"),
    CLOSED("Closed");

    private final String label;

    ItemStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static ItemStatus fromLabel(String text) {
        for (ItemStatus status : values()) {
            if (status.label.equalsIgnoreCase(text.trim()) || status.name().equalsIgnoreCase(text.trim())) {
                return status;
            }
        }
        // Unknown text must not silently resurrect a returned item as open:
        // the storage layer skips the damaged line instead.
        throw new IllegalArgumentException("Unknown item status: " + text);
    }
}

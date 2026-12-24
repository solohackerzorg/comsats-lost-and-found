package com.comsats.lostandfound.model;

/** Whether a report describes something a student lost or something somebody found. */
public enum ItemType {
    LOST("Lost"),
    FOUND("Found");

    private final String label;

    ItemType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static ItemType fromLabel(String text) {
        for (ItemType type : values()) {
            if (type.label.equalsIgnoreCase(text.trim()) || type.name().equalsIgnoreCase(text.trim())) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown item type: " + text);
    }
}

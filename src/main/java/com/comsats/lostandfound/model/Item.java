package com.comsats.lostandfound.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * One lost or found report.
 *
 * <p>The class is a plain data holder with getters and setters so the rest of
 * the program never touches fields directly (encapsulation).</p>
 */
public class Item {

    private String id;
    private ItemType type;
    private String title;
    private String category;
    private String colour;
    private String brand;
    private String description;
    private String location;
    private String campus;
    private LocalDate date;
    private String reporterName;
    private String registrationNo;
    private String phone;
    private String email;
    private ItemStatus status;

    public Item(String id, ItemType type, String title, String category, String colour,
                String brand, String description, String location, String campus,
                LocalDate date, String reporterName, String registrationNo,
                String phone, String email, ItemStatus status) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.category = category;
        this.colour = colour;
        this.brand = brand;
        this.description = description;
        this.location = location;
        this.campus = campus;
        this.date = date;
        this.reporterName = reporterName;
        this.registrationNo = registrationNo;
        this.phone = phone;
        this.email = email;
        this.status = status;
    }

    /**
     * Everything a keyword search should look through, in lower case.
     * Reporter name and registration number are administrator-only, so they
     * are indexed only when {@code includePrivate} is true; otherwise a
     * student could probe hidden contact details one search at a time.
     */
    public String searchableText(boolean includePrivate) {
        String text = String.join(" ", id, type.label(), title, category, colour, brand,
                description, location, campus, status.label());
        if (includePrivate) {
            text += " " + reporterName + " " + registrationNo;
        }
        return text.toLowerCase();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public ItemType getType() { return type; }
    public void setType(ItemType type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getColour() { return colour; }
    public void setColour(String colour) { this.colour = colour; }

    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getCampus() { return campus; }
    public void setCampus(String campus) { this.campus = campus; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public String getReporterName() { return reporterName; }
    public void setReporterName(String reporterName) { this.reporterName = reporterName; }

    public String getRegistrationNo() { return registrationNo; }
    public void setRegistrationNo(String registrationNo) { this.registrationNo = registrationNo; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public ItemStatus getStatus() { return status; }
    public void setStatus(ItemStatus status) { this.status = status; }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Item item)) {
            return false;
        }
        return Objects.equals(id, item.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return id + " - " + title + " (" + type.label() + ", " + status.label() + ")";
    }
}

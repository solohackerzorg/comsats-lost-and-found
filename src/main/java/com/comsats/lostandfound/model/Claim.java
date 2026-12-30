package com.comsats.lostandfound.model;

import java.time.LocalDate;

/**
 * A student's claim that a found item belongs to them.
 *
 * <p>The claimant must describe a private identifying detail (for example the
 * wallpaper on a phone or a mark inside a bag). An administrator compares that
 * proof with the real item before approving the claim, so items are not handed
 * to the wrong person.</p>
 */
public class Claim {

    private String id;
    private String itemId;
    private String claimantName;
    private String registrationNo;
    private String phone;
    private String email;
    private String proof;
    private LocalDate date;
    private ClaimStatus status;

    public Claim(String id, String itemId, String claimantName, String registrationNo,
                 String phone, String email, String proof, LocalDate date, ClaimStatus status) {
        this.id = id;
        this.itemId = itemId;
        this.claimantName = claimantName;
        this.registrationNo = registrationNo;
        this.phone = phone;
        this.email = email;
        this.proof = proof;
        this.date = date;
        this.status = status;
    }

    /**
     * Keyword search text, in lower case. Registration number, phone and
     * email are administrator-only and are indexed only when
     * {@code includePrivate} is true. Proof is never searchable.
     */
    public String searchableText(boolean includePrivate) {
        String text = String.join(" ", id, itemId, claimantName, status.label());
        if (includePrivate) {
            text += " " + registrationNo + " " + phone + " " + email;
        }
        return text.toLowerCase();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getItemId() { return itemId; }
    public void setItemId(String itemId) { this.itemId = itemId; }

    public String getClaimantName() { return claimantName; }
    public void setClaimantName(String claimantName) { this.claimantName = claimantName; }

    public String getRegistrationNo() { return registrationNo; }
    public void setRegistrationNo(String registrationNo) { this.registrationNo = registrationNo; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getProof() { return proof; }
    public void setProof(String proof) { this.proof = proof; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public ClaimStatus getStatus() { return status; }
    public void setStatus(ClaimStatus status) { this.status = status; }

    @Override
    public String toString() {
        return id + " - claim on " + itemId + " by " + claimantName + " (" + status.label() + ")";
    }
}

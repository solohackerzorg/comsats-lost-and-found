package com.comsats.lostandfound.service;

import com.comsats.lostandfound.model.Claim;
import com.comsats.lostandfound.model.ClaimStatus;
import com.comsats.lostandfound.model.Item;
import com.comsats.lostandfound.model.ItemStatus;
import com.comsats.lostandfound.model.ItemType;
import com.comsats.lostandfound.storage.CsvStorage;
import com.comsats.lostandfound.util.CsvUtil;
import com.comsats.lostandfound.util.Validators;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Business logic of the system.
 *
 * <p>Records are kept in {@link ArrayList}s while the program runs and are
 * written back to CSV files after every change. Searching, filtering and the
 * smart matching score are plain loops and conditionals, which keeps the code
 * easy to explain in a viva.</p>
 */
public class LostAndFoundService {

    /** Fixed choices shown in the drop-down lists (arrays). */
    public static final String[] CATEGORIES = {
            "Mobile Phone", "Laptop / Tablet", "Wallet / Purse", "Student Card / Documents",
            "Keys", "Bag / Backpack", "Books / Notes", "Headphones / Earbuds",
            "Watch / Jewellery", "Clothing", "Umbrella", "Water Bottle", "Other"
    };

    public static final String[] CAMPUSES = {
            "Islamabad", "Lahore", "Abbottabad", "Wah", "Attock", "Sahiwal", "Vehari", "Virtual Campus"
    };

    public static final String[] LOCATIONS = {
            "Main Library", "Computer Science Block", "Engineering Block", "Management Sciences Block",
            "Cafeteria", "Auditorium", "Main Gate", "Parking Area", "Mosque", "Sports Ground",
            "Computer Lab", "Lecture Hall", "Hostel", "Bus Stop", "Other"
    };

    private final CsvStorage storage;
    private final List<Item> items = new ArrayList<>();
    private final List<Claim> claims = new ArrayList<>();

    public LostAndFoundService(CsvStorage storage) {
        this.storage = storage;
        items.addAll(storage.loadItems());
        claims.addAll(storage.loadClaims());
        if (items.isEmpty() && claims.isEmpty() && !storage.hasSavedData()) {
            seedSampleData();
            saveQuietly();
            storage.log("Sample data created on first run");
        }
    }

    // --------------------------------------------------------------- accessors

    public List<Item> getItems() {
        return items;
    }

    public List<Claim> getClaims() {
        return claims;
    }

    public Item findItem(String id) {
        for (Item item : items) {
            if (item.getId().equalsIgnoreCase(id)) {
                return item;
            }
        }
        return null;
    }

    public Claim findClaim(String id) {
        for (Claim claim : claims) {
            if (claim.getId().equalsIgnoreCase(id)) {
                return claim;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------- items

    public Item addItem(ItemType type, String title, String category, String colour, String brand,
                        String description, String location, String campus, LocalDate date,
                        String reporterName, String registrationNo, String phone, String email) {
        Item item = new Item(nextItemId(type), type, Validators.clean(title), category,
                Validators.clean(colour), Validators.clean(brand), Validators.clean(description),
                location, campus, date, Validators.clean(reporterName),
                Validators.clean(registrationNo).toUpperCase(), Validators.clean(phone),
                Validators.clean(email).toLowerCase(), ItemStatus.OPEN);
        items.add(0, item);
        saveQuietly();
        storage.log(type.label() + " item reported: " + item.getId() + " " + item.getTitle());
        return item;
    }

    public void updateItem(Item item) {
        saveQuietly();
        storage.log("Item updated: " + item.getId() + " " + item.getTitle());
    }

    public boolean deleteItem(String id) {
        Item item = findItem(id);
        if (item == null) {
            return false;
        }
        items.remove(item);
        claims.removeIf(claim -> claim.getItemId().equalsIgnoreCase(id));
        saveQuietly();
        storage.log("Item deleted: " + id + " " + item.getTitle());
        return true;
    }

    public void changeStatus(Item item, ItemStatus status) {
        item.setStatus(status);
        if (status == ItemStatus.RETURNED || status == ItemStatus.CLOSED) {
            // The item can no longer be handed over, so settle its pending
            // claims instead of leaving them pending forever.
            for (Claim claim : claims) {
                if (claim.getItemId().equalsIgnoreCase(item.getId())
                        && claim.getStatus() == ClaimStatus.PENDING) {
                    claim.setStatus(ClaimStatus.REJECTED);
                }
            }
        }
        saveQuietly();
        storage.log("Item " + item.getId() + " marked " + status.label());
    }

    /**
     * Keyword search plus drop-down filters. Any filter left on "All" is
     * ignored, so the same method powers every combination on screen.
     */
    /** Public-safe search: private contact fields are not indexed. */
    public List<Item> searchItems(String keyword, String type, String status,
                                  String category, String campus) {
        return searchItems(keyword, type, status, category, campus, false);
    }

    public List<Item> searchItems(String keyword, String type, String status,
                                  String category, String campus, boolean includePrivate) {
        List<Item> result = new ArrayList<>();
        String needle = keyword == null ? "" : keyword.trim().toLowerCase();

        for (Item item : items) {
            if (!matchesKeyword(item.searchableText(includePrivate), needle)) {
                continue;
            }
            if (!isAll(type) && !item.getType().label().equalsIgnoreCase(type)) {
                continue;
            }
            if (!isAll(status) && !item.getStatus().label().equalsIgnoreCase(status)) {
                continue;
            }
            if (!isAll(category) && !item.getCategory().equalsIgnoreCase(category)) {
                continue;
            }
            if (!isAll(campus) && !item.getCampus().equalsIgnoreCase(campus)) {
                continue;
            }
            result.add(item);
        }
        result.sort(Comparator.comparing(Item::getDate).reversed());
        return result;
    }

    // ------------------------------------------------------------------ claims

    /**
     * Files a claim, or returns null when the claim cannot be accepted:
     * the item does not exist, is not a found item, is already returned or
     * closed, or the same registration number already has a pending claim
     * on it (one person, one pending claim per item).
     */
    public Claim addClaim(String itemId, String claimantName, String registrationNo,
                          String phone, String email, String proof) {
        Item target = findItem(itemId);
        String regNo = Validators.clean(registrationNo).toUpperCase();
        if (target == null || target.getType() != ItemType.FOUND
                || target.getStatus() == ItemStatus.RETURNED
                || target.getStatus() == ItemStatus.CLOSED) {
            return null;
        }
        for (Claim existing : claims) {
            if (existing.getItemId().equalsIgnoreCase(itemId)
                    && existing.getStatus() == ClaimStatus.PENDING
                    && existing.getRegistrationNo().equalsIgnoreCase(regNo)) {
                return null;
            }
        }
        Claim claim = new Claim(nextClaimId(), itemId, Validators.clean(claimantName),
                Validators.clean(registrationNo).toUpperCase(), Validators.clean(phone),
                Validators.clean(email).toLowerCase(), Validators.clean(proof),
                LocalDate.now(), ClaimStatus.PENDING);
        claims.add(0, claim);

        if (target.getStatus() == ItemStatus.OPEN) {
            target.setStatus(ItemStatus.CLAIM_PENDING);
        }
        saveQuietly();
        storage.log("Claim filed: " + claim.getId() + " on item " + itemId
                + " by " + claim.getClaimantName());
        return claim;
    }

    /**
     * Approving a claim returns the item to its owner and rejects every other
     * pending claim on the same item, so one item can never be given twice.
     */
    public void decideClaim(Claim claim, boolean approved) {
        if (claim.getStatus() != ClaimStatus.PENDING) {
            return; // already decided: a claim is decided exactly once
        }
        Item decidedItem = findItem(claim.getItemId());
        if (approved && (decidedItem == null
                || decidedItem.getStatus() == ItemStatus.RETURNED
                || decidedItem.getStatus() == ItemStatus.CLOSED)) {
            // Approving hands the item over: it must still exist and must
            // not already be gone, so one item is never given twice.
            return;
        }
        claim.setStatus(approved ? ClaimStatus.APPROVED : ClaimStatus.REJECTED);
        Item item = findItem(claim.getItemId());
        if (item != null) {
            if (approved) {
                item.setStatus(ItemStatus.RETURNED);
                for (Claim other : claims) {
                    if (!other.getId().equals(claim.getId())
                            && other.getItemId().equalsIgnoreCase(item.getId())
                            && other.getStatus() == ClaimStatus.PENDING) {
                        other.setStatus(ClaimStatus.REJECTED);
                    }
                }
            } else if (!hasPendingClaim(item.getId())
                    && item.getStatus() == ItemStatus.CLAIM_PENDING) {
                item.setStatus(ItemStatus.OPEN);
            }
        }
        saveQuietly();
        storage.log("Claim " + claim.getId() + " " + claim.getStatus().label().toLowerCase());
    }

    public boolean hasPendingClaim(String itemId) {
        for (Claim claim : claims) {
            if (claim.getItemId().equalsIgnoreCase(itemId)
                    && claim.getStatus() == ClaimStatus.PENDING) {
                return true;
            }
        }
        return false;
    }

    /** Public-safe search: private contact fields are not indexed. */
    public List<Claim> searchClaims(String keyword, String status) {
        return searchClaims(keyword, status, false);
    }

    public List<Claim> searchClaims(String keyword, String status, boolean includePrivate) {
        List<Claim> result = new ArrayList<>();
        String needle = keyword == null ? "" : keyword.trim().toLowerCase();
        for (Claim claim : claims) {
            if (!matchesKeyword(claim.searchableText(includePrivate), needle)) {
                continue;
            }
            if (!isAll(status) && !claim.getStatus().label().equalsIgnoreCase(status)) {
                continue;
            }
            result.add(claim);
        }
        result.sort(Comparator.comparing(Claim::getDate).reversed());
        return result;
    }

    // ------------------------------------------------------------ smart matching

    /**
     * Scores every opposite-type report against the selected item.
     *
     * <p>Points: same category 30, shared title/description words up to 30,
     * same colour 15, same location 15, same campus 5, dates within a week 5.
     * Only scores of 35 or more are shown, best first.</p>
     */
    public List<MatchResult> findMatches(Item source) {
        List<MatchResult> matches = new ArrayList<>();
        if (source.getStatus() == ItemStatus.RETURNED
                || source.getStatus() == ItemStatus.CLOSED) {
            return matches; // a settled report needs no matches
        }
        Set<String> sourceWords = meaningfulWords(source.getTitle() + " " + source.getDescription()
                + " " + source.getBrand());

        for (Item candidate : items) {
            if (candidate.getId().equals(source.getId())
                    || candidate.getType() == source.getType()
                    || candidate.getStatus() == ItemStatus.RETURNED
                    || candidate.getStatus() == ItemStatus.CLOSED) {
                continue;
            }
            LocalDate lostDate = source.getType() == ItemType.LOST
                    ? source.getDate() : candidate.getDate();
            LocalDate foundDate = source.getType() == ItemType.FOUND
                    ? source.getDate() : candidate.getDate();
            if (foundDate.isBefore(lostDate)) {
                continue; // an item cannot be found before it was lost
            }

            int score = 0;
            List<String> reasons = new ArrayList<>();

            if (candidate.getCategory().equalsIgnoreCase(source.getCategory())) {
                score += 30;
                reasons.add("same category");
            }

            Set<String> candidateWords = meaningfulWords(
                    candidate.getTitle() + " " + candidate.getDescription() + " " + candidate.getBrand());
            int shared = 0;
            for (String word : sourceWords) {
                if (candidateWords.contains(word)) {
                    shared++;
                }
            }
            if (shared > 0) {
                score += Math.min(30, shared * 10);
                reasons.add(shared + " matching word" + (shared == 1 ? "" : "s"));
            }

            boolean sameColour = !source.getColour().isBlank()
                    && candidate.getColour().trim()
                            .equalsIgnoreCase(source.getColour().trim());
            if (sameColour) {
                score += 15;
                reasons.add("same colour");
            }
            boolean sameLocation = candidate.getLocation()
                    .equalsIgnoreCase(source.getLocation());
            if (sameLocation) {
                score += 15;
                reasons.add("same location");
            }
            if (candidate.getCampus().equalsIgnoreCase(source.getCampus())) {
                score += 5;
                reasons.add("same campus");
            }
            long daysApart = Math.abs(ChronoUnit.DAYS.between(source.getDate(), candidate.getDate()));
            if (daysApart <= 7) {
                score += 5;
                reasons.add("dates are close");
            }

            // Category + campus alone reaches 35 with nothing actually in
            // common, so a suggestion needs a substantive signal: shared
            // words, the same colour, or the same location.
            if (score >= 35 && (shared > 0 || sameColour || sameLocation)) {
                matches.add(new MatchResult(candidate, Math.min(score, 100), reasons));
            }
        }
        matches.sort(Comparator.comparingInt(MatchResult::score).reversed());
        return matches;
    }

    /** Lower-cases text, removes punctuation and drops tiny filler words. */
    private Set<String> meaningfulWords(String text) {
        Set<String> stopWords = Set.of("the", "and", "with", "near", "from", "this",
                "that", "have", "has", "was", "for", "item", "lost", "found");
        Set<String> words = new HashSet<>();
        String[] parts = text.toLowerCase().replaceAll("[^a-z0-9 ]", " ").split("\\s+");
        for (String part : parts) {
            if (part.length() >= 3 && !stopWords.contains(part)) {
                words.add(part);
            }
        }
        return words;
    }

    // ---------------------------------------------------------------- statistics

    public int countItems(ItemType type, ItemStatus status) {
        int count = 0;
        for (Item item : items) {
            if ((type == null || item.getType() == type)
                    && (status == null || item.getStatus() == status)) {
                count++;
            }
        }
        return count;
    }

    public int countClaims(ClaimStatus status) {
        int count = 0;
        for (Claim claim : claims) {
            if (status == null || claim.getStatus() == status) {
                count++;
            }
        }
        return count;
    }

    /** Percentage of found items that made it back to their owners. */
    public int recoveryRatePercent() {
        int found = countItems(ItemType.FOUND, null);
        if (found == 0) {
            return 0;
        }
        return (int) Math.round(countItems(ItemType.FOUND, ItemStatus.RETURNED) * 100.0 / found);
    }

    public Map<String, Integer> countByCategory() {
        Map<String, Integer> counts = new HashMap<>();
        for (String category : CATEGORIES) {
            counts.put(category, 0);
        }
        for (Item item : items) {
            counts.merge(item.getCategory(), 1, Integer::sum);
        }
        return counts;
    }

    // ------------------------------------------------------------------- reports

    /** Writes the currently filtered items to a CSV file the user chooses. */
    public void exportItemsCsv(List<Item> rows, Path target) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            writer.write(CsvStorage.ITEMS_HEADER);
            writer.newLine();
            for (Item item : rows) {
                writer.write(CsvUtil.toExportLine(item.getId(), item.getType().label(), item.getTitle(),
                        item.getCategory(), item.getColour(), item.getBrand(), item.getDescription(),
                        item.getLocation(), item.getCampus(),
                        item.getDate().format(Validators.DATE_FORMAT), item.getReporterName(),
                        item.getRegistrationNo(), item.getPhone(), item.getEmail(),
                        item.getStatus().label()));
                writer.newLine();
            }
        }
        storage.log("Exported " + rows.size() + " items to " + target.getFileName());
    }

    /**
     * Writes the currently filtered claims to a CSV register for the desk.
     * Claimant contact details and proof are administrator-only, so the
     * caller must gate this behind the administrator role, exactly like
     * the items export. Formula-shaped fields are neutralised by
     * {@link CsvUtil#toExportLine}.
     */
    public void exportClaimsCsv(List<Claim> rows, Path target) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            writer.write("ClaimID,ItemID,ItemTitle,Claimant,RegistrationNo,Phone,Email,Proof,Date,Status");
            writer.newLine();
            for (Claim claim : rows) {
                Item item = findItem(claim.getItemId());
                writer.write(CsvUtil.toExportLine(claim.getId(), claim.getItemId(),
                        item == null ? "(deleted item)" : item.getTitle(),
                        claim.getClaimantName(), claim.getRegistrationNo(), claim.getPhone(),
                        claim.getEmail(), claim.getProof(),
                        claim.getDate().format(Validators.DATE_FORMAT),
                        claim.getStatus().label()));
                writer.newLine();
            }
        }
        storage.log("Exported " + rows.size() + " claims to " + target.getFileName());
    }

    /** Plain-text summary report for the administration office. */
    public String buildSummaryReport() {
        StringBuilder report = new StringBuilder();
        report.append("COMSATS University Islamabad\n");
        report.append("Lost and Found Management System - Summary Report\n");
        report.append("Generated: ").append(LocalDate.now()).append("\n\n");
        report.append("Total reports        : ").append(items.size()).append('\n');
        report.append("Lost reports         : ").append(countItems(ItemType.LOST, null)).append('\n');
        report.append("Found reports        : ").append(countItems(ItemType.FOUND, null)).append('\n');
        report.append("Still open           : ").append(countItems(null, ItemStatus.OPEN)).append('\n');
        report.append("Claim pending        : ").append(countItems(null, ItemStatus.CLAIM_PENDING)).append('\n');
        report.append("Returned to owners   : ").append(countItems(null, ItemStatus.RETURNED)).append('\n');
        report.append("Recovery rate        : ").append(recoveryRatePercent()).append("% of found items\n");
        report.append("Claims filed         : ").append(claims.size()).append('\n');
        report.append("Claims pending       : ").append(countClaims(ClaimStatus.PENDING)).append('\n');
        report.append("Claims approved      : ").append(countClaims(ClaimStatus.APPROVED)).append("\n\n");

        report.append("Reports by category\n-------------------\n");
        Map<String, Integer> byCategory = countByCategory();
        for (String category : CATEGORIES) {
            int count = byCategory.getOrDefault(category, 0);
            if (count > 0) {
                report.append(String.format("%-28s %d%n", category, count));
            }
        }
        return report.toString();
    }

    // --------------------------------------------------------------------- ids

    private String nextItemId(ItemType type) {
        String prefix = type == ItemType.LOST ? "LF-L-" : "LF-F-";
        int highest = 1000;
        for (Item item : items) {
            if (item.getId().startsWith(prefix)) {
                try {
                    highest = Math.max(highest,
                            Integer.parseInt(item.getId().substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                    // Hand-edited ID in the CSV: ignore it and keep counting.
                }
            }
        }
        return prefix + (highest + 1);
    }

    private String nextClaimId() {
        int highest = 5000;
        for (Claim claim : claims) {
            if (claim.getId().startsWith("CLM-")) {
                try {
                    highest = Math.max(highest, Integer.parseInt(claim.getId().substring(4)));
                } catch (NumberFormatException ignored) {
                    // ignore hand-edited IDs
                }
            }
        }
        return "CLM-" + (highest + 1);
    }

    /**
     * Multi-word search: every word must appear somewhere in the record, in
     * any order ("wallet library" finds the wallet handed in at the
     * library). The text searched is role-aware, so private fields stay
     * unfindable for students even word by word.
     */
    private boolean matchesKeyword(String searchableText, String needle) {
        if (needle.isEmpty()) {
            return true;
        }
        for (String word : needle.split("\\s+")) {
            if (!searchableText.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private boolean isAll(String filter) {
        return filter == null || filter.isBlank() || filter.equalsIgnoreCase("All");
    }

    private void saveQuietly() {
        try {
            storage.saveItems(items);
            storage.saveClaims(claims);
        } catch (IOException ex) {
            System.err.println("Could not save data: " + ex.getMessage());
        }
    }

    // --------------------------------------------------------------- sample data

    /**
     * Starter records so the dashboard is alive on the first run. Dates are
     * relative to today, and the records are written to the CSV files like
     * real reports, so they can be edited or deleted from inside the app.
     */
    private void seedSampleData() {
        LocalDate today = LocalDate.now();
        items.add(new Item("LF-F-1001", ItemType.FOUND, "Black leather wallet", "Wallet / Purse",
                "Black", "", "Wallet with student card and some cash, handed in at the library desk.",
                "Main Library", "Islamabad", today.minusDays(1), "Ayesha Khan", "SP22-BCS-014",
                "0300-1234567", "ayesha.khan@example.com", ItemStatus.OPEN));
        items.add(new Item("LF-L-1002", ItemType.LOST, "Black wallet lost near library", "Wallet / Purse",
                "Black", "", "Lost my black leather wallet near the main library reading hall.",
                "Main Library", "Islamabad", today.minusDays(2), "Ali Raza", "SP22-BCS-041",
                "0321-7654321", "ali.raza@example.com", ItemStatus.OPEN));
        items.add(new Item("LF-F-1003", ItemType.FOUND, "Samsung Galaxy phone", "Mobile Phone",
                "Blue", "Samsung", "Blue Samsung phone with a cracked corner, found on a cafeteria table.",
                "Cafeteria", "Islamabad", today.minusDays(1), "Security Desk", "STAFF-009",
                "0333-5550142", "security@example.com", ItemStatus.CLAIM_PENDING));
        items.add(new Item("LF-L-1004", ItemType.LOST, "University student card", "Student Card / Documents",
                "White", "COMSATS", "Student card in a transparent holder, last seen in CS block corridor.",
                "Computer Science Block", "Islamabad", today.minusDays(3), "Fatima Noor", "FA23-BSE-027",
                "0345-9988776", "fatima.noor@example.com", ItemStatus.OPEN));
        items.add(new Item("LF-F-1005", ItemType.FOUND, "Set of three keys", "Keys",
                "Silver", "", "Three keys on a red keychain, found near the main gate parking.",
                "Parking Area", "Islamabad", today.minusDays(4), "Bilal Ahmed", "SP21-BEE-063",
                "0301-2233445", "bilal.ahmed@example.com", ItemStatus.OPEN));
        items.add(new Item("LF-L-1006", ItemType.LOST, "Grey HP laptop bag", "Bag / Backpack",
                "Grey", "HP", "Grey laptop bag with charger and notebook, left in Lecture Hall 4.",
                "Lecture Hall", "Islamabad", today.minusDays(5), "Usman Tariq", "FA22-BCS-118",
                "0312-6677889", "usman.tariq@example.com", ItemStatus.OPEN));
        items.add(new Item("LF-F-1007", ItemType.FOUND, "White wireless earbuds case", "Headphones / Earbuds",
                "White", "", "Earbuds charging case found under a bench outside the auditorium.",
                "Auditorium", "Islamabad", today.minusDays(2), "Hira Shahid", "SP23-BBA-052",
                "0322-4455667", "hira.shahid@example.com", ItemStatus.OPEN));
        items.add(new Item("LF-F-1008", ItemType.FOUND, "Blue water bottle", "Water Bottle",
                "Blue", "", "Steel water bottle left in Computer Lab 3 after the morning session.",
                "Computer Lab", "Islamabad", today.minusDays(6), "Lab Assistant", "STAFF-021",
                "0334-1122334", "lab3@example.com", ItemStatus.RETURNED));
        items.add(new Item("LF-L-1009", ItemType.LOST, "Data Structures notebook", "Books / Notes",
                "Green", "", "Spiral notebook with handwritten Data Structures notes and past papers.",
                "Main Library", "Islamabad", today.minusDays(7), "Mahnoor Aslam", "FA23-BCS-090",
                "0305-7788990", "mahnoor.aslam@example.com", ItemStatus.OPEN));
        items.add(new Item("LF-F-1010", ItemType.FOUND, "Black umbrella", "Umbrella",
                "Black", "", "Foldable black umbrella found in the mosque entrance rack.",
                "Mosque", "Islamabad", today.minusDays(3), "Admin Office", "STAFF-004",
                "051-9247000", "admin@example.com", ItemStatus.OPEN));
        items.add(new Item("LF-L-1011", ItemType.LOST, "Silver wrist watch", "Watch / Jewellery",
                "Silver", "Casio", "Casio silver watch removed during a cricket match at the sports ground.",
                "Sports Ground", "Islamabad", today.minusDays(8), "Hamza Iqbal", "SP22-BME-033",
                "0315-9900112", "hamza.iqbal@example.com", ItemStatus.OPEN));
        items.add(new Item("LF-F-1012", ItemType.FOUND, "Red hoodie", "Clothing",
                "Red", "", "Red hoodie left on a chair in the cafeteria, size medium.",
                "Cafeteria", "Lahore", today.minusDays(2), "Cafeteria Staff", "STAFF-017",
                "0320-3344556", "cafeteria@example.com", ItemStatus.OPEN));

        claims.add(new Claim("CLM-5001", "LF-F-1003", "Zainab Tariq", "FA22-BCS-071",
                "0309-8765432", "zainab.tariq@example.com",
                "Lock screen shows a photo of Margalla Hills and the case has a small star sticker.",
                today, ClaimStatus.PENDING));
        claims.add(new Claim("CLM-5002", "LF-F-1008", "Danish Ali", "SP23-BCS-005",
                "0311-2233557", "danish.ali@example.com",
                "Bottle has my initials D.A. scratched near the base.",
                today.minusDays(5), ClaimStatus.APPROVED));
    }
}

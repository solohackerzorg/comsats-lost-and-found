package com.comsats.lostandfound.storage;

import com.comsats.lostandfound.model.Claim;
import com.comsats.lostandfound.model.ClaimStatus;
import com.comsats.lostandfound.model.Item;
import com.comsats.lostandfound.model.ItemStatus;
import com.comsats.lostandfound.model.ItemType;
import com.comsats.lostandfound.util.CsvUtil;
import com.comsats.lostandfound.util.Validators;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * File I/O layer.
 *
 * <p>All records live in two plain CSV files inside the {@code data} folder,
 * so the project needs no database server and the files can be opened in
 * Excel. Every read and write is wrapped in try-catch, and a damaged line is
 * skipped instead of crashing the whole program.</p>
 */
public class CsvStorage {

    public static final String ITEMS_HEADER =
            "ID,Type,Title,Category,Colour,Brand,Description,Location,Campus,Date,Reporter,RegistrationNo,Phone,Email,Status";
    public static final String CLAIMS_HEADER =
            "ID,ItemID,Claimant,RegistrationNo,Phone,Email,Proof,Date,Status";

    private final Path dataFolder;
    private final Path itemsFile;
    private final Path claimsFile;
    private final Path activityLog;

    public CsvStorage(Path dataFolder) {
        this.dataFolder = dataFolder;
        this.itemsFile = dataFolder.resolve("items.csv");
        this.claimsFile = dataFolder.resolve("claims.csv");
        this.activityLog = dataFolder.resolve("activity.log.txt");
    }

    public Path getDataFolder() {
        return dataFolder;
    }

    public boolean hasSavedData() {
        return Files.exists(itemsFile) || Files.exists(claimsFile);
    }

    // ------------------------------------------------------------------ items

    public List<Item> loadItems() {
        List<Item> items = new ArrayList<>();
        if (!Files.exists(itemsFile)) {
            return items;
        }
        try (BufferedReader reader = Files.newBufferedReader(itemsFile, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // header
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                try {
                    List<String> f = CsvUtil.parseLine(line);
                    if (f.size() < 15 || f.get(0).isBlank() || f.get(2).isBlank()) {
                        continue; // incomplete line: skip it, keep the rest
                    }
                    boolean duplicate = false;
                    for (Item existing : items) {
                        if (existing.getId().equalsIgnoreCase(f.get(0))) {
                            duplicate = true;
                            break;
                        }
                    }
                    if (duplicate) {
                        continue; // one record per ID, first copy wins
                    }
                    items.add(new Item(
                            f.get(0), ItemType.fromLabel(f.get(1)), f.get(2), f.get(3), f.get(4),
                            f.get(5), f.get(6), f.get(7), f.get(8),
                            LocalDate.parse(f.get(9), Validators.DATE_FORMAT),
                            f.get(10), f.get(11), f.get(12), f.get(13),
                            ItemStatus.fromLabel(f.get(14))));
                } catch (RuntimeException ex) {
                    System.err.println("Skipping damaged item line: " + line);
                }
            }
        } catch (IOException ex) {
            System.err.println("Could not read items file: " + ex.getMessage());
        }
        return items;
    }

    public void saveItems(List<Item> items) throws IOException {
        Files.createDirectories(dataFolder);
        Path tempFile = itemsFile.resolveSibling(itemsFile.getFileName() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
            writer.write(ITEMS_HEADER);
            writer.newLine();
            for (Item item : items) {
                writer.write(CsvUtil.toLine(
                        item.getId(), item.getType().label(), item.getTitle(), item.getCategory(),
                        item.getColour(), item.getBrand(), item.getDescription(), item.getLocation(),
                        item.getCampus(), item.getDate().format(Validators.DATE_FORMAT),
                        item.getReporterName(), item.getRegistrationNo(), item.getPhone(),
                        item.getEmail(), item.getStatus().label()));
                writer.newLine();
            }
        }
        replaceAtomically(tempFile, itemsFile);
    }

    // ----------------------------------------------------------------- claims

    public List<Claim> loadClaims() {
        List<Claim> claims = new ArrayList<>();
        if (!Files.exists(claimsFile)) {
            return claims;
        }
        try (BufferedReader reader = Files.newBufferedReader(claimsFile, StandardCharsets.UTF_8)) {
            String line = reader.readLine(); // header
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                try {
                    List<String> f = CsvUtil.parseLine(line);
                    if (f.size() < 9 || f.get(0).isBlank() || f.get(1).isBlank()) {
                        continue;
                    }
                    boolean duplicate = false;
                    for (Claim existing : claims) {
                        if (existing.getId().equalsIgnoreCase(f.get(0))) {
                            duplicate = true;
                            break;
                        }
                    }
                    if (duplicate) {
                        continue; // one record per ID, first copy wins
                    }
                    claims.add(new Claim(
                            f.get(0), f.get(1), f.get(2), f.get(3), f.get(4), f.get(5), f.get(6),
                            LocalDate.parse(f.get(7), Validators.DATE_FORMAT),
                            ClaimStatus.fromLabel(f.get(8))));
                } catch (RuntimeException ex) {
                    System.err.println("Skipping damaged claim line: " + line);
                }
            }
        } catch (IOException ex) {
            System.err.println("Could not read claims file: " + ex.getMessage());
        }
        return claims;
    }

    public void saveClaims(List<Claim> claims) throws IOException {
        Files.createDirectories(dataFolder);
        Path tempFile = claimsFile.resolveSibling(claimsFile.getFileName() + ".tmp");
        try (BufferedWriter writer = Files.newBufferedWriter(tempFile, StandardCharsets.UTF_8)) {
            writer.write(CLAIMS_HEADER);
            writer.newLine();
            for (Claim claim : claims) {
                writer.write(CsvUtil.toLine(
                        claim.getId(), claim.getItemId(), claim.getClaimantName(),
                        claim.getRegistrationNo(), claim.getPhone(), claim.getEmail(),
                        claim.getProof(), claim.getDate().format(Validators.DATE_FORMAT),
                        claim.getStatus().label()));
                writer.newLine();
            }
        }
        replaceAtomically(tempFile, claimsFile);
    }

    /**
     * Replaces a data file with the fully written temporary copy, so a
     * crash or power cut mid-save can never leave a half-written CSV
     * behind: readers see either the old file or the new one.
     */
    private void replaceAtomically(Path tempFile, Path target) throws IOException {
        try {
            Files.move(tempFile, target, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // ------------------------------------------------------------- activity log

    /** Appends one line to data/activity.log.txt. Logging never breaks the app. */
    public void log(String action) {
        try {
            Files.createDirectories(dataFolder);
            String stamp = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            Files.writeString(activityLog, stamp + "  " + action + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE,
                    java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException ex) {
            System.err.println("Could not write activity log: " + ex.getMessage());
        }
    }
}

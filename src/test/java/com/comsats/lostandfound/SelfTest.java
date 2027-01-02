package com.comsats.lostandfound;

import com.comsats.lostandfound.model.Claim;
import com.comsats.lostandfound.model.ClaimStatus;
import com.comsats.lostandfound.model.Item;
import com.comsats.lostandfound.model.ItemStatus;
import com.comsats.lostandfound.model.ItemType;
import com.comsats.lostandfound.service.LostAndFoundService;
import com.comsats.lostandfound.service.MatchResult;
import com.comsats.lostandfound.storage.CsvStorage;
import com.comsats.lostandfound.util.CsvUtil;
import com.comsats.lostandfound.util.Validators;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

/**
 * Dependency-free self test. Run it after compiling:
 *
 * <pre>
 * java -cp out com.comsats.lostandfound.SelfTest
 * </pre>
 *
 * It uses a temporary data folder, so real records are never touched.
 */
public class SelfTest {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        testCsvRoundTrip();
        testValidators();

        Path temp = Files.createTempDirectory("lost-and-found-test");
        LostAndFoundService service = new LostAndFoundService(new CsvStorage(temp));

        check(service.getItems().size() == 12, "sample data seeds 12 items");
        check(service.countClaims(ClaimStatus.PENDING) == 1, "sample data seeds 1 pending claim");

        Item lost = service.addItem(ItemType.LOST, "Black Samsung phone", "Mobile Phone", "Black",
                "Samsung", "Black Samsung phone with blue cover, lost in the library.",
                "Main Library", "Islamabad", LocalDate.now(), "Test Student", "SP22-BCS-001",
                "0300-1234567", "test@example.com");
        check(lost.getId().startsWith("LF-L-"), "new lost report gets an LF-L id");

        Item found = service.addItem(ItemType.FOUND, "Samsung phone in blue cover", "Mobile Phone",
                "Black", "Samsung", "Found a black Samsung phone with a blue cover on a library desk.",
                "Main Library", "Islamabad", LocalDate.now(), "Finder", "SP22-BCS-002",
                "0300-7654321", "finder@example.com");
        check(found.getId().startsWith("LF-F-"), "new found report gets an LF-F id");

        List<MatchResult> matches = service.findMatches(lost);
        check(!matches.isEmpty() && matches.get(0).item().getId().equals(found.getId()),
                "smart matching pairs the lost phone with the found phone");
        check(matches.get(0).score() >= 70, "phone match scores at least 70, got "
                + matches.get(0).score());

        List<Item> search = service.searchItems("samsung", "Found", "All", "All", "Islamabad");
        check(search.stream().anyMatch(item -> item.getId().equals(found.getId())),
                "keyword + type + campus search finds the phone");

        Claim claim = service.addClaim(found.getId(), "Test Student", "SP22-BCS-001",
                "0300-1234567", "test@example.com", "Blue cover with a torn corner.");
        check(found.getStatus() == ItemStatus.CLAIM_PENDING,
                "filing a claim marks the item claim pending");

        Claim rival = service.addClaim(found.getId(), "Other Student", "SP22-BCS-099",
                "0300-9999999", "other@example.com", "It looks like mine.");
        service.decideClaim(claim, true);
        check(found.getStatus() == ItemStatus.RETURNED, "approved claim returns the item");
        check(rival.getStatus() == ClaimStatus.REJECTED,
                "other pending claims are rejected after approval");

        // Reload from disk: everything must survive a restart.
        LostAndFoundService reloaded = new LostAndFoundService(new CsvStorage(temp));
        check(reloaded.findItem(found.getId()) != null
                        && reloaded.findItem(found.getId()).getStatus() == ItemStatus.RETURNED,
                "records reload from CSV after restart");
        check(Files.exists(temp.resolve("items.csv"))
                        && Files.exists(temp.resolve("claims.csv"))
                        && Files.exists(temp.resolve("activity.log.txt")),
                "items.csv, claims.csv and activity log are written");
        check(reloaded.buildSummaryReport().contains("COMSATS University Islamabad"),
                "summary report is generated");

        // Guards added in the cycle 2 scan.
        check(service.addClaim(found.getId(), "Late Student", "SP22-BCS-777",
                "0300-1111111", "late@example.com", "Mine.") == null,
                "claim on a returned item is refused");
        Item keys = service.addItem(ItemType.FOUND, "Brass keys", "Keys", "Gold", "",
                "Brass keys on a ring.", "Main Gate", "Islamabad", LocalDate.now(),
                "Finder", "SP22-BCS-002", "0300-7654321", "finder@example.com");
        Claim first = service.addClaim(keys.getId(), "Owner", "SP22-BCS-010",
                "0300-2222222", "owner@example.com", "Ring has a blue bead.");
        check(first != null, "first claim on an open found item is accepted");
        check(service.addClaim(keys.getId(), "Owner Again", "sp22-bcs-010",
                "0300-2222222", "owner@example.com", "Same person again.") == null,
                "duplicate pending claim from the same registration number is refused");
        service.decideClaim(first, false);
        service.decideClaim(first, true);
        check(first.getStatus() == ClaimStatus.REJECTED,
                "a decided claim cannot be decided again");
        Item oldFound = service.addItem(ItemType.FOUND, "Black wallet", "Wallet / Purse",
                "Black", "", "Black leather wallet.", "Main Library", "Islamabad",
                LocalDate.now().minusDays(19), "Finder", "SP22-BCS-002",
                "0300-7654321", "finder@example.com");
        Item newLost = service.addItem(ItemType.LOST, "Black wallet", "Wallet / Purse",
                "Black", "", "Black leather wallet.", "Main Library", "Islamabad",
                LocalDate.now(), "Owner", "SP22-BCS-010",
                "0300-2222222", "owner@example.com");
        check(service.findMatches(newLost).stream()
                        .noneMatch(m -> m.item().getId().equals(oldFound.getId())),
                "an item found before it was lost does not match");
        check(CsvUtil.toExportLine("=2+5+cmd").startsWith("'="),
                "CSV export neutralises spreadsheet formulas");
        check(CsvUtil.toLine("=2+5").equals("=2+5"),
                "storage CSV still round-trips values unchanged");

        // Privacy: search must not index administrator-only contact fields.
        Item privateItem = service.addItem(ItemType.FOUND, "Green scarf", "Clothing", "Green",
                "", "Green scarf left in the auditorium.", "Auditorium", "Islamabad",
                LocalDate.now(), "Zebra Reporter", "SP22-BCS-999",
                "0300-7777777", "zebra@example.com");
        check(service.searchItems("SP22-BCS-999", "All", "All", "All", "All").isEmpty()
                        && service.searchItems("Zebra Reporter", "All", "All", "All", "All").isEmpty(),
                "student search cannot probe reporter name or registration number");
        check(service.searchItems("SP22-BCS-999", "All", "All", "All", "All", true)
                        .stream().anyMatch(item -> item.getId().equals(privateItem.getId())),
                "administrator search can use the registration number");
        Claim privateClaim = service.addClaim(privateItem.getId(), "Scarf Owner",
                "SP22-BCS-998", "0300-6666666", "owner2@example.com", "Initials on the tag.");
        check(privateClaim != null
                        && service.searchClaims("0300-6666666", "All").isEmpty()
                        && service.searchClaims("SP22-BCS-998", "All").isEmpty(),
                "student claim search cannot probe phone or registration number");
        check(service.searchClaims("0300-6666666", "All", true)
                        .stream().anyMatch(c -> c.getId().equals(privateClaim.getId())),
                "administrator claim search can use the phone number");
        boolean tempLeftBehind;
        try (java.util.stream.Stream<Path> files = Files.list(temp)) {
            tempLeftBehind = files.anyMatch(
                    file -> file.getFileName().toString().endsWith(".tmp"));
        }
        check(!tempLeftBehind, "atomic CSV saves leave no temporary files behind");

        // Multi-word search: words may appear anywhere, in any order, and
        // tokenising must not turn private fields into a student oracle.
        check(service.searchItems("scarf auditorium", "All", "All", "All", "All")
                        .stream().anyMatch(item -> item.getId().equals(privateItem.getId())),
                "multi-word search matches words in any order");
        check(service.searchItems("scarf SP22-BCS-999", "All", "All", "All", "All").isEmpty(),
                "multi-word student search still cannot probe private fields");

        // Returning/closing an item settles its pending claims.
        Claim keysClaim = service.addClaim(keys.getId(), "Owner", "SP22-BCS-010",
                "0300-2222222", "owner@example.com", "Ring has a blue bead.");
        check(keysClaim != null, "claim can be filed again after an earlier rejection");
        service.changeStatus(keys, ItemStatus.CLOSED);
        check(keysClaim.getStatus() == ClaimStatus.REJECTED,
                "closing an item rejects its pending claims instead of stranding them");

        // Unknown status text in a hand-edited CSV must not resurrect records.
        boolean itemStatusThrew = false;
        try {
            ItemStatus.fromLabel("Returend");
        } catch (IllegalArgumentException expected) {
            itemStatusThrew = true;
        }
        check(itemStatusThrew, "unknown item status is rejected, not treated as open");
        boolean claimStatusThrew = false;
        try {
            ClaimStatus.fromLabel("Approvd");
        } catch (IllegalArgumentException expected) {
            claimStatusThrew = true;
        }
        check(claimStatusThrew, "unknown claim status is rejected, not treated as pending");

        // Damaged CSV files: duplicates, unknown statuses and blank records
        // are skipped, the one good record of each kind survives.
        Path damaged = Files.createTempDirectory("lost-and-found-damaged");
        Files.writeString(damaged.resolve("items.csv"),
                CsvStorage.ITEMS_HEADER + "\n"
                        + "LF-F-2001,Found,Blue cap,Clothing,Blue,,Blue cap.,Cafeteria,Islamabad,"
                        + LocalDate.now() + ",Finder,SP22-BCS-002,0300-7654321,finder@example.com,Open\n"
                        + "LF-F-2001,Found,Duplicate cap,Clothing,Blue,,Copy.,Cafeteria,Islamabad,"
                        + LocalDate.now() + ",Finder,SP22-BCS-002,0300-7654321,finder@example.com,Open\n"
                        + "LF-F-2002,Found,Typo status,Clothing,Blue,,Cap.,Cafeteria,Islamabad,"
                        + LocalDate.now() + ",Finder,SP22-BCS-002,0300-7654321,finder@example.com,Returend\n");
        Files.writeString(damaged.resolve("claims.csv"),
                CsvStorage.CLAIMS_HEADER + "\n"
                        + "CLM-6001,LF-F-2001,Owner,SP22-BCS-010,0300-2222222,owner@example.com,"
                        + "Cap has a star.," + LocalDate.now() + ",Pending\n"
                        + "CLM-6001,LF-F-2001,Copy,SP22-BCS-011,0300-2222223,copy@example.com,"
                        + "Copy.," + LocalDate.now() + ",Pending\n"
                        + "CLM-6002,LF-F-2001,Typo,SP22-BCS-012,0300-2222224,typo@example.com,"
                        + "Typo.," + LocalDate.now() + ",Approvd\n");
        LostAndFoundService damagedService = new LostAndFoundService(new CsvStorage(damaged));
        check(damagedService.getItems().size() == 1,
                "damaged items.csv keeps only the one good record");
        check(damagedService.getClaims().size() == 1,
                "damaged claims.csv keeps only the one good record");

        // Same category and campus alone (35 points) is not a match: a
        // suggestion needs shared words, the same colour or the same place.
        Item umbrellaLost = service.addItem(ItemType.LOST, "Red umbrella", "Umbrella", "Red",
                "", "Crimson canopy.", "Cafeteria", "Islamabad",
                LocalDate.now().minusDays(60), "Owner", "SP22-BCS-010",
                "0300-2222222", "owner@example.com");
        Item parasolFound = service.addItem(ItemType.FOUND, "Blue parasol", "Umbrella", "Blue",
                "", "Azure shade.", "Hostel", "Islamabad",
                LocalDate.now(), "Finder", "SP22-BCS-002",
                "0300-7654321", "finder@example.com");
        check(service.findMatches(umbrellaLost).stream()
                        .noneMatch(m -> m.item().getId().equals(parasolFound.getId())),
                "category + campus alone does not suggest a match");
        service.changeStatus(umbrellaLost, ItemStatus.RETURNED);
        check(service.findMatches(umbrellaLost).isEmpty(),
                "a returned report needs no matches");

        // A claim whose item no longer exists cannot be approved (there is
        // nothing to hand over); rejecting it still closes the claim.
        Path orphan = Files.createTempDirectory("lost-and-found-orphan");
        Files.writeString(orphan.resolve("claims.csv"),
                CsvStorage.CLAIMS_HEADER + "\n"
                        + "CLM-7001,LF-F-404,Owner,SP22-BCS-010,0300-2222222,owner@example.com,"
                        + "Star sticker.," + LocalDate.now() + ",Pending\n");
        LostAndFoundService orphanService = new LostAndFoundService(new CsvStorage(orphan));
        Claim orphanClaim = orphanService.findClaim("CLM-7001");
        orphanService.decideClaim(orphanClaim, true);
        check(orphanClaim.getStatus() == ClaimStatus.PENDING,
                "claim on a missing item cannot be approved");
        orphanService.decideClaim(orphanClaim, false);
        check(orphanClaim.getStatus() == ClaimStatus.REJECTED,
                "claim on a missing item can still be rejected");

        // Claims register export: header, item title, quoted proof and
        // formula-shaped claimant names neutralised for spreadsheets.
        Path claimsExport = temp.resolve("claims-export.csv");
        service.exportClaimsCsv(List.of(new Claim("CLM-8001", parasolFound.getId(),
                "=cmd|calc", "SP22-BCS-010", "0300-2222222", "owner@example.com",
                "Star sticker, inside flap", LocalDate.now(), ClaimStatus.PENDING)),
                claimsExport);
        String exported = Files.readString(claimsExport);
        check(exported.startsWith("ClaimID,ItemID,ItemTitle,Claimant,")
                        && exported.contains("Blue parasol")
                        && exported.contains("'=cmd|calc")
                        && exported.contains("\"Star sticker, inside flap\""),
                "claims CSV export is complete and formula-safe");

        check(service.deleteItem(lost.getId()), "item can be deleted");
        check(service.findItem(lost.getId()) == null, "deleted item is gone");

        System.out.println("\nAll " + passed + " checks passed.");
    }

    private static void testCsvRoundTrip() {
        String line = CsvUtil.toLine("LF-F-1", "Wallet, black", "He said \"mine\"");
        List<String> fields = CsvUtil.parseLine(line);
        check(fields.size() == 3 && fields.get(1).equals("Wallet, black")
                        && fields.get(2).equals("He said \"mine\""),
                "CSV quoting survives commas and quotes");
    }

    private static void testValidators() {
        check(Validators.isValidPhone("0300-1234567"), "valid mobile number accepted");
        check(Validators.isValidPhone("+92 300 1234567"), "international format accepted");
        check(!Validators.isValidPhone("12345"), "short number rejected");
        check(Validators.isValidEmail("student@comsats.edu.pk"), "valid email accepted");
        check(!Validators.isValidEmail("student@"), "broken email rejected");
        check(Validators.isValidRegistrationNo("SP22-BCS-041"), "registration number accepted");
        check(Validators.isValidRegistrationNo("STAFF-009"), "staff ID accepted");
        check(!Validators.isValidRegistrationNo("ABCD"), "random word is not a registration number");
        check(!Validators.isValidRegistrationNo("----"), "dashes are not a registration number");
        check(!Validators.isValidEmail("a@b..c"), "email with empty domain part rejected");
        check(!Validators.isValidEmail("a@@b.com"), "email with two @ signs rejected");
        check(Validators.parsePastOrToday("2999-01-01") == null, "future date rejected");
        check(Validators.parsePastOrToday("not-a-date") == null, "garbage date rejected");
        check(Validators.parsePastOrToday("2026-02-31") == null,
                "impossible calendar date rejected, not moved to 28 February");
        check(!Validators.isValidPhone("0300-123456"),
                "10-digit 03 number is a mobile missing a digit, not a landline");
        check(Validators.isValidPhone("051-9247000"), "campus landline accepted");
        check(!Validators.isValidPhone("call 0300-1234567"),
                "letters are not a phone number");
        check(!Validators.isValidEmail("a..b@example.com"),
                "email with consecutive dots rejected");
        check(!Validators.isValidEmail("a@-example.com"),
                "email domain label cannot start with a hyphen");
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }
        passed++;
        System.out.println("PASS  " + name);
    }
}

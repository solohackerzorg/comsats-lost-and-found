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
        check(Validators.parsePastOrToday("2999-01-01") == null, "future date rejected");
        check(Validators.parsePastOrToday("not-a-date") == null, "garbage date rejected");
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }
        passed++;
        System.out.println("PASS  " + name);
    }
}

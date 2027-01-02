<div align="center">

<img src="assets/comsats-logo.png" alt="COMSATS University Islamabad logo" width="150">

# COMSATS Lost and Found Management System: Report, Search, Smart-Match and Claim Lost Items

**COMSATS University Islamabad**

Report a lost item, hand in a found item, search every report, get smart matches,
and claim belongings with proof of ownership.

[![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?logo=openjdk&logoColor=white)](#run-the-java-desktop-application)
[![Live in Browser](https://img.shields.io/badge/Live%20in-Browser-0B5FA5?logo=googlechrome&logoColor=white)](https://solohackerzorg.github.io/comsats-lost-and-found/)
[![No Dependencies](https://img.shields.io/badge/Dependencies-None-12805C)](#how-it-is-built)

**[Open the live browser version](https://solohackerzorg.github.io/comsats-lost-and-found/)**

</div>

---

## The problem

Students lose phones, wallets, student cards, keys and notebooks every week. Found items usually end up
in a drawer or with a guard, with no record, no search and no way for the owner to know the item was
handed in. This system gives the university one organised lost and found desk.

## What it does

| Feature | Detail |
|---|---|
| Report lost / found | Title, category, colour, brand, description, exact location, campus, date and reporter contact details |
| Search and filter | Instant multi-word keyword search ("wallet library" matches words in any order) plus filters for type, status, category and campus. Browser rows are keyboard selectable (Tab, then Enter) |
| Smart matching | Every lost report is scored against found reports (category, shared words, colour, location, campus, date closeness) |
| Proof-based claims | The claimant describes a private identifying detail only the real owner would know |
| Administrator approval | The desk verifies the proof, approves the claim, the item is marked returned and rival claims are rejected automatically |
| Roles | Students report, search and claim. The administrator can also edit reports, approve claims, mark items returned, close, delete and export reports. Reporter contact details and claim proof are visible to the administrator only, so no one can copy another claimant's proof. Student search never indexes those private fields either, so they cannot be probed one search at a time |
| Dashboard | Total, lost, found, returned, pending claims, recovery rate, recent reports and category breakdown |
| Reports | Administration summary report, CSV export of filtered or all items, and an administrator-only claims register CSV (claimant contact details and proof, formula-safe) |
| Persistence | Java version saves to CSV files with an activity log, written atomically so a crash mid-save cannot corrupt records. Browser version saves in the browser (localStorage) |
| Validation | Pakistani mobile numbers, email, COMSATS registration numbers (for example `SP22-BCS-041`), no future dates |
| All campuses | Islamabad, Lahore, Abbottabad, Wah, Attock, Sahiwal, Vehari and Virtual Campus |

## Try it in the browser

Open the live version, no installation needed:

**https://solohackerzorg.github.io/comsats-lost-and-found/**

- **Student:** click *Continue as Student*.
- **Administrator:** username `admin`, password `admin123` (documented here so the approval flow can be tested).

Good first test: open **Lost & Found Items**, select `LF-L-1002` (black wallet lost near library),
then click **Find Smart Matches**. The found wallet `LF-F-1001` should rank at the top.

## Run the Java desktop application

You need JDK 17 or newer. There are no external libraries to install.

```bash
git clone https://github.com/solohackerzorg/comsats-lost-and-found.git
cd comsats-lost-and-found
./run.sh
```

On Windows:

```bat
run.bat
```

Or compile and run manually:

```bash
mkdir out
javac -d out $(find src/main -name "*.java")
java -cp out:src/main/resources com.comsats.lostandfound.Main
```

On the first run the program creates a `data` folder with sample records:

```text
data/items.csv         every lost and found report
data/claims.csv        every ownership claim
data/activity.log.txt  timestamped log of reports, claims and decisions
```

Delete the `data` folder to start again with fresh sample data, or edit the CSV files directly
(they open in Excel). Damaged lines in a CSV (including duplicate IDs and unknown statuses) are skipped instead of crashing the program or quietly reopening returned items and decided claims.

### Run the self test

```bash
javac -d out $(find src -name "*.java")
java -cp out com.comsats.lostandfound.SelfTest
```

The test covers CSV quoting and formula-safe export, validation, smart matching
(including the rule that an item found before it was lost cannot match), the full
claim approval flow, duplicate-claim and double-decision guards, rejection of rival
claims, reloading records from disk, privacy-safe multi-word search, atomic CSV saves, damaged-CSV handling, orphan-claim and weak-match guards, claims register export and report generation (60 checks).

The browser edition has its own regression tests:

```bash
node --test tests/app.test.cjs
```

## How it is built

```text
src/main/java/com/comsats/lostandfound/
  Main.java                      entry point
  model/                         Item, Claim, ItemType, ItemStatus, ClaimStatus
  service/                       LostAndFoundService (search, matching, statistics), MatchResult
  storage/                       CsvStorage (File I/O for items, claims, activity log)
  ui/                            Swing screens: login, dashboard, items, claims, reports, about
  util/                          CsvUtil (quoted CSV parsing), Validators
src/test/java/.../SelfTest.java  dependency-free tests
index.html, styles.css, app.js   browser edition, same rules, live on GitHub Pages
assets/comsats-logo.png          COMSATS University Islamabad emblem
docs/METHODOLOGY.md              full project methodology
```

Java concepts used, as required by the course project:

- **OOP:** classes, encapsulation, enums, packages, layered architecture
- **Arrays and ArrayList:** fixed category/campus/location lists, record collections
- **Loops and conditionals:** searching, filtering, counting, matching
- **Methods:** small single-purpose methods in the service and utility layers
- **String handling:** trimming, case-insensitive search, word extraction, CSV quoting and parsing
- **Exception handling:** try-catch around all file reading and writing
- **File I/O:** CSV persistence plus an append-only activity log

## Smart matching score

| Signal | Points |
|---|---|
| Same category | 30 |
| Shared meaningful words in title/description | up to 30 |
| Same colour | 15 |
| Same location | 15 |
| Same campus | 5 |
| Dates within 7 days | 5 |

Matches scoring 35 or more are shown, best first, with the reasons listed so the desk can judge quickly. A suggestion also needs a substantive signal (shared words, the same colour or the same location), so sharing only a category and campus never produces a match, and returned or closed reports are not matched.


## Frequently asked questions

### How does the COMSATS Lost and Found system work?

A student reports a lost item or hands in a found item with its category, colour, location and campus. The system scores every lost report against found reports using category, shared words, colour, location, campus and date closeness, then shows the best smart matches first.

### How does a student claim a found item?

The claimant describes a private identifying detail only the real owner would know. The administrator verifies that proof, approves the claim, and the item is marked returned. Reporter contact details and claim proof are visible to the administrator only.

### Which COMSATS campuses does it cover?

Islamabad, Lahore, Abbottabad, Wah, Attock, Sahiwal, Vehari and the Virtual Campus.

### Is there a Java desktop version as well as the browser version?

Yes. The Java 17 desktop application (Swing, no external libraries) saves records to CSV files, and the browser edition runs the same rules live on GitHub Pages with local storage.

## Methodology

The complete methodology (problem analysis, requirements, architecture, data design, matching
algorithm, validation, testing, limitations and future work) is in
[docs/METHODOLOGY.md](docs/METHODOLOGY.md).

## Developer

**Muhammad Naseer**, founder of [ASTRIV](https://solohackerzorg.github.io/astriv/), an education and technology ecosystem and agency in Islamabad, Pakistan.
GitHub: [github.com/solohackerzorg](https://github.com/solohackerzorg)

Related open source projects: [CertVerify](https://github.com/solohackerzorg/certverify) (certificate verification with signed tokens and QR codes) and [ScamCheck Pakistan](https://github.com/solohackerzorg/scamcheck-pakistan) (scam message checker).

COMSATS University Islamabad, Park Road, Tarlai Kalan, Islamabad, Pakistan.
The university emblem belongs to COMSATS University Islamabad and is used here to identify the
institution this student project was built for.

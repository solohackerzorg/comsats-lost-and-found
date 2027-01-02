# Methodology

## COMSATS Lost and Found Management System

**Institution:** COMSATS University Islamabad
**Developer:** Muhammad Naseer
**Language:** Java (desktop application) with a browser edition running the same logic
**Live version:** https://solohackerzorg.github.io/comsats-lost-and-found/

---

## 1. Problem analysis

On a busy campus, belongings are lost and found every day: phones in the cafeteria, wallets in the
library, student cards in corridors, keys in parking areas. The usual process is informal. A found
item is handed to a guard or left at a desk, the owner asks around, and most items are never reunited
with their owners because there is no single record that both sides can search.

Three specific weaknesses were identified:

1. **No central record.** Lost reports and found reports live in different places, so they are never compared.
2. **No verification.** When somebody claims an item, there is no recorded proof that it belongs to them.
3. **No follow-up.** Nobody can answer simple questions such as how many items were returned this month.

## 2. Objectives

- Give students one place to report lost items and hand in found items.
- Make every report searchable by keyword, type, status, category and campus.
- Automatically suggest likely matches between lost and found reports.
- Protect owners with a proof-of-ownership claim process approved by the desk.
- Give the administration live statistics and exportable reports.
- Keep the system simple enough to run anywhere: no database server, no paid services, no external libraries.

## 3. Users and roles

| Role | Can do |
|---|---|
| Student | Report lost/found items, search and filter, view smart matches, file a claim with proof. Reporter contact details and claim proof are administrator-only, and student search never indexes them |
| Administrator (lost and found desk) | Everything a student can do, plus edit reports, approve/reject claims, mark items returned, close reports, delete records and export CSV with contact details |

Administrator login for testing: `admin` / `admin123`. Students continue without a password.

## 4. Functional requirements

1. Report a lost or found item with title, category, colour, brand, description, location, campus,
   date, reporter name, registration number, mobile number and email.
2. Generate readable IDs automatically (`LF-L-1002` for lost, `LF-F-1001` for found, `CLM-5001` for claims).
3. Search by keyword and filter by type, status, category and campus.
4. Score possible matches between a report and opposite-type reports, with reasons.
5. File a claim containing a private identifying detail as proof of ownership.
6. Approve a claim: the item becomes **Returned** and all other pending claims on it are rejected.
7. Reject a claim: the item returns to **Open** if no other claim is pending.
8. Dashboard with totals, recovery rate, recent reports and category breakdown.
9. Export filtered items to CSV and save a plain-text administration summary report.
10. Persist everything between runs and keep an activity log.

## 5. Non-functional requirements

- **Usability:** one window, clear tabs, COMSATS purple/blue identity, readable tables.
- **Reliability:** damaged CSV lines are skipped; the program never crashes on bad data.
- **Portability:** pure Java Swing, runs on Windows, macOS and Linux with JDK 17+.
- **Maintainability:** layered packages so screens, rules and file handling can change independently.
- **Privacy:** contact details are only shown inside the desk system; claim proof is checked by the administrator.

## 6. Architecture

The Java application follows a simple layered architecture. Each layer only talks to the layer below it.

```text
+---------------------------------------------------------------+
|  UI layer (Swing)                                             |
|  LoginDialog, LostAndFoundApp, ItemFormDialog, ClaimDialog    |
+------------------------------^--------------------------------+
                               | calls methods, shows results
+------------------------------+--------------------------------+
|  Service layer                                                |
|  LostAndFoundService: add/search/filter, smart matching,      |
|  claim decisions, statistics, reports                         |
+------------------------------^--------------------------------+
                               | load / save lists
+------------------------------+--------------------------------+
|  Storage layer                                                |
|  CsvStorage: data/items.csv, data/claims.csv,                 |
|  data/activity.log.txt                                        |
+---------------------------------------------------------------+
        Model classes (Item, Claim, enums) are shared by all layers.
        Util classes (CsvUtil, Validators) support every layer.
```

The browser edition (`index.html`, `styles.css`, `app.js`) mirrors the same layers in JavaScript:
seed data and `localStorage` replace the CSV files, and the matching/claim rules are identical.

## 7. Data design

### items.csv

```text
ID,Type,Title,Category,Colour,Brand,Description,Location,Campus,Date,Reporter,RegistrationNo,Phone,Email,Status
LF-F-1001,Found,Black leather wallet,Wallet / Purse,Black,,Wallet with student card...,Main Library,Islamabad,2026-12-23,Ayesha Khan,SP22-BCS-014,0300-1234567,ayesha.khan@example.com,Open
```

### claims.csv

```text
ID,ItemID,Claimant,RegistrationNo,Phone,Email,Proof,Date,Status
CLM-5001,LF-F-1003,Zainab Tariq,FA22-BCS-071,0309-8765432,zainab.tariq@example.com,Lock screen shows...,2026-12-24,Pending
```

### Item life cycle

```text
Report created -> Open -> claim filed -> Claim Pending -> claim approved -> Returned
                              |                                |
                              +---- claim rejected ------------+--> back to Open
Open / Claim Pending -> administrator closes the report -> Closed
```

### Claim life cycle

```text
Pending -> Approved   (item handed to the owner)
Pending -> Rejected   (proof did not match, or another claim was approved)
```

## 8. Smart matching algorithm

When a report is created or selected, it is compared with every open report of the opposite type
(a lost report against found reports and the other way round). Points are awarded as follows:

| Signal | Points | Reason shown to the user |
|---|---|---|
| Same category | 30 | same category |
| Shared meaningful words in title/description/brand | 10 each, maximum 30 | N matching words |
| Same colour | 15 | same colour |
| Same location | 15 | same location |
| Same campus | 5 | same campus |
| Dates within 7 days | 5 | dates are close |

Meaningful words are produced by lower-casing the text, removing punctuation, splitting on spaces and
dropping filler words such as "the", "near" and "found". Only matches scoring **35 or more** are
shown, sorted best first, each with its reasons, and only when a substantive signal is present (shared words, the same colour or the same location), so sharing only a category and campus never suggests a match. The threshold keeps weak coincidences off the screen
while the reasons keep the final decision with a human.

Example: `LF-L-1002` "Black wallet lost near library" matches `LF-F-1001` "Black leather wallet"
with same category, matching words (black, wallet, library), same colour, same location, same campus
and close dates, scoring near the maximum.

## 9. Validation rules

| Field | Rule |
|---|---|
| Title, description, name | Required, trimmed |
| Date | `yyyy-MM-dd`, valid calendar date, not in the future |
| Registration number | COMSATS pattern such as `SP22-BCS-041` (staff IDs also accepted) |
| Mobile number | Pakistani format `03xx-xxxxxxx`, `+92` form and campus landlines accepted |
| Email | One `@`, a dot after it, no spaces |
| Claim proof | Required; this is the security heart of the system |

## 10. Java concepts applied

| Course concept | Where it is used |
|---|---|
| Classes and objects | `Item`, `Claim`, service and dialog classes |
| Encapsulation | Private fields with getters/setters in the model classes |
| Enums | `ItemType`, `ItemStatus`, `ClaimStatus`, `Role` |
| Arrays | `CATEGORIES`, `CAMPUSES`, `LOCATIONS` drop-down choices |
| ArrayList | In-memory collections of items and claims |
| Loops | Search, filtering, counting, matching, CSV reading |
| Conditionals | Validation, status transitions, role checks |
| Methods | Small single-purpose methods across service and utility layers |
| String handling | Search text building, word extraction, CSV quoting/parsing, formatting |
| Try-catch | All file reading/writing, date parsing, damaged-line recovery |
| File I/O | CSV persistence and append-only activity log |

## 11. Testing

`SelfTest.java` runs 60 dependency-free checks in a temporary folder:

- CSV quoting survives commas and quotation marks.
- Phone, email, registration number and date validation accept/reject correctly.
- Sample data seeds 12 items and the expected pending claim.
- New reports receive correct `LF-L-` / `LF-F-` IDs.
- Smart matching pairs a lost phone with the matching found phone at a high score.
- Keyword, type and campus filters find the right record.
- Filing a claim moves the item to Claim Pending.
- Approving a claim returns the item and rejects rival claims.
- Records reload from CSV after a restart; all three data files exist.
- The summary report is generated and deletion works.

Manual testing covered the welcome screen, dashboard, item search, report form, claim form,
administrator approval, CSV export and the browser edition on desktop and mobile widths.

## 12. How to run

Java desktop version (JDK 17+):

```bash
./run.sh        # Linux / macOS
run.bat         # Windows
```

Browser version: open https://solohackerzorg.github.io/comsats-lost-and-found/

## 13. Limitations

- The Java version is a single-desk desktop program; two desks editing the same CSV at once is not supported.
- The browser edition stores data in one browser (`localStorage`), so records are not shared between devices.
- Administrator credentials are fixed for project testing and must be changed for real deployment.
- Item photographs are described in text rather than uploaded.

## 14. Future work

- Shared database and student login with university accounts.
- Photo upload for found items with privacy-safe thumbnails.
- Email/SMS notification when a strong match or claim decision happens.
- QR code on the desk counter linking straight to the report form.
- Monthly analytics per campus, category and location to prevent losses.

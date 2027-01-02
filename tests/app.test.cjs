"use strict";
const test = require("node:test");
const assert = require("node:assert");
global.document = { addEventListener() {} };
const app = require("../app.js");

test("registration numbers are really validated", () => {
  assert.equal(app.validRegNo("SP22-BCS-041"), true);
  assert.equal(app.validRegNo("STAFF-009"), true);
  assert.equal(app.validRegNo("ABCD"), false);
  assert.equal(app.validRegNo("----"), false);
  assert.equal(app.validRegNo("SP22-BCS-41"), false);
});

test("emails with empty domain parts are rejected", () => {
  assert.equal(app.validEmail("student@comsats.edu.pk"), true);
  assert.equal(app.validEmail("a@b..c"), false);
  assert.equal(app.validEmail("a@@b.com"), false);
  assert.equal(app.validEmail("student@"), false);
});

test("CSV export neutralises spreadsheet formulas", () => {
  assert.equal(app.csvCell("=2+5+cmd|calc"), "'=2+5+cmd|calc");
  assert.equal(app.csvCell("+SUM(A1:A9)"), "'+SUM(A1:A9)");
  assert.equal(app.csvCell("@evil"), "'@evil");
  assert.equal(app.csvCell("Black, wallet"), '"Black, wallet"');
  assert.equal(app.csvCell("plain"), "plain");
});

test("today uses the local calendar date, not UTC", () => {
  const lateEvening = new Date(2026, 11, 29, 23, 30); // local time
  assert.equal(app.localDate(lateEvening), "2026-12-29");
});

test("an item found before it was lost cannot match", () => {
  const lost = { id: "LF-L-1", type: "Lost", title: "Black wallet", category: "Wallet / Purse",
    colour: "Black", brand: "", description: "black leather wallet", location: "Main Library",
    campus: "Islamabad", date: "2026-12-20", status: "Open" };
  const foundEarly = { ...lost, id: "LF-F-1", type: "Found", date: "2026-12-01" };
  const foundAfter = { ...lost, id: "LF-F-2", type: "Found", date: "2026-12-21" };
  app._setData([lost, foundEarly, foundAfter], []);
  const matches = app.findMatches(lost);
  assert.deepEqual(matches.map((m) => m.item.id), ["LF-F-2"]);
});

test("brand words count on both sides of a match", () => {
  const lost = { id: "LF-L-1", type: "Lost", title: "Phone", category: "Mobile Phone",
    colour: "", brand: "Samsung", description: "phone", location: "Cafeteria",
    campus: "Islamabad", date: "2026-12-20", status: "Open" };
  const found = { ...lost, id: "LF-F-1", type: "Found", date: "2026-12-20" };
  app._setData([lost, found], []);
  const matches = app.findMatches(lost);
  assert.equal(matches.length, 1);
  assert.ok(matches[0].reasons.some((r) => r.includes("matching word")));
});

test("public search text never indexes private contact fields", () => {
  const item = { id: "LF-F-1", type: "Found", title: "Wallet", category: "Wallet / Purse",
    colour: "Black", brand: "", description: "leather wallet", location: "Main Library",
    campus: "Islamabad", date: "2026-12-20", reporterName: "Zebra Reporter",
    registrationNo: "SP22-BCS-999", phone: "0300-9999999", email: "zebra@example.com", status: "Open" };
  const publicText = app.itemSearchText(item, false);
  assert.ok(!publicText.includes("zebra reporter"), "reporter name must not be searchable by students");
  assert.ok(!publicText.includes("sp22-bcs-999"), "registration number must not be searchable by students");
  assert.ok(app.itemSearchText(item, true).includes("sp22-bcs-999"), "admin can search by registration number");
  const claim = { id: "CLM-1", itemId: "LF-F-1", claimantName: "Zebra Claimant",
    registrationNo: "SP22-BCS-998", phone: "0300-8888888", email: "claimant@example.com",
    proof: "secret star sticker", date: "2026-12-21", status: "Pending" };
  const publicClaim = app.claimSearchText(claim, false);
  for (const secret of ["sp22-bcs-998", "0300-8888888", "claimant@example.com", "secret star"]) {
    assert.ok(!publicClaim.includes(secret), "claim search must not index " + secret);
  }
  assert.ok(app.claimSearchText(claim, true).includes("0300-8888888"), "admin can search claims by phone");
});

test("an intentionally emptied record store stays empty, sample data does not return", () => {
  assert.deepEqual(app.parseSavedData({ items: [], claims: [] }), { items: [], claims: [] });
  assert.equal(app.parseSavedData(null), null);
  assert.equal(app.parseSavedData({ items: "nope", claims: [] }), null);
});

test("damaged stored records are normalised or dropped, never crash matching", () => {
  const parsed = app.parseSavedData({
    items: [
      { id: "LF-F-1", type: "Found", title: "Wallet", category: "Wallet / Purse",
        location: "Main Library", campus: "Islamabad", date: "2026-12-20",
        reporterName: "Finder", status: "Open" },
      { id: "LF-F-2", type: "Found", title: "Evil", category: "Keys",
        location: "Main Gate", campus: "Islamabad", date: "2026-12-20",
        reporterName: "Finder", status: 'x"><svg onload=alert(1)>' }
    ],
    claims: []
  });
  assert.equal(parsed.items.length, 1, "record with an unknown status is dropped");
  assert.equal(parsed.items[0].colour, "");
  assert.equal(parsed.items[0].brand, "");
  assert.equal(parsed.items[0].description, "");
  const lost = { id: "LF-L-1", type: "Lost", title: "Wallet", category: "Wallet / Purse",
    colour: "Black", brand: "Acme", description: "wallet", location: "Main Library",
    campus: "Islamabad", date: "2026-12-19", status: "Open" };
  app._setData([lost, parsed.items[0]], []);
  assert.doesNotThrow(() => app.findMatches(lost));
});

test("impossible calendar dates in storage are rejected", () => {
  assert.equal(app.validDateText("2026-02-31"), false);
  assert.equal(app.validDateText("2026-12-31"), true);
  assert.equal(app.validDateText("2026-13-01"), false);
});

test("status pill cannot break out of its class attribute", () => {
  const html = app.pill('x"><svg onload=alert(1)>');
  assert.ok(!html.includes("<svg"), "pill must escape the status text");
  assert.ok(!html.includes('class="pill x"'), "pill class must be sanitised");
});

test("multi-word search matches words in any order, not only exact phrases", () => {
  const item = { id: "LF-F-1", type: "Found", title: "Black leather wallet", category: "Wallet / Purse",
    colour: "Black", brand: "", description: "Handed in at the desk.", location: "Main Library",
    campus: "Islamabad", date: "2026-12-20", reporterName: "Finder", registrationNo: "SP22-BCS-001",
    phone: "0300-1111111", email: "f@example.com", status: "Open" };
  const text = app.itemSearchText(item, false);
  assert.equal(app.searchMatches(text, "wallet library"), true);
  assert.equal(app.searchMatches(text, "library wallet black"), true);
  assert.equal(app.searchMatches(text, "wallet cafeteria"), false);
  assert.equal(app.searchMatches(text, "  "), true);
  // Token search must not become a privacy oracle: private tokens stay unfindable.
  assert.equal(app.searchMatches(text, "wallet sp22-bcs-001"), false);
});

test("stored records with markup in their ID are dropped, never rendered", () => {
  const parsed = app.parseSavedData({
    items: [{ id: 'x"><svg onload=alert(1)>', type: "Found", title: "Wallet", category: "Keys",
      location: "Main Gate", campus: "Islamabad", date: "2026-12-20",
      reporterName: "Finder", status: "Open" }],
    claims: [{ id: "CLM-1", itemId: 'y"><svg onload=alert(2)>', claimantName: "Owner",
      registrationNo: "SP22-BCS-010", proof: "secret", date: "2026-12-20", status: "Pending" }]
  });
  assert.equal(parsed.items.length, 0);
  assert.equal(parsed.claims.length, 0);
});

test("approving a claim on a returned or closed item cannot hand it over twice", () => {
  for (const status of ["Returned", "Closed"]) {
    const item = { id: "LF-F-1", status };
    const claim = { id: "CLM-1", itemId: "LF-F-1", status: "Pending" };
    assert.equal(app.decideClaimState(claim, item, true, [claim]), null);
    assert.equal(claim.status, "Pending", "claim stays pending for the desk to reject");
    assert.equal(item.status, status);
  }
  const item = { id: "LF-F-1", status: "Claim Pending" };
  const winner = { id: "CLM-1", itemId: "LF-F-1", status: "Pending" };
  const rival = { id: "CLM-2", itemId: "LF-F-1", status: "Pending" };
  assert.equal(app.decideClaimState(winner, item, true, [winner, rival]), "Approved");
  assert.equal(item.status, "Returned");
  assert.equal(rival.status, "Rejected");
});

test("marking an item returned or closed settles its pending claims", () => {
  const item = { id: "LF-F-1", status: "Claim Pending" };
  const pending = { id: "CLM-1", itemId: "LF-F-1", status: "Pending" };
  const other = { id: "CLM-2", itemId: "LF-F-9", status: "Pending" };
  app.applyItemStatus(item, "Closed", [pending, other]);
  assert.equal(item.status, "Closed");
  assert.equal(pending.status, "Rejected", "no claim is left pending on a closed item");
  assert.equal(other.status, "Pending", "claims on other items are untouched");
});

test("a failed browser save is reported instead of silently losing records", () => {
  global.localStorage = { setItem() { throw new Error("quota"); } };
  assert.equal(app.saveData(), false);
  let stored = null;
  global.localStorage = { setItem(key, value) { stored = value; } };
  assert.equal(app.saveData(), true);
  assert.ok(stored.includes("items"));
  delete global.localStorage;
});

test("a claim whose item no longer exists cannot be approved, only rejected", () => {
  const claim = { id: "CLM-1", itemId: "LF-F-404", status: "Pending" };
  assert.equal(app.decideClaimState(claim, null, true, [claim]), null);
  assert.equal(claim.status, "Pending", "nothing can be handed over, so approval is refused");
  assert.equal(app.decideClaimState(claim, null, false, [claim]), "Rejected");
});

test("same category and campus alone is not a smart match", () => {
  const lost = { id: "LF-L-1", type: "Lost", title: "Red umbrella", category: "Umbrella",
    colour: "Red", brand: "", description: "crimson canopy", location: "Cafeteria",
    campus: "Islamabad", date: "2026-01-01", status: "Open" };
  const unrelated = { id: "LF-F-1", type: "Found", title: "Blue parasol", category: "Umbrella",
    colour: "Blue", brand: "", description: "azure shade", location: "Hostel",
    campus: "Islamabad", date: "2026-06-01", status: "Open" };
  app._setData([lost, unrelated], []);
  assert.deepEqual(app.findMatches(lost), [],
    "category + campus (35) with no shared words, colour or location must not be suggested");
  const settled = { ...lost, status: "Returned" };
  const strong = { ...unrelated, title: "Red umbrella", colour: "Red",
    description: "crimson canopy", location: "Cafeteria", date: "2026-01-02" };
  app._setData([settled, strong], []);
  assert.deepEqual(app.findMatches(settled), [], "a returned report needs no matches");
});

test("phone and email validation reject near-misses", () => {
  assert.equal(app.validPhone("0300-123456"), false, "10-digit 03 number is a mobile missing a digit");
  assert.equal(app.validPhone("051-9247000"), true, "campus landline still accepted");
  assert.equal(app.validPhone("call 0300-1234567"), false, "letters are not a phone number");
  assert.equal(app.validEmail("a..b@example.com"), false);
  assert.equal(app.validEmail(".a@example.com"), false);
  assert.equal(app.validEmail("a@-example.com"), false);
  assert.equal(app.validEmail("a@example.c"), false);
  assert.equal(app.validEmail("first.last@comsats.edu.pk"), true);
});

test("claims CSV export is administrator-only and formula-safe", () => {
  const item = { id: "LF-F-1", title: "Wallet" };
  const claim = { id: "CLM-1", itemId: "LF-F-1", claimantName: "=cmd|calc",
    registrationNo: "SP22-BCS-010", phone: "0300-2222222", email: "o@example.com",
    proof: "Star sticker, inside flap", date: "2026-12-20", status: "Pending" };
  app._setData([item], [claim]);
  assert.equal(app.claimsCsv([claim], false), null,
    "students must never export claimant contact details or proof");
  const csv = app.claimsCsv([claim], true);
  assert.ok(csv.startsWith("ClaimID,ItemID,ItemTitle,Claimant,RegistrationNo,Phone,Email,Proof,Date,Status"));
  assert.ok(csv.includes("'=cmd|calc"), "formula claimant name is neutralised");
  assert.ok(csv.includes('"Star sticker, inside flap"'), "proof with a comma is quoted");
  assert.ok(csv.includes("Wallet"), "item title is included for the desk register");
});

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

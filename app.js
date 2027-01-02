"use strict";
/*
 * COMSATS University Islamabad - Lost and Found Management System (browser edition)
 * Same rules as the Java desktop application in src/: reports, search, smart
 * matching, proof-based claims, administrator approval and CSV export.
 * Records are saved in this browser with localStorage.
 */

const CATEGORIES = ["Mobile Phone", "Laptop / Tablet", "Wallet / Purse", "Student Card / Documents",
  "Keys", "Bag / Backpack", "Books / Notes", "Headphones / Earbuds", "Watch / Jewellery",
  "Clothing", "Umbrella", "Water Bottle", "Other"];
const CAMPUSES = ["Islamabad", "Lahore", "Abbottabad", "Wah", "Attock", "Sahiwal", "Vehari", "Virtual Campus"];
const LOCATIONS = ["Main Library", "Computer Science Block", "Engineering Block", "Management Sciences Block",
  "Cafeteria", "Auditorium", "Main Gate", "Parking Area", "Mosque", "Sports Ground",
  "Computer Lab", "Lecture Hall", "Hostel", "Bus Stop", "Other"];
const STORAGE_KEY = "comsats-lost-and-found-v1";

let role = "Student";
let items = [];
let claims = [];
let selectedItemId = null;
let selectedClaimId = null;
let editingItemId = null;
let reportType = "Found";
let claimItemId = null;

const $ = (id) => document.getElementById(id);
const esc = (text) => String(text ?? "").replace(/[&<>"']/g,
  (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const localDate = (d) => d.getFullYear() + "-" + String(d.getMonth() + 1).padStart(2, "0")
  + "-" + String(d.getDate()).padStart(2, "0");
const today = () => localDate(new Date());
const daysAgo = (n) => { const d = new Date(); d.setDate(d.getDate() - n); return localDate(d); };
const pill = (text) => `<span class="pill ${String(text).toLowerCase().replace(/[^a-z0-9]+/g, "-")}">${esc(text)}</span>`;

/* ------------------------------------------------------------------ data */

function seedData() {
  items = [
    { id: "LF-F-1001", type: "Found", title: "Black leather wallet", category: "Wallet / Purse", colour: "Black", brand: "", description: "Wallet with student card and some cash, handed in at the library desk.", location: "Main Library", campus: "Islamabad", date: daysAgo(1), reporterName: "Ayesha Khan", registrationNo: "SP22-BCS-014", phone: "0300-1234567", email: "ayesha.khan@example.com", status: "Open" },
    { id: "LF-L-1002", type: "Lost", title: "Black wallet lost near library", category: "Wallet / Purse", colour: "Black", brand: "", description: "Lost my black leather wallet near the main library reading hall.", location: "Main Library", campus: "Islamabad", date: daysAgo(2), reporterName: "Ali Raza", registrationNo: "SP22-BCS-041", phone: "0321-7654321", email: "ali.raza@example.com", status: "Open" },
    { id: "LF-F-1003", type: "Found", title: "Samsung Galaxy phone", category: "Mobile Phone", colour: "Blue", brand: "Samsung", description: "Blue Samsung phone with a cracked corner, found on a cafeteria table.", location: "Cafeteria", campus: "Islamabad", date: daysAgo(1), reporterName: "Security Desk", registrationNo: "STAFF-009", phone: "0333-5550142", email: "security@example.com", status: "Claim Pending" },
    { id: "LF-L-1004", type: "Lost", title: "University student card", category: "Student Card / Documents", colour: "White", brand: "COMSATS", description: "Student card in a transparent holder, last seen in CS block corridor.", location: "Computer Science Block", campus: "Islamabad", date: daysAgo(3), reporterName: "Fatima Noor", registrationNo: "FA23-BSE-027", phone: "0345-9988776", email: "fatima.noor@example.com", status: "Open" },
    { id: "LF-F-1005", type: "Found", title: "Set of three keys", category: "Keys", colour: "Silver", brand: "", description: "Three keys on a red keychain, found near the main gate parking.", location: "Parking Area", campus: "Islamabad", date: daysAgo(4), reporterName: "Bilal Ahmed", registrationNo: "SP21-BEE-063", phone: "0301-2233445", email: "bilal.ahmed@example.com", status: "Open" },
    { id: "LF-L-1006", type: "Lost", title: "Grey HP laptop bag", category: "Bag / Backpack", colour: "Grey", brand: "HP", description: "Grey laptop bag with charger and notebook, left in Lecture Hall 4.", location: "Lecture Hall", campus: "Islamabad", date: daysAgo(5), reporterName: "Usman Tariq", registrationNo: "FA22-BCS-118", phone: "0312-6677889", email: "usman.tariq@example.com", status: "Open" },
    { id: "LF-F-1007", type: "Found", title: "White wireless earbuds case", category: "Headphones / Earbuds", colour: "White", brand: "", description: "Earbuds charging case found under a bench outside the auditorium.", location: "Auditorium", campus: "Islamabad", date: daysAgo(2), reporterName: "Hira Shahid", registrationNo: "SP23-BBA-052", phone: "0322-4455667", email: "hira.shahid@example.com", status: "Open" },
    { id: "LF-F-1008", type: "Found", title: "Blue water bottle", category: "Water Bottle", colour: "Blue", brand: "", description: "Steel water bottle left in Computer Lab 3 after the morning session.", location: "Computer Lab", campus: "Islamabad", date: daysAgo(6), reporterName: "Lab Assistant", registrationNo: "STAFF-021", phone: "0334-1122334", email: "lab3@example.com", status: "Returned" },
    { id: "LF-L-1009", type: "Lost", title: "Data Structures notebook", category: "Books / Notes", colour: "Green", brand: "", description: "Spiral notebook with handwritten Data Structures notes and past papers.", location: "Main Library", campus: "Islamabad", date: daysAgo(7), reporterName: "Mahnoor Aslam", registrationNo: "FA23-BCS-090", phone: "0305-7788990", email: "mahnoor.aslam@example.com", status: "Open" },
    { id: "LF-F-1010", type: "Found", title: "Black umbrella", category: "Umbrella", colour: "Black", brand: "", description: "Foldable black umbrella found in the mosque entrance rack.", location: "Mosque", campus: "Islamabad", date: daysAgo(3), reporterName: "Admin Office", registrationNo: "STAFF-004", phone: "051-9247000", email: "admin@example.com", status: "Open" },
    { id: "LF-L-1011", type: "Lost", title: "Silver wrist watch", category: "Watch / Jewellery", colour: "Silver", brand: "Casio", description: "Casio silver watch removed during a cricket match at the sports ground.", location: "Sports Ground", campus: "Islamabad", date: daysAgo(8), reporterName: "Hamza Iqbal", registrationNo: "SP22-BME-033", phone: "0315-9900112", email: "hamza.iqbal@example.com", status: "Open" },
    { id: "LF-F-1012", type: "Found", title: "Red hoodie", category: "Clothing", colour: "Red", brand: "", description: "Red hoodie left on a chair in the cafeteria, size medium.", location: "Cafeteria", campus: "Lahore", date: daysAgo(2), reporterName: "Cafeteria Staff", registrationNo: "STAFF-017", phone: "0320-3344556", email: "cafeteria@example.com", status: "Open" }
  ];
  claims = [
    { id: "CLM-5001", itemId: "LF-F-1003", claimantName: "Zainab Tariq", registrationNo: "FA22-BCS-071", phone: "0309-8765432", email: "zainab.tariq@example.com", proof: "Lock screen shows a photo of Margalla Hills and the case has a small star sticker.", date: today(), status: "Pending" },
    { id: "CLM-5002", itemId: "LF-F-1008", claimantName: "Danish Ali", registrationNo: "SP23-BCS-005", phone: "0311-2233557", email: "danish.ali@example.com", proof: "Bottle has my initials D.A. scratched near the base.", date: daysAgo(5), status: "Approved" }
  ];
}

const isRecord = (r, fields) => r && typeof r === "object"
  && fields.every((f) => typeof r[f] === "string" && r[f].trim() !== "");
const validDateText = (t) => {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(t)) return false;
  const parsed = new Date(t + "T00:00:00Z");
  return !Number.isNaN(parsed.getTime()) && parsed.toISOString().slice(0, 10) === t;
};
const ITEM_STATUSES = ["Open", "Claim Pending", "Returned", "Closed"];
const ITEM_ID = /^LF-[LF]-\d+$/;
const CLAIM_ID = /^CLM-\d+$/;
const CLAIM_STATUSES = ["Pending", "Approved", "Rejected"];

/*
 * Validates saved records. Returns null only when there is no usable saved
 * store at all; a store the user intentionally emptied stays empty instead
 * of resurrecting the sample data. Optional text fields are normalised to
 * "" so damaged or older records can never crash matching or rendering,
 * and records with an unknown status are dropped.
 */
function parseSavedData(saved) {
  if (!saved || !Array.isArray(saved.items) || !Array.isArray(saved.claims)) return null;
  const seenItems = new Set();
  const cleanItems = saved.items
    .filter((i) => isRecord(i, ["id", "type", "title", "category",
      "location", "campus", "date", "reporterName", "status"])
      && (i.type === "Lost" || i.type === "Found") && ITEM_ID.test(i.id) && validDateText(i.date)
      && ITEM_STATUSES.includes(i.status)
      && !seenItems.has(i.id) && seenItems.add(i.id))
    .map((i) => ({ ...i,
      colour: typeof i.colour === "string" ? i.colour : "",
      brand: typeof i.brand === "string" ? i.brand : "",
      description: typeof i.description === "string" ? i.description : "",
      registrationNo: typeof i.registrationNo === "string" ? i.registrationNo : "",
      phone: typeof i.phone === "string" ? i.phone : "",
      email: typeof i.email === "string" ? i.email : "" }));
  const seenClaims = new Set();
  const cleanClaims = saved.claims
    .filter((c) => isRecord(c, ["id", "itemId", "claimantName",
      "registrationNo", "proof", "date", "status"]) && CLAIM_ID.test(c.id)
      && ITEM_ID.test(c.itemId) && validDateText(c.date)
      && CLAIM_STATUSES.includes(c.status)
      && !seenClaims.has(c.id) && seenClaims.add(c.id))
    .map((c) => ({ ...c,
      phone: typeof c.phone === "string" ? c.phone : "",
      email: typeof c.email === "string" ? c.email : "" }));
  return { items: cleanItems, claims: cleanClaims };
}

function loadData() {
  try {
    const parsed = parseSavedData(JSON.parse(localStorage.getItem(STORAGE_KEY)));
    if (parsed) {
      items = parsed.items;
      claims = parsed.claims;
      return;
    }
  } catch (e) { /* damaged storage: fall back to sample data */ }
  seedData();
  saveData();
}

function saveData() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify({ items, claims }));
    return true;
  } catch (e) {
    return false; // storage full or blocked: callers must warn, not lose records silently
  }
}

const SAVE_WARNING = "<p>Your change is shown on screen but could not be saved in this "
  + "browser (storage may be full or blocked), so it will be lost when the page reloads. "
  + "Free up browser storage or use a normal (non-private) window, then try again.</p>";

const findItem = (id) => items.find((i) => i.id === id) || null;
const findClaim = (id) => claims.find((c) => c.id === id) || null;

function nextItemId(type) {
  const prefix = type === "Lost" ? "LF-L-" : "LF-F-";
  let highest = 1000;
  for (const item of items) {
    if (item.id.startsWith(prefix)) highest = Math.max(highest, parseInt(item.id.slice(prefix.length), 10) || 1000);
  }
  return prefix + (highest + 1);
}

function nextClaimId() {
  let highest = 5000;
  for (const claim of claims) highest = Math.max(highest, parseInt(claim.id.slice(4), 10) || 5000);
  return "CLM-" + (highest + 1);
}

/* -------------------------------------------------------------- validation */

const validPhone = (phone) => {
  const text = String(phone).trim();
  if (!/^[+0-9][0-9\s()\-]*$/.test(text)) return false; // digits and separators only
  let digits = text.replace(/\D/g, "");
  if (digits.startsWith("92") && digits.length === 12) digits = "0" + digits.slice(2);
  // Mobiles are 11 digits (03xx...); a 10-digit number starting 03 is a
  // mobile missing a digit, not a landline.
  return (digits.length === 11 && digits.startsWith("03"))
    || (digits.length === 10 && digits.startsWith("0") && !digits.startsWith("03"));
};
const validEmail = (email) =>
  /^[A-Za-z0-9_%+-]+(\.[A-Za-z0-9_%+-]+)*@[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?(\.[A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?)*\.[A-Za-z]{2,}$/
    .test(String(email).trim());
const validRegNo = (reg) => /^[A-Z]{2}[0-9]{2}-[A-Z]{2,4}-[0-9]{3}$/i.test(String(reg).trim())
  || /^STAFF-[0-9]{3}$/i.test(String(reg).trim());

function validatePerson(data) {
  if (!data.name.trim()) return "Please enter your full name.";
  if (!validRegNo(data.registrationNo)) return "Please enter a valid registration number, for example SP22-BCS-041.";
  if (!validPhone(data.phone)) return "Please enter a valid Pakistani mobile number, for example 0300-1234567.";
  if (!validEmail(data.email)) return "Please enter a valid email address.";
  return null;
}

/* ----------------------------------------------------------- smart matching */

function meaningfulWords(text) {
  const stop = new Set(["the", "and", "with", "near", "from", "this", "that", "have", "has", "was", "for", "item", "lost", "found"]);
  return new Set(text.toLowerCase().replace(/[^a-z0-9 ]/g, " ").split(/\s+/)
    .filter((w) => w.length >= 3 && !stop.has(w)));
}

function findMatches(source) {
  if (source.status === "Returned" || source.status === "Closed") return [];
  const sourceWords = meaningfulWords(source.title + " " + source.description + " " + (source.brand || ""));
  const matches = [];
  for (const candidate of items) {
    if (candidate.id === source.id || candidate.type === source.type
        || candidate.status === "Returned" || candidate.status === "Closed") continue;
    const lostDate = source.type === "Lost" ? source.date : candidate.date;
    const foundDate = source.type === "Found" ? source.date : candidate.date;
    if (foundDate < lostDate) continue; // cannot be found before it was lost
    let score = 0;
    const reasons = [];
    if (candidate.category === source.category) { score += 30; reasons.push("same category"); }
    const candidateWords = meaningfulWords(candidate.title + " " + (candidate.description || "") + " " + (candidate.brand || ""));
    let shared = 0;
    for (const word of sourceWords) if (candidateWords.has(word)) shared++;
    if (shared > 0) { score += Math.min(30, shared * 10); reasons.push(shared + " matching word" + (shared === 1 ? "" : "s")); }
    const sameColour = Boolean(source.colour && source.colour.trim()
      && (candidate.colour || "").trim().toLowerCase() === source.colour.trim().toLowerCase());
    if (sameColour) { score += 15; reasons.push("same colour"); }
    const sameLocation = candidate.location === source.location;
    if (sameLocation) { score += 15; reasons.push("same location"); }
    if (candidate.campus === source.campus) { score += 5; reasons.push("same campus"); }
    const daysApart = Math.abs((new Date(source.date) - new Date(candidate.date)) / 86400000);
    if (daysApart <= 7) { score += 5; reasons.push("dates are close"); }
    // Category + campus alone reaches 35 with nothing actually in common,
    // so a suggestion needs a substantive signal: shared words, the same
    // colour, or the same location.
    if (score >= 35 && (shared > 0 || sameColour || sameLocation)) {
      matches.push({ item: candidate, score: Math.min(score, 100), reasons });
    }
  }
  return matches.sort((a, b) => b.score - a.score);
}

/* ---------------------------------------------------------------- rendering */

function fillSelect(select, values, withAll) {
  select.innerHTML = (withAll ? "<option>All</option>" : "")
    + values.map((v) => `<option>${esc(v)}</option>`).join("");
}

/*
 * Search must only index what the current role may see. Reporter name and
 * registration number, and claimant registration, phone, email and proof,
 * are administrator-only: indexing them for students would let anyone probe
 * hidden contact details one search at a time.
 */
function itemSearchText(item, isAdmin) {
  const fields = [item.id, item.type, item.title, item.category, item.colour, item.brand,
    item.description, item.location, item.campus, item.status];
  if (isAdmin) fields.push(item.reporterName, item.registrationNo);
  return fields.join(" ").toLowerCase();
}

function claimSearchText(claim, isAdmin) {
  const fields = [claim.id, claim.itemId, claim.claimantName, claim.status];
  if (isAdmin) fields.push(claim.registrationNo, claim.phone, claim.email);
  return fields.join(" ").toLowerCase();
}

/*
 * Multi-word search: every word must appear somewhere in the record, in any
 * order ("wallet library" finds the wallet handed in at the library). The
 * text searched is still the role-aware text above, so private fields stay
 * unfindable for students even word by word.
 */
function searchMatches(text, needle) {
  const words = String(needle || "").toLowerCase().split(/\s+/).filter(Boolean);
  return words.every((word) => text.includes(word));
}

function visibleItems() {
  const needle = $("itemSearch").value.trim().toLowerCase();
  return items.filter((item) => {
    const text = itemSearchText(item, role === "Administrator");
    return searchMatches(text, needle)
      && ($("typeFilter").value === "All" || item.type === $("typeFilter").value)
      && ($("statusFilter").value === "All" || item.status === $("statusFilter").value)
      && ($("categoryFilter").value === "All" || item.category === $("categoryFilter").value)
      && ($("campusFilter").value === "All" || item.campus === $("campusFilter").value);
  }).sort((a, b) => b.date.localeCompare(a.date));
}

function visibleClaims() {
  const needle = $("claimSearch").value.trim().toLowerCase();
  return claims.filter((claim) => {
    const text = claimSearchText(claim, role === "Administrator");
    return searchMatches(text, needle)
      && ($("claimStatusFilter").value === "All" || claim.status === $("claimStatusFilter").value);
  }).sort((a, b) => b.date.localeCompare(a.date));
}

function renderStats() {
  const found = items.filter((i) => i.type === "Found");
  const returnedFound = found.filter((i) => i.status === "Returned").length;
  const stats = [
    ["TOTAL REPORTS", items.length, "var(--purple)"],
    ["LOST ITEMS", items.filter((i) => i.type === "Lost").length, "var(--red)"],
    ["FOUND ITEMS", found.length, "var(--blue)"],
    ["RETURNED", items.filter((i) => i.status === "Returned").length, "var(--green)"],
    ["PENDING CLAIMS", claims.filter((c) => c.status === "Pending").length, "var(--amber)"],
    ["RECOVERY RATE", (found.length ? Math.round(returnedFound * 100 / found.length) : 0) + "%", "var(--purple)"]
  ];
  $("stats").innerHTML = stats.map(([caption, value]) =>
    `<div class="stat">
       <div class="caption">${caption}</div>
       <div class="value">${value}</div>
     </div>`).join("");
}

function renderRecent() {
  const recent = [...items].sort((a, b) => b.date.localeCompare(a.date)).slice(0, 8);
  $("recentTable").innerHTML =
    "<thead><tr><th>ID</th><th>Type</th><th>Item</th><th>Location</th><th>Campus</th><th>Date</th><th>Status</th></tr></thead><tbody>"
    + recent.map((i) => `<tr data-item="${esc(i.id)}" tabindex="0" aria-label="View report ${esc(i.id)}: ${esc(i.title)}"><td data-label="ID">${esc(i.id)}</td><td data-label="Type">${pill(i.type)}</td><td data-label="Item">${esc(i.title)}</td>
        <td data-label="Location">${esc(i.location)}</td><td data-label="Campus">${esc(i.campus)}</td><td data-label="Date">${esc(i.date)}</td><td data-label="Status">${pill(i.status)}</td></tr>`).join("")
    + "</tbody>";
}

function renderCategories() {
  const counts = {};
  for (const item of items) counts[item.category] = (counts[item.category] || 0) + 1;
  const max = Math.max(1, ...Object.values(counts));
  $("categoryBars").innerHTML = CATEGORIES.filter((c) => counts[c]).map((c) =>
    `<div class="bar-row"><span>${esc(c)}</span>
       <span class="bar-track"><span class="bar-fill" style="display:block;width:${Math.max(8, 100 * counts[c] / max)}%"></span></span>
       <b>${counts[c]}</b></div>`).join("") || "<p class='muted'>No reports yet.</p>";
}

function renderItems() {
  const rows = visibleItems();
  $("itemTable").innerHTML =
    "<thead><tr><th>ID</th><th>Type</th><th>Item</th><th>Category</th><th>Location</th><th>Campus</th><th>Date</th><th>Status</th></tr></thead><tbody>"
    + (rows.length ? rows.map((i) =>
        `<tr data-item="${esc(i.id)}" tabindex="0" aria-label="View report ${esc(i.id)}: ${esc(i.title)}" class="${i.id === selectedItemId ? "selected" : ""}">
           <td data-label="ID">${esc(i.id)}</td><td data-label="Type">${pill(i.type)}</td><td data-label="Item">${esc(i.title)}</td><td data-label="Category">${esc(i.category)}</td>
           <td data-label="Location">${esc(i.location)}</td><td data-label="Campus">${esc(i.campus)}</td><td data-label="Date">${esc(i.date)}</td><td data-label="Status">${pill(i.status)}</td></tr>`).join("")
      : "<tr class='empty-row'><td colspan='8'>No reports match your search.</td></tr>")
    + "</tbody>";
  renderItemDetail();
}

function renderItemDetail() {
  const item = findItem(selectedItemId);
  if (!item) {
    $("itemDetail").innerHTML = "<h2>Item details</h2><p class='muted'>Select a report from the table to see full details, contact information and possible matches.</p>";
    return;
  }
  const matches = findMatches(item);
  $("itemDetail").innerHTML =
    `<h2>${esc(item.title)}</h2>
     <p>${esc(item.id)} &bull; ${pill(item.type)} &bull; ${pill(item.status)}</p>
     <p>Category&nbsp;&nbsp;${esc(item.category)}<br>
        Colour&nbsp;&nbsp;${esc(item.colour || "-")}<br>
        Brand&nbsp;&nbsp;${esc(item.brand || "-")}<br>
        Location&nbsp;&nbsp;${esc(item.location)}<br>
        Campus&nbsp;&nbsp;${esc(item.campus)}<br>
        Date&nbsp;&nbsp;${esc(item.date)}</p>
     <p><b>Description</b><br>${esc(item.description)}</p>
     ${role === "Administrator"
        ? `<p><b>Reported by</b><br>${esc(item.reporterName)} (${esc(item.registrationNo)})<br>${esc(item.phone)}<br>${esc(item.email)}</p>`
        : "<p><b>Reported by</b><br>Contact details are visible to the administrator only.</p>"}
     <p>${matches.length
        ? `Smart matches: ${matches.length} possible. Best is ${esc(matches[0].item.id)} (${matches[0].score}%).`
        : "Smart matches: none yet."}</p>`;
}

function renderClaims() {
  const rows = visibleClaims();
  $("claimTable").innerHTML =
    "<thead><tr><th>Claim ID</th><th>Item ID</th><th>Item</th><th>Claimant</th><th>Registration No.</th><th>Date</th><th>Status</th></tr></thead><tbody>"
    + (rows.length ? rows.map((c) => {
        const item = findItem(c.itemId);
        return `<tr data-claim="${esc(c.id)}" tabindex="0" aria-label="View claim ${esc(c.id)}" class="${c.id === selectedClaimId ? "selected" : ""}">
          <td data-label="Claim ID">${esc(c.id)}</td><td data-label="Item ID">${esc(c.itemId)}</td><td data-label="Item">${esc(item ? item.title : "(deleted item)")}</td>
          <td data-label="Claimant">${esc(c.claimantName)}</td><td data-label="Registration">${role === "Administrator" ? esc(c.registrationNo) : "Admin only"}</td><td data-label="Date">${esc(c.date)}</td><td data-label="Status">${pill(c.status)}</td></tr>`;
      }).join("")
      : "<tr class='empty-row'><td colspan='7'>No claims match your search.</td></tr>")
    + "</tbody>";
  renderClaimDetail();
}

function renderClaimDetail() {
  const claim = findClaim(selectedClaimId);
  if (!claim) {
    $("claimDetail").innerHTML = "<h2>Claim and proof of ownership</h2><p class='muted'>Select a claim to read the claimant's proof of ownership. The administrator compares the proof with the real item before approving.</p>";
    return;
  }
  const item = findItem(claim.itemId);
  $("claimDetail").innerHTML =
    `<h2>Claim ${esc(claim.id)}</h2>
     <p>${pill(claim.status)}</p>
     <p>Item&nbsp;&nbsp;${esc(claim.itemId)}${item ? " - " + esc(item.title) : ""}<br>
        ${item ? "Item status&nbsp;&nbsp;" + pill(item.status) + "<br>" : ""}
        Claimant&nbsp;&nbsp;${esc(claim.claimantName)}<br>
        Claim date&nbsp;&nbsp;${esc(claim.date)}</p>
     ${role === "Administrator"
        ? `<p>Registration&nbsp;&nbsp;${esc(claim.registrationNo)}<br>
        Phone&nbsp;&nbsp;${esc(claim.phone)}<br>
        Email&nbsp;&nbsp;${esc(claim.email)}</p>
     <p><b>Proof of ownership</b><br>${esc(claim.proof)}</p>`
        : "<p><b>Proof of ownership</b><br>Visible to the administrator only, so no one can copy another claimant's proof.</p>"}`;
}

function buildReport() {
  const found = items.filter((i) => i.type === "Found");
  const returnedFound = found.filter((i) => i.status === "Returned").length;
  const count = (type, status) => items.filter((i) =>
    (!type || i.type === type) && (!status || i.status === status)).length;
  let report = "COMSATS University Islamabad\n"
    + "Lost and Found Management System - Summary Report\n"
    + "Generated: " + today() + "\n\n"
    + "Total reports        : " + items.length + "\n"
    + "Lost reports         : " + count("Lost") + "\n"
    + "Found reports        : " + count("Found") + "\n"
    + "Still open           : " + count(null, "Open") + "\n"
    + "Claim pending        : " + count(null, "Claim Pending") + "\n"
    + "Returned to owners   : " + count(null, "Returned") + "\n"
    + "Recovery rate        : " + (found.length ? Math.round(returnedFound * 100 / found.length) : 0) + "% of found items\n"
    + "Claims filed         : " + claims.length + "\n"
    + "Claims pending       : " + claims.filter((c) => c.status === "Pending").length + "\n"
    + "Claims approved      : " + claims.filter((c) => c.status === "Approved").length + "\n\n"
    + "Reports by category\n-------------------\n";
  for (const category of CATEGORIES) {
    const n = items.filter((i) => i.category === category).length;
    if (n) report += category.padEnd(28) + " " + n + "\n";
  }
  return report;
}

function renderAll() {
  renderStats();
  renderRecent();
  renderCategories();
  renderItems();
  renderClaims();
  $("reportText").textContent = buildReport();
}

/* ------------------------------------------------------------------ actions */

function showMessage(title, html) {
  $("messageTitle").textContent = title;
  $("messageBody").innerHTML = html;
  $("messageModal").hidden = false;
  const ok = $("messageModal").querySelector(".modal-actions .btn");
  if (ok) ok.focus();
}

function openItemForm(type, editing) {
  reportType = type;
  editingItemId = editing ? editing.id : null;
  $("itemFormTitle").textContent = editing ? "Edit Report " + editing.id
    : (type === "Lost" ? "Report a Lost Item" : "Report a Found Item");
  $("locationLabel").textContent = type === "Lost" ? "Last seen at *" : "Found at *";
  $("itemFormSubmit").textContent = editing ? "Save Changes" : "Submit Report";
  $("itemFormError").hidden = true;
  const form = $("itemForm");
  form.reset();
  form.date.value = editing ? editing.date : today();
  form.date.max = today();
  if (editing) {
    for (const field of ["title", "category", "colour", "brand", "description", "location",
      "campus", "reporterName", "registrationNo", "phone", "email"]) {
      form[field].value = editing[field] || "";
    }
  }
  $("itemModal").hidden = false;
  form.title.focus();
}

function submitItemForm(event) {
  event.preventDefault();
  const form = event.target;
  const data = Object.fromEntries(new FormData(form).entries());
  const problem = !data.title.trim() ? "Please enter the item title."
    : !data.description.trim() ? "Please describe the item so it can be recognised."
    : (!validDateText(data.date || "") || data.date > today()) ? "Please enter a valid date. Future dates are not allowed."
    : validatePerson({ name: data.reporterName, registrationNo: data.registrationNo, phone: data.phone, email: data.email });
  if (problem) {
    $("itemFormError").textContent = problem;
    $("itemFormError").hidden = false;
    return;
  }
  data.title = data.title.trim();
  data.description = data.description.trim();
  data.registrationNo = data.registrationNo.trim().toUpperCase();
  data.email = data.email.trim().toLowerCase();

  let saved;
  if (editingItemId) {
    saved = findItem(editingItemId);
    Object.assign(saved, data);
  } else {
    saved = { id: nextItemId(reportType), type: reportType, status: "Open", ...data };
    items.unshift(saved);
  }
  const savedOk = saveData();
  $("itemModal").hidden = true;
  selectedItemId = saved.id;
  switchTab("items");
  renderAll();

  if (!savedOk) {
    showMessage("Could not save", SAVE_WARNING);
  } else if (!editingItemId) {
    const matches = findMatches(saved);
    showMessage("Report saved",
      `<p>Report <b>${esc(saved.id)}</b> has been saved.</p>`
      + (matches.length
        ? `<p>Good news: ${matches.length} possible match(es) already exist.<br>
           Best match: <b>${esc(matches[0].item.id)} - ${esc(matches[0].item.title)}</b> (${matches[0].score}% match).</p>`
        : "<p>No matches yet. New reports are checked automatically.</p>"));
  }
  editingItemId = null;
}

function openClaimForm() {
  const item = findItem(selectedItemId);
  if (!item) return showMessage("Lost and Found Desk", "<p>Please select an item first.</p>");
  if (item.type !== "Found") {
    return showMessage("Lost and Found Desk",
      "<p>Claims are filed on found items. Select a found item, or use <b>Find Smart Matches</b> on your lost report.</p>");
  }
  if (item.status === "Returned" || item.status === "Closed") {
    return showMessage("Lost and Found Desk", `<p>This item is already ${item.status.toLowerCase()} and cannot be claimed.</p>`);
  }
  claimItemId = item.id;
  $("claimTitle").textContent = "Claim: " + item.title;
  $("claimSub").textContent = `${item.id} • ${item.category} • ${item.location}, ${item.campus} Campus`;
  $("claimForm").reset();
  $("claimFormError").hidden = true;
  $("claimModal").hidden = false;
  $("claimForm").claimantName.focus();
}

function submitClaimForm(event) {
  event.preventDefault();
  const data = Object.fromEntries(new FormData(event.target).entries());
  const problem = validatePerson({ name: data.claimantName, registrationNo: data.registrationNo, phone: data.phone, email: data.email })
    || (!data.proof.trim() ? "Please describe a private detail that proves the item is yours." : null);
  if (problem) {
    $("claimFormError").textContent = problem;
    $("claimFormError").hidden = false;
    return;
  }
  const claimItem = findItem(claimItemId);
  if (!claimItem || claimItem.type !== "Found"
      || claimItem.status === "Returned" || claimItem.status === "Closed") {
    $("claimFormError").textContent = "This item is no longer available to claim. Please close this form and choose another found item.";
    $("claimFormError").hidden = false;
    return;
  }
  const regNo = data.registrationNo.trim().toUpperCase();
  if (claims.some((c) => c.itemId === claimItemId && c.status === "Pending"
      && c.registrationNo.toUpperCase() === regNo)) {
    $("claimFormError").textContent = "You already have a pending claim on this item. The desk will contact you after verification.";
    $("claimFormError").hidden = false;
    return;
  }
  const claim = {
    id: nextClaimId(), itemId: claimItemId, claimantName: data.claimantName.trim(),
    registrationNo: regNo, phone: data.phone.trim(),
    email: data.email.trim().toLowerCase(), proof: data.proof.trim(), date: today(), status: "Pending"
  };
  claims.unshift(claim);
  const item = findItem(claimItemId);
  if (item && item.status === "Open") item.status = "Claim Pending";
  const savedOk = saveData();
  $("claimModal").hidden = true;
  selectedClaimId = claim.id;
  switchTab("claims");
  renderAll();
  if (!savedOk) {
    showMessage("Could not save", SAVE_WARNING);
  } else {
    showMessage("Claim submitted",
      `<p>Claim <b>${esc(claim.id)}</b> has been submitted.<br>The lost and found desk will verify your proof and contact you.</p>`);
  }
}

function showMatches() {
  const item = findItem(selectedItemId);
  if (!item) return showMessage("Smart matches", "<p>Please select an item first.</p>");
  const matches = findMatches(item);
  if (!matches.length) {
    return showMessage("Smart matches",
      `<p>No strong matches found yet for ${esc(item.id)}.<br>New reports are checked automatically, so please check again later.</p>`);
  }
  showMessage("Smart matches",
    `<p>Possible matches for <b>${esc(item.id)} - ${esc(item.title)}</b></p>`
    + matches.map((m) => `<div class="match">
        <span class="score">${m.score}%</span> <b>${esc(m.item.id)} - ${esc(m.item.title)}</b><br>
        ${esc(m.item.location)}, ${esc(m.item.campus)} Campus &bull; ${esc(m.item.date)} &bull; ${pill(m.item.status)}<br>
        <span class="why">Why: ${esc(m.reasons.join(", "))}</span></div>`).join(""));
}

/*
 * Pure state transitions, shared by the click handlers and the tests.
 * Returning or closing an item settles its pending claims (they can no
 * longer be handed the item), and approving a claim on an item that is
 * already returned or closed is refused, so one item is never given twice.
 */
function applyItemStatus(item, status, allClaims) {
  item.status = status;
  if (status === "Returned" || status === "Closed") {
    for (const claim of allClaims) {
      if (claim.itemId === item.id && claim.status === "Pending") claim.status = "Rejected";
    }
  }
}

function decideClaimState(claim, item, approved, allClaims) {
  if (claim.status !== "Pending") return null;
  // Approving hands the item over, so the item must still exist and must
  // not already be returned or closed (one item is never given twice).
  if (approved && (!item || item.status === "Returned" || item.status === "Closed")) return null;
  claim.status = approved ? "Approved" : "Rejected";
  if (item) {
    if (approved) {
      item.status = "Returned";
      for (const other of allClaims) {
        if (other.id !== claim.id && other.itemId === item.id && other.status === "Pending") {
          other.status = "Rejected";
        }
      }
    } else if (item.status === "Claim Pending"
        && !allClaims.some((c) => c.itemId === item.id && c.status === "Pending")) {
      item.status = "Open";
    }
  }
  return claim.status;
}

function adminChangeStatus(status) {
  if (role !== "Administrator") return showMessage("Lost and Found Desk", "<p>Only the administrator can change report status.</p>");
  const item = findItem(selectedItemId);
  if (!item) return showMessage("Lost and Found Desk", "<p>Please select an item first.</p>");
  const pending = claims.filter((c) => c.itemId === item.id && c.status === "Pending").length;
  const note = pending ? ` Its ${pending} pending claim(s) will be rejected.` : "";
  if (confirm(`Mark ${item.id} - ${item.title} as ${status.toLowerCase()}?${note}`)) {
    applyItemStatus(item, status, claims);
    const savedOk = saveData();
    renderAll();
    if (!savedOk) showMessage("Could not save", SAVE_WARNING);
  }
}

function deleteSelected() {
  if (role !== "Administrator") return showMessage("Lost and Found Desk", "<p>Only the administrator can delete reports.</p>");
  const item = findItem(selectedItemId);
  if (!item) return showMessage("Lost and Found Desk", "<p>Please select an item first.</p>");
  if (confirm(`Delete report ${item.id} - ${item.title} and its claims? This cannot be undone.`)) {
    items = items.filter((i) => i.id !== item.id);
    claims = claims.filter((c) => c.itemId !== item.id);
    selectedItemId = null;
    const savedOk = saveData();
    renderAll();
    if (!savedOk) showMessage("Could not save", SAVE_WARNING);
  }
}

function decideClaim(approved) {
  if (role !== "Administrator") return showMessage("Lost and Found Desk", "<p>Only the administrator can decide claims.</p>");
  const claim = findClaim(selectedClaimId);
  if (!claim) return showMessage("Lost and Found Desk", "<p>Please select a claim first.</p>");
  if (claim.status !== "Pending") {
    return showMessage("Lost and Found Desk", `<p>This claim has already been ${claim.status.toLowerCase()}.</p>`);
  }
  const item = findItem(claim.itemId);
  if (approved && !item) {
    return showMessage("Lost and Found Desk",
      "<p>The item for this claim no longer exists, so there is nothing to hand over. Reject the claim to close it.</p>");
  }
  if (approved && item && (item.status === "Returned" || item.status === "Closed")) {
    return showMessage("Lost and Found Desk",
      `<p>This item is already ${item.status.toLowerCase()}, so the claim cannot be approved. Reject it to close the claim.</p>`);
  }
  const question = approved
    ? `Approve claim ${claim.id} and hand "${item ? item.title : claim.itemId}" to ${claim.claimantName}?`
    : `Reject claim ${claim.id} by ${claim.claimantName}?`;
  if (!confirm(question)) return;

  decideClaimState(claim, item, approved, claims);
  const savedOk = saveData();
  renderAll();
  if (!savedOk) showMessage("Could not save", SAVE_WARNING);
}

/* ------------------------------------------------------------------- export */

const csvCell = (value) => {
  let text = String(value ?? "").replace(/\s+/g, " ").trim();
  if (/^[=+\-@]/.test(text)) text = "'" + text; // stop spreadsheet formula injection
  return /[",]/.test(text) ? '"' + text.replace(/"/g, '""') + '"' : text;
};

function download(filename, content, type) {
  const url = URL.createObjectURL(new Blob([content], { type }));
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  document.body.appendChild(link); // Firefox ignores clicks on detached links
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

/*
 * Claims register for the desk: claimant contact details and proof are
 * administrator-only, so this returns null for students instead of a file.
 * Cells go through csvCell, so a formula-shaped name or proof cannot run
 * when the register is opened in a spreadsheet.
 */
function claimsCsv(rows, isAdmin) {
  if (!isAdmin) return null;
  const header = "ClaimID,ItemID,ItemTitle,Claimant,RegistrationNo,Phone,Email,Proof,Date,Status";
  const lines = rows.map((c) => {
    const item = findItem(c.itemId);
    return [c.id, c.itemId, item ? item.title : "(deleted item)", c.claimantName,
      c.registrationNo, c.phone, c.email, c.proof, c.date, c.status].map(csvCell).join(",");
  });
  return [header, ...lines].join("\n");
}

function exportClaimsCsv() {
  const csv = claimsCsv(visibleClaims(), role === "Administrator");
  if (csv === null) {
    return showMessage("Lost and Found Desk",
      "<p>Only the administrator can export claims with contact details and proof.</p>");
  }
  download("lost-and-found-claims.csv", csv, "text/csv");
}

function exportCsv(rows) {
  if (role !== "Administrator") return showMessage("Lost and Found Desk", "<p>Only the administrator can export reports with contact details.</p>");
  const header = "ID,Type,Title,Category,Colour,Brand,Description,Location,Campus,Date,Reporter,RegistrationNo,Phone,Email,Status";
  const lines = rows.map((i) => [i.id, i.type, i.title, i.category, i.colour, i.brand, i.description,
    i.location, i.campus, i.date, i.reporterName, i.registrationNo, i.phone, i.email, i.status]
    .map(csvCell).join(","));
  download("lost-and-found-items.csv", [header, ...lines].join("\n"), "text/csv");
}

/* --------------------------------------------------------------------- tabs */

function switchTab(name) {
  document.querySelectorAll(".tab").forEach((t) => { const on = t.dataset.tab === name; t.classList.toggle("active", on); t.setAttribute("aria-selected", String(on)); });
  document.querySelectorAll(".page").forEach((p) => p.classList.toggle("active", p.id === "tab-" + name));
}

function setRole(newRole) {
  role = newRole;
  $("roleBadge").textContent = role;
  $("footerRole").textContent = "Signed in as " + role;
  const isAdmin = role === "Administrator";
  document.querySelectorAll(".admin-only").forEach((b) => { b.disabled = !isAdmin; });
  $("adminNote").hidden = isAdmin;
  $("claimAdminNote").hidden = isAdmin;
  $("loginOverlay").hidden = true;
  renderAll();
}

/* -------------------------------------------------------------------- wiring */

function init() {
  loadData();
  fillSelect($("categoryFilter"), CATEGORIES, true);
  fillSelect($("campusFilter"), CAMPUSES, true);
  fillSelect($("formCategory"), CATEGORIES, false);
  fillSelect($("formLocation"), LOCATIONS, false);
  fillSelect($("formCampus"), CAMPUSES, false);
  renderAll();

  $("studentLogin").addEventListener("click", () => setRole("Student"));
  $("adminLogin").addEventListener("click", () => {
    if ($("loginUser").value.trim() === "admin" && $("loginPass").value === "admin123") {
      setRole("Administrator");
    } else {
      $("loginError").hidden = false;
    }
  });
  $("loginPass").addEventListener("keydown", (e) => { if (e.key === "Enter") $("adminLogin").click(); });

  document.querySelectorAll(".tab").forEach((t) =>
    t.addEventListener("click", () => switchTab(t.dataset.tab)));
  document.querySelectorAll("[data-report]").forEach((b) =>
    b.addEventListener("click", () => openItemForm(b.dataset.report, null)));
  document.querySelectorAll("[data-close]").forEach((b) =>
    b.addEventListener("click", () => { $(b.dataset.close).hidden = true; }));

  for (const id of ["itemSearch", "typeFilter", "statusFilter", "categoryFilter", "campusFilter"]) {
    $(id).addEventListener("input", renderItems);
    $(id).addEventListener("change", renderItems);
  }
  for (const id of ["claimSearch", "claimStatusFilter"]) {
    $(id).addEventListener("input", renderClaims);
    $(id).addEventListener("change", renderClaims);
  }

  $("itemTable").addEventListener("click", (e) => {
    const row = e.target.closest("tr[data-item]");
    if (row) { selectedItemId = row.dataset.item; renderItems(); }
  });
  $("recentTable").addEventListener("click", (e) => {
    const row = e.target.closest("tr[data-item]");
    if (row) { selectedItemId = row.dataset.item; switchTab("items"); renderItems(); }
  });
  $("claimTable").addEventListener("click", (e) => {
    const row = e.target.closest("tr[data-claim]");
    if (row) { selectedClaimId = row.dataset.claim; renderClaims(); }
  });
  for (const tableId of ["itemTable", "recentTable", "claimTable"]) {
    $(tableId).addEventListener("keydown", (e) => {
      if (e.key !== "Enter" && e.key !== " ") return;
      const row = e.target.closest("tr[data-item], tr[data-claim]");
      if (row) { e.preventDefault(); row.click(); }
    });
  }

  $("itemForm").addEventListener("submit", submitItemForm);
  $("claimForm").addEventListener("submit", submitClaimForm);
  $("claimBtn").addEventListener("click", openClaimForm);
  $("matchBtn").addEventListener("click", showMatches);
  $("editBtn").addEventListener("click", () => {
    if (role !== "Administrator") return showMessage("Lost and Found Desk", "<p>Only the administrator can edit reports.</p>");
    const item = findItem(selectedItemId);
    if (item) openItemForm(item.type, item);
    else showMessage("Lost and Found Desk", "<p>Please select an item first.</p>");
  });
  $("returnBtn").addEventListener("click", () => adminChangeStatus("Returned"));
  $("closeBtn").addEventListener("click", () => adminChangeStatus("Closed"));
  $("deleteBtn").addEventListener("click", deleteSelected);
  $("exportBtn").addEventListener("click", () => exportCsv(visibleItems()));
  $("exportClaimsBtn").addEventListener("click", exportClaimsCsv);
  $("approveBtn").addEventListener("click", () => decideClaim(true));
  $("rejectBtn").addEventListener("click", () => decideClaim(false));
  $("refreshReportBtn").addEventListener("click", renderAll);
  $("saveReportBtn").addEventListener("click", () =>
    download("lost-and-found-report.txt", buildReport(), "text/plain"));
  $("exportAllBtn").addEventListener("click", () => exportCsv(items));
  $("resetDataBtn").addEventListener("click", () => {
    if (role !== "Administrator") return showMessage("Lost and Found Desk", "<p>Only the administrator can reset the data.</p>");
    if (confirm("Reset everything back to the sample data? Your saved reports in this browser will be removed.")) {
      seedData();
      selectedItemId = null;
      selectedClaimId = null;
      const savedOk = saveData();
      renderAll();
      if (!savedOk) showMessage("Could not save", SAVE_WARNING);
    }
  });
}

document.addEventListener("keydown", (e) => {
  if (e.key === "Escape") {
    for (const id of ["itemModal", "claimModal", "messageModal"]) $(id).hidden = true;
  }
});
document.addEventListener("DOMContentLoaded", init);
if (typeof module !== "undefined" && module.exports) {
  module.exports = { validPhone, validEmail, validRegNo, csvCell, meaningfulWords,
    findMatches, today, localDate, validDateText, parseSavedData,
    itemSearchText, claimSearchText, searchMatches, pill, saveData,
    applyItemStatus, decideClaimState, claimsCsv,
    _setData: (i, c) => { items = i; claims = c; } };
}

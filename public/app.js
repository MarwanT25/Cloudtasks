import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signOut
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  getDatabase,
  ref,
  onValue,
  remove
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-database.js";
import { loadFirebaseConfig } from "./firebase-config.js";

const LINKS_NODE = "links";

const statusEl = document.getElementById("connection-status");
const statusTextEl = document.getElementById("connection-text");
const countEl = document.getElementById("links-count");
const projectTagEl = document.getElementById("project-tag");
const dbUrlLabelEl = document.getElementById("db-url-label");
const searchInputEl = document.getElementById("search-input");
const errorBannerEl = document.getElementById("error-banner");
const loadingStateEl = document.getElementById("loading-state");
const emptyStateEl = document.getElementById("empty-state");
const noMatchStateEl = document.getElementById("no-match-state");
const tableContainerEl = document.getElementById("table-container");
const tbodyEl = document.getElementById("links-tbody");
const toastEl = document.getElementById("toast");
const authToggleBtn = document.getElementById("auth-toggle-btn");
const authUserPill = document.getElementById("auth-user-pill");
const authUserEmail = document.getElementById("auth-user-email");
const authSignoutBtn = document.getElementById("auth-signout-btn");
const authPanel = document.getElementById("auth-panel");
const authForm = document.getElementById("auth-form");
const authEmailInput = document.getElementById("auth-email");
const authPasswordInput = document.getElementById("auth-password");
const authSubmitBtn = document.getElementById("auth-submit-btn");
const authCancelBtn = document.getElementById("auth-cancel-btn");
const authErrorEl = document.getElementById("auth-error");

let auth = null;
let db = null;
let allRecords = [];
let toastTimer = null;
let unsubscribeLinks = null;

function setStatus(state, label) {
  statusEl.className = `status-pill status-${state}`;
  statusTextEl.textContent = label;
}

function showError(message) {
  if (!message) {
    errorBannerEl.hidden = true;
    errorBannerEl.textContent = "";
    return;
  }
  errorBannerEl.textContent = message;
  errorBannerEl.hidden = false;
}

function showToast(message, isError = false) {
  clearTimeout(toastTimer);
  toastEl.textContent = message;
  toastEl.className = isError ? "toast toast-error" : "toast";
  toastEl.hidden = false;
  toastTimer = setTimeout(() => {
    toastEl.hidden = true;
  }, 3000);
}

function isSafeHttpUrl(candidate) {
  if (typeof candidate !== "string" || !candidate.trim()) return false;
  try {
    const parsed = new URL(candidate.trim());
    return parsed.protocol === "http:" || parsed.protocol === "https:";
  } catch {
    return false;
  }
}

function extractFilenameFromUrl(rawUrl) {
  if (!isSafeHttpUrl(rawUrl)) return "";
  try {
    const parsed = new URL(rawUrl.trim());
    // Handle Firebase Storage download URLs: /v0/b/<bucket>/o/<encodedPath>
    const storageMatch = parsed.pathname.match(/\/o\/(.+)$/);
    if (storageMatch && storageMatch[1]) {
      const decodedPath = decodeURIComponent(storageMatch[1]);
      const parts = decodedPath.split("/").filter(Boolean);
      if (parts.length > 0) return parts[parts.length - 1];
    }

    const segments = parsed.pathname.split("/").filter(Boolean);
    if (segments.length > 0) {
      return decodeURIComponent(segments[segments.length - 1]);
    }
  } catch {
    // Ignore malformed URI encoding and fall back to record key.
  }
  return "";
}

function findFieldIgnoreCase(obj, candidates) {
  const keys = Object.keys(obj);
  for (const candidate of candidates) {
    const matchedKey = keys.find((k) => k.toLowerCase() === candidate.toLowerCase());
    if (matchedKey !== undefined) {
      const val = obj[matchedKey];
      if (val !== null && val !== undefined && String(val).trim() !== "") {
        return val;
      }
    }
  }
  return null;
}

function formatTimestamp(raw) {
  if (raw === null || raw === undefined) return "";
  if (typeof raw === "number") {
    const ms = raw < 1e12 ? raw * 1000 : raw;
    const date = new Date(ms);
    if (!Number.isNaN(date.getTime())) {
      return date.toLocaleString();
    }
  }
  if (typeof raw === "string") {
    const trimmed = raw.trim();
    if (/^\d{10,13}$/.test(trimmed)) {
      return formatTimestamp(Number(trimmed));
    }
    const parsed = Date.parse(trimmed);
    if (!Number.isNaN(parsed)) {
      return new Date(parsed).toLocaleString();
    }
    return trimmed;
  }
  return "";
}

/**
 * Normalizes any record stored under /links/<key>:
 * - Plain download URL string:  links/<key> = "https://..."
 * - Object with metadata:       links/<key> = { url/downloadUrl/link, name/fileName, type, timestamp }
 */
function parseLinkRecord(key, value) {
  let url = "";
  let name = "";
  let type = "";
  let timestamp = "";

  if (typeof value === "string") {
    url = value.trim();
  } else if (value && typeof value === "object") {
    const foundUrl = findFieldIgnoreCase(value, [
      "url",
      "downloadUrl",
      "link",
      "fileUrl",
      "downloadLink",
      "fileLink",
      "uri",
      "href",
      "src"
    ]);

    if (foundUrl !== null) {
      url = String(foundUrl).trim();
    } else {
      // Fallback: pick first HTTP(S) string property in the object.
      const stringValues = Object.values(value)
        .filter((v) => typeof v === "string")
        .map((v) => v.trim());
      url = stringValues.find((v) => isSafeHttpUrl(v)) || stringValues[0] || "";
    }

    const foundName = findFieldIgnoreCase(value, [
      "fileName",
      "filename",
      "name",
      "originalName",
      "title",
      "label"
    ]);
    if (foundName !== null) {
      name = String(foundName).trim();
    }

    const foundType = findFieldIgnoreCase(value, [
      "mimeType",
      "contentType",
      "fileType",
      "type"
    ]);
    if (foundType !== null) {
      type = String(foundType).trim();
    }

    const foundTime = findFieldIgnoreCase(value, [
      "uploadedAt",
      "createdAt",
      "timestamp",
      "date",
      "time"
    ]);
    timestamp = formatTimestamp(foundTime);
  } else if (value !== null && value !== undefined) {
    url = String(value);
  }

  if (!name) {
    name = extractFilenameFromUrl(url) || key;
  }

  return { key, name, url, type, timestamp };
}

async function handleDelete(record, buttonEl) {
  if (!db) return;

  buttonEl.disabled = true;
  buttonEl.textContent = "Deleting...";

  try {
    await remove(ref(db, `${LINKS_NODE}/${record.key}`));
    showToast(`Deleted "${record.name}" from database.`);
  } catch (err) {
    console.error("Failed to delete link record:", err);
    buttonEl.disabled = false;
    buttonEl.textContent = "Delete";
    const isPermissionDenied = /permission/i.test(err?.message || "");
    if (isPermissionDenied) {
      authPanel.hidden = false;
      showError(
        'Permission denied when deleting from "/links". Either sign in above with a CoCo Firebase account, or allow writes to "links" in Firebase Console -> Realtime Database -> Rules.'
      );
      showToast("Permission denied. Sign in or update RTDB rules.", true);
    } else {
      showToast(err?.message || "Failed to delete record.", true);
    }
  }
}

async function handleCopy(url, buttonEl) {
  try {
    await navigator.clipboard.writeText(url);
    const prev = buttonEl.textContent;
    buttonEl.textContent = "Copied";
    showToast("Download link copied to clipboard.");
    setTimeout(() => {
      buttonEl.textContent = prev;
    }, 1400);
  } catch {
    showToast("Could not copy link automatically.", true);
  }
}

function renderTable() {
  loadingStateEl.hidden = true;

  const query = searchInputEl.value.trim().toLowerCase();
  const total = allRecords.length;
  countEl.textContent = `${total} ${total === 1 ? "link" : "links"}`;

  if (total === 0) {
    tableContainerEl.hidden = true;
    noMatchStateEl.hidden = true;
    emptyStateEl.hidden = false;
    tbodyEl.replaceChildren();
    return;
  }

  const filtered = query
    ? allRecords.filter((rec) =>
        rec.name.toLowerCase().includes(query) ||
        rec.url.toLowerCase().includes(query) ||
        rec.key.toLowerCase().includes(query) ||
        rec.type.toLowerCase().includes(query)
      )
    : allRecords;

  emptyStateEl.hidden = true;

  if (filtered.length === 0) {
    tableContainerEl.hidden = true;
    noMatchStateEl.hidden = false;
    tbodyEl.replaceChildren();
    return;
  }

  noMatchStateEl.hidden = true;
  tableContainerEl.hidden = false;

  const fragment = document.createDocumentFragment();

  filtered.forEach((record, index) => {
    const tr = document.createElement("tr");
    tr.dataset.key = record.key;

    // Column 1: Index
    const tdIndex = document.createElement("td");
    tdIndex.className = "col-index";
    tdIndex.textContent = String(index + 1);

    // Column 2: File name + metadata chips
    const tdFile = document.createElement("td");
    tdFile.className = "col-file";

    const nameDiv = document.createElement("div");
    nameDiv.className = "file-name";
    nameDiv.textContent = record.name;
    tdFile.appendChild(nameDiv);

    const metaDiv = document.createElement("div");
    metaDiv.className = "file-meta";

    const keyChip = document.createElement("span");
    keyChip.className = "meta-chip";
    keyChip.title = `Database key: ${record.key}`;
    keyChip.textContent = `ID: ${record.key}`;
    metaDiv.appendChild(keyChip);

    if (record.type) {
      const typeChip = document.createElement("span");
      typeChip.className = "meta-chip";
      typeChip.title = record.type;
      typeChip.textContent = record.type;
      metaDiv.appendChild(typeChip);
    }

    if (record.timestamp) {
      const timeChip = document.createElement("span");
      timeChip.className = "meta-chip";
      timeChip.textContent = record.timestamp;
      metaDiv.appendChild(timeChip);
    }

    tdFile.appendChild(metaDiv);

    // Column 3: Download link + Copy button
    const tdLink = document.createElement("td");
    tdLink.className = "col-link";

    const linkCell = document.createElement("div");
    linkCell.className = "link-cell";

    if (isSafeHttpUrl(record.url)) {
      const anchor = document.createElement("a");
      anchor.className = "link-url";
      anchor.href = record.url;
      anchor.target = "_blank";
      anchor.rel = "noopener noreferrer";
      anchor.textContent = record.url;
      anchor.title = `Open or download: ${record.url}`;
      linkCell.appendChild(anchor);

      const copyBtn = document.createElement("button");
      copyBtn.type = "button";
      copyBtn.className = "btn-copy";
      copyBtn.textContent = "Copy";
      copyBtn.setAttribute("aria-label", `Copy download link for ${record.name}`);
      copyBtn.addEventListener("click", () => handleCopy(record.url, copyBtn));
      linkCell.appendChild(copyBtn);
    } else {
      const span = document.createElement("span");
      span.className = "link-plain";
      span.textContent = record.url || "(empty link)";
      linkCell.appendChild(span);
    }

    tdLink.appendChild(linkCell);

    // Column 4: Delete button
    const tdAction = document.createElement("td");
    tdAction.className = "col-action";

    const deleteBtn = document.createElement("button");
    deleteBtn.type = "button";
    deleteBtn.className = "btn-delete";
    deleteBtn.textContent = "Delete";
    deleteBtn.setAttribute("aria-label", `Delete record ${record.name} from database`);
    deleteBtn.addEventListener("click", () => handleDelete(record, deleteBtn));
    tdAction.appendChild(deleteBtn);

    tr.append(tdIndex, tdFile, tdLink, tdAction);
    fragment.appendChild(tr);
  });

  tbodyEl.replaceChildren(fragment);
}

function subscribeToLinks() {
  if (!db) return;
  if (unsubscribeLinks) {
    unsubscribeLinks();
    unsubscribeLinks = null;
  }

  const linksRef = ref(db, LINKS_NODE);
  unsubscribeLinks = onValue(
    linksRef,
    (snapshot) => {
      showError("");
      const records = [];
      snapshot.forEach((childSnapshot) => {
        records.push(parseLinkRecord(childSnapshot.key, childSnapshot.val()));
      });
      allRecords = records;
      renderTable();
    },
    (error) => {
      console.error("Error reading /links from Firebase Realtime Database:", error);
      loadingStateEl.hidden = true;
      setStatus("error", "Database Error");
      const isPermissionDenied = /permission/i.test(error?.message || "");
      if (isPermissionDenied) {
        authPanel.hidden = false;
        showError(
          'Permission denied reading "/links". Sign in above with a CoCo Firebase account, or allow reads on "links" in Firebase Realtime Database Rules.'
        );
      } else {
        showError(
          `Could not read "/links" from Firebase Realtime Database: ${error.message}`
        );
      }
    }
  );
}

async function init() {
  try {
    const firebaseConfig = await loadFirebaseConfig();
    if (firebaseConfig.projectId) {
      projectTagEl.textContent = `Project: ${firebaseConfig.projectId}`;
    }
    if (firebaseConfig.databaseURL) {
      dbUrlLabelEl.textContent = firebaseConfig.databaseURL.replace(/^https?:\/\//, "");
    }

    const app = initializeApp(firebaseConfig);
    auth = getAuth(app);
    db = getDatabase(app);

    onAuthStateChanged(auth, (user) => {
      if (user) {
        authToggleBtn.hidden = true;
        authPanel.hidden = true;
        authUserEmail.textContent = user.email || user.uid;
        authUserPill.hidden = false;
      } else {
        authUserPill.hidden = true;
        authToggleBtn.hidden = false;
      }
      // Re-subscribe when auth state changes so permission-gated reads recover automatically.
      subscribeToLinks();
    });

    // Track real-time connection state
    const connectedRef = ref(db, ".info/connected");
    onValue(connectedRef, (snap) => {
      if (snap.val() === true) {
        setStatus("connected", "Live");
      } else {
        setStatus("connecting", "Connecting...");
      }
    });
  } catch (err) {
    console.error("Firebase initialization failed:", err);
    loadingStateEl.hidden = true;
    setStatus("error", "Init Failed");
    showError(`Firebase initialization failed: ${err?.message || err}`);
  }
}

authToggleBtn.addEventListener("click", () => {
  authPanel.hidden = !authPanel.hidden;
  authErrorEl.hidden = true;
  if (!authPanel.hidden) {
    authEmailInput.focus();
  }
});

authCancelBtn.addEventListener("click", () => {
  authPanel.hidden = true;
  authErrorEl.hidden = true;
});

authForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (!auth) return;

  authErrorEl.hidden = true;
  authSubmitBtn.disabled = true;
  authSubmitBtn.textContent = "Signing in...";

  try {
    await signInWithEmailAndPassword(
      auth,
      authEmailInput.value.trim(),
      authPasswordInput.value
    );
    authForm.reset();
    authPanel.hidden = true;
    showToast("Signed in to Firebase.");
  } catch (err) {
    authErrorEl.textContent = err?.message || "Sign-in failed.";
    authErrorEl.hidden = false;
  } finally {
    authSubmitBtn.disabled = false;
    authSubmitBtn.textContent = "Sign In";
  }
});

authSignoutBtn.addEventListener("click", async () => {
  if (!auth) return;
  try {
    await signOut(auth);
    showToast("Signed out.");
  } catch (err) {
    showToast(err?.message || "Sign-out failed.", true);
  }
});

searchInputEl.addEventListener("input", renderTable);
init();

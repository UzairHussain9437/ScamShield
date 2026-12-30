// All server calls go through this file.
import { results } from "./mock/results.js";
import { MESSAGES } from "./messages.js";
import { receiptMock } from "./mock/receipt.js";
import { checkSellerMock } from "./mock/seller.js";

export const USE_MOCK = true;

const readToken = () => document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)?.[1];

async function send(path, options = {}) {
  const changesData = !["GET", "HEAD"].includes((options.method ?? "GET").toUpperCase());
  if (REAL_AUTH && changesData && !readToken()) await fetch("/api/auth/csrf"); // the server answers with the XSRF-TOKEN cookie
  const token = readToken();
  const headers = { ...options.headers, ...(token ? { "X-XSRF-TOKEN": decodeURIComponent(token) } : {}) };
  const response = await fetch(`/api${path}`, { ...options, headers });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) throw Object.assign(new Error(body.message ?? "Something went wrong. Please try again."), { status: response.status, code: body.code });
  return body;
}

// Mock helpers: wait a moment (so the Analyzing screen is visible) and pick a result like the rules would.
let mockFrames = 0;
const mockDelay = (signal, ms = 1500) => new Promise((resolve, reject) => {
  const timer = setTimeout(resolve, ms);
  signal?.addEventListener("abort", () => { clearTimeout(timer); reject(new DOMException("Cancelled", "AbortError")); });
});
function mockResult(text) {
  const t = text.toLowerCase();
  const level = /\b(otp|pin)\b/.test(t) && !/never share/.test(t) ? "high" : /https?:\/\/|bit\.ly/.test(t) ? "medium" : "low";
  return mockSave({ ...results[level], inputType: "TEXT", extractedText: text }, text.length > 40 ? `${text.slice(0, 40)}…` : text);
}

// The message check uses the real backend rules and saves to MySQL for logged-in users when REAL_HISTORY is true.
const REAL_TEXT_CHECK = true;
const REAL_SCREENSHOT_CHECK = true;
export const REAL_QR_CHECK = true;
const REAL_HISTORY = true;

export async function analyzeText(text, { signal } = {}) {
  if (!REAL_TEXT_CHECK) { await mockDelay(signal); return mockResult(text); }
  const result = await send("/analyses/text", { method: "POST", signal, headers: { "Content-Type": "application/json" }, body: JSON.stringify({ text }) });
  if (REAL_HISTORY) return result;
  return mockSave(result, text.length > 40 ? `${text.slice(0, 40)}…` : text);
}

// kind: "screenshot" or "qr"
export async function analyzeImage(kind, file, { signal } = {}) {
  if (kind === "screenshot" && REAL_SCREENSHOT_CHECK) {
    const data = new FormData();
    data.append("file", file);
    const result = await send("/analyses/screenshot", { method: "POST", signal, body: data });
    if (REAL_HISTORY) return result;
    return mockSave(result, "Screenshot check");
  }
  if (kind === "qr" && REAL_QR_CHECK) {
    const data = new FormData();
    data.append("file", file);
    const result = await send("/analyses/qr", { method: "POST", signal, body: data });
    if (REAL_HISTORY) return result;
    return mockSave(result, "QR code check");
  }
  if (USE_MOCK) {
    await mockDelay(signal, file.name === "frame.jpg" ? 400 : 1500);
    if (kind === "qr") {
      // Demo: a file named "noqr" shows E-06. Camera frames find a sample code on the 4th try.
      if (file.name.toLowerCase().includes("noqr") || (file.name === "frame.jpg" && ++mockFrames < 4)) {
        throw Object.assign(new Error(MESSAGES["E-06"]), { code: "E-06" });
      }
      mockFrames = 0;
      return mockSave({ ...results.qr }, "QR code check");
    }
    // Demo: a file named "blank" shows the E-04 message.
    if (file.name.toLowerCase().includes("blank")) throw Object.assign(new Error(MESSAGES["E-04"]), { code: "E-04" });
    return mockSave({ ...results.medium, inputType: kind.toUpperCase() }, "Screenshot check");
  }
  const data = new FormData();
  data.append("file", file);
  return send(`/analyses/${kind}`, { method: "POST", signal, body: data });
}

// ---- Accounts ----
// Connected to the real Spring Boot + MySQL backend endpoints (/api/auth/*).
// Mock fallback remains below until end-to-end Docker/MySQL testing is confirmed.
const REAL_AUTH = true;
const USER_KEY = "ss_user";
const DEMO = { name: "Demo User", email: "demo@example.com", password: "Demo@1234" }; // used only when REAL_AUTH is false
const JSON_POST = { method: "POST", headers: { "Content-Type": "application/json" } };

export function currentUser() {
  try { return JSON.parse(sessionStorage.getItem(USER_KEY)); } catch { return null; }
}
export function continueAsGuest() {
  sessionStorage.removeItem(USER_KEY);
}
const remember = (user) => { sessionStorage.setItem(USER_KEY, JSON.stringify(user)); return user; };

export async function login(email, password) {
  if (!REAL_AUTH) {
    if (email.toLowerCase() !== DEMO.email || password !== DEMO.password) {
      throw Object.assign(new Error(MESSAGES["E-08"]), { status: 401, code: "E-08" });
    }
    return remember({ name: DEMO.name, email: DEMO.email });
  }
  return remember(await send("/auth/login", { ...JSON_POST, body: JSON.stringify({ email, password }) }));
}

export async function register(name, email, password) {
  if (!REAL_AUTH) return remember({ name, email });
  return remember(await send("/auth/register", { ...JSON_POST, body: JSON.stringify({ name, email, password }) }));
}

export async function logout() {
  try {
    if (REAL_AUTH) await send("/auth/logout", { method: "POST" });
  } finally {
    sessionStorage.removeItem(USER_KEY); // always forget the user here, even if the server could not be reached
  }
}

// Called by the header on every page: if the server session has ended, forget the user and reload as a guest.
export async function syncUser() {
  if (!REAL_AUTH || !currentUser()) return;
  try {
    remember(await send("/auth/me"));
  } catch (error) {
    if (error.status === 401) { sessionStorage.removeItem(USER_KEY); location.reload(); }
  }
}

// ---- History ----
// Mock: the demo account starts with 8 sample checks; new checks are added while you are logged in.
// Data lives in sessionStorage and disappears when the tab closes.
const DAY = 86400000;

function seedHistory() {
  const now = Date.now();
  const text = (extra) => ({ ...results.high, inputType: "TEXT", extractedText: extra });
  const row = (id, inputType, title, ago, result) => ({
    id, inputType, title, riskLevel: result.riskLevel, score: result.score,
    createdAt: new Date(now - ago).toISOString(), result: { ...result, id, inputType, saved: true },
  });
  const qrLow = { ...results.low, inputType: "QR", qrContent: "https://menu.example/table-5", extractedText: null, advice: "Check the address carefully before you open it." };
  return [
    row(1, "SCREENSHOT", "Bank account alert", 12 * 60000, { ...results.high, inputType: "SCREENSHOT" }),
    row(2, "TEXT", "Courier tracking message", DAY, { ...results.low, inputType: "TEXT" }),
    row(3, "QR", "Parking payment QR code", 2 * DAY, results.qr),
    row(4, "TEXT", "Prize winner SMS", 3 * DAY, text("You won a prize. Share your OTP now or your account will be blocked: http://bit.ly/example")),
    row(5, "TEXT", "Delivery link message", 4 * DAY, { ...results.medium, inputType: "TEXT" }),
    row(6, "SCREENSHOT", "WhatsApp job offer", 6 * DAY, { ...results.medium, inputType: "SCREENSHOT" }),
    row(7, "TEXT", "Bank OTP notification", 8 * DAY, { ...results.low, inputType: "TEXT" }),
    row(8, "QR", "Restaurant menu QR code", 10 * DAY, qrLow),
  ];
}

function readStore() {
  const user = currentUser();
  if (!user) return [];
  const key = `ss_mock_history:${user.email}`;
  const raw = sessionStorage.getItem(key);
  const store = raw ? JSON.parse(raw) : user.email === DEMO.email ? seedHistory() : [];
  sessionStorage.setItem(key, JSON.stringify(store));
  return store;
}
const writeStore = (store) => sessionStorage.setItem(`ss_mock_history:${currentUser().email}`, JSON.stringify(store));

function mockSave(result, title) {
  if (!currentUser()) return { ...result, id: null, saved: false };
  const store = readStore();
  const id = Math.max(0, ...store.map((item) => item.id)) + 1;
  const saved = { ...result, id, saved: true };
  store.push({ id, inputType: saved.inputType, title, riskLevel: saved.riskLevel, score: saved.score, createdAt: new Date().toISOString(), result: saved });
  writeStore(store);
  return saved;
}

function whenLabel(iso) {
  const minutes = Math.round((Date.now() - new Date(iso)) / 60000);
  if (minutes < 2) return "Just now";
  if (minutes < 60) return `${minutes} min ago`;
  if (minutes < 1440) return `${Math.floor(minutes / 60)} h ago`;
  const days = Math.floor(minutes / 1440);
  return days === 1 ? "Yesterday" : `${days} days ago`;
}

function formatHistoryDate(iso) {
  if (!iso) return "";
  try {
    return new Date(iso).toLocaleString("en", { dateStyle: "medium", timeStyle: "short" });
  } catch {
    return whenLabel(iso);
  }
}

// filters: { q, type, risk, page, size }. Returns { items, total }, newest first.
export async function getHistory({ q = "", type = "", risk = "", page = 0, size = 10 } = {}) {
  const term = q.trim().toLowerCase();
  if (REAL_HISTORY) {
    const records = await send("/analyses/history");
    const matches = (Array.isArray(records) ? records : [])
      .filter((item) => (!type || item.inputType === type) && (!risk || item.riskLevel === risk))
      .filter((item) => !term || [item.title, item.extractedText, item.category, item.verdict].some((v) => v?.toLowerCase().includes(term)));
    const items = matches.slice(page * size, (page + 1) * size)
      .map((item) => ({
        ...item,
        when: formatHistoryDate(item.createdAt),
      }));
    return { items, total: matches.length };
  }
  if (USE_MOCK) {
    const matches = readStore()
      .filter((item) => (!type || item.inputType === type) && (!risk || item.riskLevel === risk))
      .filter((item) => !term || [item.title, item.result.extractedText, item.result.qrContent].some((v) => v?.toLowerCase().includes(term)))
      .sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
    const items = matches.slice(page * size, (page + 1) * size)
      .map(({ id, inputType, title, riskLevel, score, createdAt }) => ({ id, inputType, title, riskLevel, score, createdAt, when: whenLabel(createdAt) }));
    return { items, total: matches.length };
  }
  const params = new URLSearchParams({ q, type, risk, page, size });
  return send(`/history?${params}`);
}

export async function getRecentChecks() {
  return (await getHistory({ size: 3 })).items;
}

export async function getAnalysis(id) {
  if (REAL_HISTORY) {
    return send(`/analyses/history/${encodeURIComponent(id)}`);
  }
  if (USE_MOCK) {
    const item = readStore().find((entry) => entry.id === Number(id));
    if (!item) throw new Error("We could not find this check. It may have been deleted.");
    return item.result;
  }
  return send(`/history/${id}`);
}

export async function deleteAnalysis(id) {
  if (REAL_HISTORY) {
    await send(`/analyses/history/${encodeURIComponent(id)}`, { method: "DELETE" });
    return;
  }
  if (USE_MOCK) { writeStore(readStore().filter((item) => item.id !== Number(id))); return; }
  await send(`/history/${id}`, { method: "DELETE" });
}

// ---- Receipt and seller (demo until FYP-II) ----
export async function analyzeReceipt(file, { signal } = {}) {
  if (USE_MOCK) { await mockDelay(signal); return receiptMock(file.name); }
  const data = new FormData();
  data.append("file", file);
  return send("/analyses/receipt", { method: "POST", signal, body: data });
}

export async function checkSeller(link, { signal } = {}) {
  if (USE_MOCK) { await mockDelay(signal, 1000); return checkSellerMock(link); }
  return send("/analyses/seller", { method: "POST", signal, headers: { "Content-Type": "application/json" }, body: JSON.stringify({ link }) });
}

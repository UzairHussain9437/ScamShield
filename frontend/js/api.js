// All server calls go through this file.
import { results } from "./mock/results.js";
import { MESSAGES } from "./messages.js";
import { receiptMock } from "./mock/receipt.js";
import { checkSellerMock } from "./mock/seller.js";

export const USE_MOCK = true;

async function send(path, options = {}) {
  const token = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)?.[1];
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
  return { ...results[level], extractedText: text, saved: Boolean(currentUser()) };
}

export async function analyzeText(text, { signal } = {}) {
  if (USE_MOCK) { await mockDelay(signal); return mockResult(text); }
  return send("/analyses/text", { method: "POST", signal, headers: { "Content-Type": "application/json" }, body: JSON.stringify({ text }) });
}

// kind: "screenshot" or "qr"
export async function analyzeImage(kind, file, { signal } = {}) {
  if (USE_MOCK) {
    await mockDelay(signal, file.name === "frame.jpg" ? 400 : 1500);
    if (kind === "qr") {
      // Demo: a file named "noqr" shows E-06. Camera frames find a sample code on the 4th try.
      if (file.name.toLowerCase().includes("noqr") || (file.name === "frame.jpg" && ++mockFrames < 4)) {
        throw Object.assign(new Error(MESSAGES["E-06"]), { code: "E-06" });
      }
      mockFrames = 0;
      return { ...results.qr, saved: Boolean(currentUser()) };
    }
    // Demo: a file named "blank" shows the E-04 message.
    if (file.name.toLowerCase().includes("blank")) throw Object.assign(new Error(MESSAGES["E-04"]), { code: "E-04" });
    return { ...results.medium, inputType: kind.toUpperCase(), saved: Boolean(currentUser()) };
  }
  const data = new FormData();
  data.append("file", file);
  return send(`/analyses/${kind}`, { method: "POST", signal, body: data });
}

// ---- Accounts ----
// Mock sign-in while USE_MOCK is true: demo@example.com / Demo@1234 works, anything else gives E-08.
const USER_KEY = "ss_mock_user";
const DEMO = { name: "Demo User", email: "demo@example.com", password: "Demo@1234" };

export function currentUser() {
  try { return JSON.parse(sessionStorage.getItem(USER_KEY)); } catch { return null; }
}
export function continueAsGuest() {
  sessionStorage.removeItem(USER_KEY);
}

export async function login(email, password) {
  if (USE_MOCK) {
    if (email.toLowerCase() !== DEMO.email || password !== DEMO.password) {
      throw Object.assign(new Error("Incorrect e-mail or password."), { status: 401, code: "E-08" });
    }
    const user = { name: DEMO.name, email: DEMO.email };
    sessionStorage.setItem(USER_KEY, JSON.stringify(user));
    return user;
  }
  return send("/auth/login", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ email, password }) });
}

export async function register(name, email, password) {
  if (USE_MOCK) {
    const user = { name, email };
    sessionStorage.setItem(USER_KEY, JSON.stringify(user));
    return user;
  }
  return send("/auth/register", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ name, email, password }) });
}

export async function logout() {
  if (USE_MOCK) return sessionStorage.removeItem(USER_KEY);
  return send("/auth/logout", { method: "POST" });
}

// ---- History ----
// Mock: the demo account has three sample checks; any other account has none.
const SAMPLE_CHECKS = [
  { id: 1, inputType: "SCREENSHOT", title: "Bank account alert", riskLevel: "HIGH", when: "12 min ago" },
  { id: 2, inputType: "TEXT", title: "Courier tracking message", riskLevel: "LOW", when: "Yesterday" },
  { id: 3, inputType: "QR", title: "Parking payment QR code", riskLevel: "MEDIUM", when: "2 days ago" },
];

export async function getRecentChecks() {
  if (USE_MOCK) return currentUser()?.email === DEMO.email ? SAMPLE_CHECKS : [];
  return (await send("/history?size=3")).items;
}

export async function getAnalysis(id) {
  if (USE_MOCK) {
    const sample = { 1: results.high, 2: results.low, 3: results.medium }[id] ?? results.low;
    return { ...sample, id: Number(id), saved: true };
  }
  return send(`/history/${id}`);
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

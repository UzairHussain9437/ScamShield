// All server calls go through this file.
import { results } from "./mock/results.js";

export const USE_MOCK = true;

async function send(path, options = {}) {
  const token = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)?.[1];
  const headers = { ...options.headers, ...(token ? { "X-XSRF-TOKEN": decodeURIComponent(token) } : {}) };
  const response = await fetch(`/api${path}`, { ...options, headers });
  const body = await response.json().catch(() => ({}));
  if (!response.ok) throw Object.assign(new Error(body.message ?? "Something went wrong. Please try again."), { status: response.status, code: body.code });
  return body;
}

export async function analyzeText(text, { signal } = {}) {
  if (USE_MOCK) return results.high;
  return send("/analyses/text", { method: "POST", signal, headers: { "Content-Type": "application/json" }, body: JSON.stringify({ text }) });
}

// kind: "screenshot" or "qr"
export async function analyzeImage(kind, file, { signal } = {}) {
  if (USE_MOCK) return results.medium;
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

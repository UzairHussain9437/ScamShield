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

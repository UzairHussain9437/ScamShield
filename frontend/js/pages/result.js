import { el, icon } from "../components/dom.js";
import { renderHeader } from "../components/header.js";
import { riskBadge, disclaimer } from "../components/ui.js";
import { showAnalyzing } from "../components/analyzing.js";
import { analyzeText, getAnalysis } from "../api.js";
import { results } from "../mock/results.js";
import { MESSAGES } from "../messages.js";

renderHeader("Home", { back: true });

const app = document.querySelector("#app");
const HELPLINE = "1799"; // NCCIA cybercrime helpline. Check it is still correct before release.

const BANNER = {
  HIGH: { style: "verdict-high", icon: "gpp_bad", title: "Scam warning: do not proceed", text: "This message shows several strong warning signs." },
  MEDIUM: { style: "verdict-medium", icon: "warning", title: "Be careful: some warning signs found", text: "Check this another way before you act on it." },
  LOW: { style: "verdict-low", icon: "info", title: "No strong warning signs found", text: "That does not mean it is safe. Stay careful with unexpected messages." },
};

// Splits text into plain strings and <mark> nodes. Built with DOM nodes, never innerHTML.
function highlight(text, matches) {
  const lower = text.toLowerCase();
  const ranges = [];
  for (const match of matches) {
    const start = match ? lower.indexOf(match.toLowerCase()) : -1;
    if (start >= 0) ranges.push([start, start + match.length]);
  }
  ranges.sort((a, b) => a[0] - b[0]);
  const merged = [];
  for (const range of ranges) {
    const last = merged.at(-1);
    if (last && range[0] <= last[1]) last[1] = Math.max(last[1], range[1]);
    else merged.push([...range]);
  }
  const nodes = [];
  let position = 0;
  for (const [start, end] of merged) {
    if (start > position) nodes.push(text.slice(position, start));
    nodes.push(el("mark", {}, text.slice(start, end)));
    position = end;
  }
  if (position < text.length) nodes.push(text.slice(position));
  return nodes;
}

function buildGauge(score, level) {
  const radius = 64;
  const circumference = 2 * Math.PI * radius;
  const clamped = Math.max(0, Math.min(100, Number(score) || 0));
  const offset = circumference - (clamped / 100) * circumference;

  const ns = "http://www.w3.org/2000/svg";
  const svg = document.createElementNS(ns, "svg");
  svg.setAttribute("viewBox", "0 0 156 156");
  svg.setAttribute("aria-hidden", "true");

  const track = document.createElementNS(ns, "circle");
  track.setAttribute("class", "gauge-track");
  track.setAttribute("cx", "78");
  track.setAttribute("cy", "78");
  track.setAttribute("r", String(radius));

  const fill = document.createElementNS(ns, "circle");
  fill.setAttribute("class", `gauge-fill gauge-${level}`);
  fill.setAttribute("cx", "78");
  fill.setAttribute("cy", "78");
  fill.setAttribute("r", String(radius));
  fill.setAttribute("stroke-dasharray", String(circumference));
  fill.setAttribute("stroke-dashoffset", String(circumference));

  svg.append(track, fill);
  requestAnimationFrame(() => {
    fill.setAttribute("stroke-dashoffset", String(offset));
  });

  return el("div", { class: "gauge", role: "img", "aria-label": `Risk score ${clamped} out of 100` },
    svg,
    el("div", { class: "gauge-center" },
      el("div", { class: "score" }, String(clamped), el("small", {}, "out of 100"))));
}

async function load() {
  const params = new URLSearchParams(location.search);
  const demo = results[params.get("state")];
  if (demo) return demo; // demo only: ?state=high|medium|low
  const stored = sessionStorage.getItem("ss_result");
  if (stored && !params.get("id")) return JSON.parse(stored);
  if (params.get("id")) return getAnalysis(params.get("id"));
  if (stored) return JSON.parse(stored);
  return null;
}

function emptyState(title, text) {
  app.replaceChildren(el("div", { class: "card stack" },
    el("h1", {}, title),
    el("p", { style: "margin:0" }, text),
    el("div", {}, el("a", { class: "btn btn-accent", href: "/pages/check.html" }, icon("shield"), "Check a message"))));
}

function render(result) {
  const banner = BANNER[result.riskLevel];
  const text = result.extractedText ?? result.qrContent ?? "";
  const hasLink = /https?:\/\/|bit\.ly/i.test(text) || result.indicators.some((i) => i.code === "SUSPICIOUS_LINK");
  const level = result.riskLevel.toLowerCase();

  const reportHead = el("div", { class: "report-eyebrow" },
    el("span", { class: "eyebrow" }, el("span", { class: "pulse-dot", "aria-hidden": "true" }), "AI Threat Analysis Report"),
    result.inputType ? el("span", { class: "chip" }, `Source: ${result.inputType}`) : "");

  const verdict = el("section", { class: `verdict ${banner.style}` },
    el("div", { class: "verdict-icon-wrap" }, icon(banner.icon)),
    el("div", { class: "verdict-text" },
      el("h1", {}, banner.title),
      el("p", {}, banner.text)));

  const summary = el("section", { class: "card score-card", "aria-labelledby": "level-title" },
    el("h2", { id: "level-title" }, "Risk level"),
    buildGauge(result.score, level),
    el("div", {}, riskBadge(result.riskLevel)),
    el("div", { class: "meter", role: "meter", "aria-label": "Risk score", "aria-valuemin": "0", "aria-valuemax": "100", "aria-valuenow": String(result.score) },
      el("div", { class: `meter-fill meter-${level}`, style: `width:${result.score}%` })),
    el("p", { class: "meta-pill" }, el("strong", {}, "Type: "), result.category ?? "No scam type identified"));

  const reasons = el("section", { class: "card", "aria-labelledby": "why-title" },
    el("h2", { id: "why-title" }, "Why we think so"),
    result.indicators.length
      ? el("ul", { class: "reasons" }, ...result.indicators.map((i) =>
          el("li", { class: `reason risk-${level}` },
            el("strong", {}, i.text),
            el("p", {}, i.explanation),
            ...(i.matchedText ? [el("code", {}, i.matchedText)] : []))))
      : el("p", { style: "margin:0" }, "We did not find any strong warning signs in this message."));

  const content = el("section", { class: "card", "aria-labelledby": "msg-title" });
  if (result.inputType === "SCREENSHOT") {
    const box = el("textarea", { class: "input", id: "edited", maxlength: "2000" });
    box.value = text;
    const again = el("button", { class: "btn btn-accent", type: "button" }, icon("refresh"), "Check again");
    const error = el("div", { class: "alert", role: "alert", hidden: "" });
    again.addEventListener("click", () => recheck(box.value.trim(), error));
    content.append(el("h2", { id: "msg-title" }, "Text we read from your image"),
      el("p", { class: "field-hint" }, "Fix any reading mistakes, then check again."), box, error,
      el("div", {}, again));
  } else {
    content.append(el("h2", { id: "msg-title" }, "Analyzed message"),
      el("div", { class: "message-box" }, ...highlight(text, result.indicators.map((i) => i.matchedText))));
  }
  if (hasLink) content.append(el("p", { class: "field-hint" }, "Links are shown as text and are never opened by ScamShield."));

  const next = el("section", { class: "card next", "aria-labelledby": "next-title" },
    el("h2", { id: "next-title" }, "What to do next"),
    el("p", {}, result.advice));
  if (result.riskLevel === "HIGH") {
    next.append(el("div", { class: "helpline-box" },
      icon("support_agent"),
      el("div", {}, `If you already shared your OTP, PIN or card details, call your bank on its official number straight away. You can also report cybercrime to the NCCIA helpline ${HELPLINE}.`)));
  }

  const actions = el("div", { class: "result-actions" },
    result.saved
      ? el("span", { class: "saved" }, icon("check_circle"), "Saved to your history")
      : el("a", { class: "btn btn-soft", href: "/pages/login.html" }, "Log in to save your checks"),
    ...(result.riskLevel === "LOW" ? [] : [el("a", { class: "btn btn-soft", href: "/pages/history.html#report" }, icon("flag"), "Report this scam")]),
    el("a", { class: "btn btn-accent", href: "/pages/check.html" }, icon("add"), "Check another message"));

  app.replaceChildren(reportHead, verdict, el("div", { class: "result-grid" }, summary, reasons), content, next, actions, disclaimer());
}

async function recheck(text, errorBox) {
  if (!text) { errorBox.textContent = MESSAGES["E-01"]; errorBox.hidden = false; return; }
  const controller = new AbortController();
  const overlay = showAnalyzing({ steps: ["Reading the wording of the message", "Checking warning signs and links", "Working out the risk level"], onCancel: () => controller.abort() });
  try {
    sessionStorage.setItem("ss_result", JSON.stringify(await analyzeText(text, { signal: controller.signal })));
    location.reload();
  } catch (error) {
    overlay.close();
    if (error.name === "AbortError") return;
    errorBox.textContent = MESSAGES[error.code] ?? MESSAGES["E-07"];
    errorBox.hidden = false;
  }
}

try {
  const result = await load();
  if (result) render(result);
  else emptyState("No result to show", "Check a message or screenshot to see a result here.");
} catch (error) {
  emptyState("We could not open this result", error.message);
}

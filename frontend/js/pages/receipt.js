import { el, icon } from "../components/dom.js";
import { renderHeader } from "../components/header.js";
import { createUploader } from "../components/uploader.js";
import { showAnalyzing } from "../components/analyzing.js";
import { riskBadge, demoRibbon, disclaimer } from "../components/ui.js";
import { analyzeReceipt } from "../api.js";
import { receiptSamples } from "../mock/receipt.js";
import { MESSAGES } from "../messages.js";

renderHeader("Home", { back: true });

const $ = (selector) => document.querySelector(selector);
$("#demo").append(demoRibbon());

const BANNER = {
  HIGH: { style: "verdict-high", icon: "gpp_bad", title: "Several warning signs found" },
  MEDIUM: { style: "verdict-medium", icon: "warning", title: "Some warning signs found" },
  LOW: { style: "verdict-low", icon: "info", title: "No strong warning signs found" },
};

function showError(code) {
  const box = $("#error");
  box.textContent = code ? (MESSAGES[code] ?? code) : "";
  box.hidden = !code;
}

const uploader = createUploader({ onError: showError, onChange: () => showError(""), label: "Upload a receipt screenshot" });
$("#upload").append(uploader.element);

function render(result, imageUrl) {
  const banner = BANNER[result.riskLevel];
  const verdict = el("section", { class: `verdict ${banner.style}` }, icon(banner.icon),
    el("div", { class: "verdict-text" }, el("h2", {}, banner.title),
      el("p", {}, "These are indicators only, not proof. ScamShield cannot prove a payment without the payment provider's records.")));

  const frame = el("div", { class: "evidence-frame" });
  const left = el("section", { class: "card", "aria-labelledby": "img-title" }, el("h2", { id: "img-title" }, "Your receipt"));
  if (imageUrl) {
    frame.append(el("img", { src: imageUrl, alt: "The receipt you uploaded" }));
    if (result.showRegion) frame.append(el("div", { class: "region", title: "Suspected area" }));
    left.append(frame, el("p", { class: "field-hint" }, result.showRegion ? "The red box marks the area that looks changed." : "No suspicious area was marked."));
  } else {
    left.append(el("p", {}, "Sample result. Upload a receipt to see your own image here."));
  }

  const details = el("section", { class: "card", "aria-labelledby": "fields-title" },
    el("h2", { id: "fields-title" }, "Details we read"),
    el("div", {}, riskBadge(result.riskLevel)),
    el("dl", { class: "fields" }, ...result.fields.map((f) =>
      el("div", { class: `field-row${f.note ? " is-flagged" : ""}` }, el("dt", {}, f.label),
        el("dd", {}, f.value, ...(f.note ? [el("small", {}, f.note)] : []))))));

  const signs = el("section", { class: "card", "aria-labelledby": "signs-title" }, el("h2", { id: "signs-title" }, "Warning signs found"),
    result.indicators.length
      ? el("ul", { class: "reasons" }, ...result.indicators.map((i) => el("li", { class: "reason" }, el("strong", {}, i.text), el("p", {}, i.explanation))))
      : el("p", {}, "We did not find strong warning signs. This does not prove the payment is real."));

  const notes = el("section", { class: "card next", "aria-labelledby": "notes-title" }, el("h2", { id: "notes-title" }, "Before you hand over anything"),
    el("p", {}, "Check your balance inside your own Easypaisa or JazzCash app. A screenshot alone is never proof that money arrived."),
    el("p", {}, "Resized or compressed screenshots can cause false indicators."));

  const again = el("button", { class: "btn", type: "button" }, icon("add"), "Check another receipt");
  again.addEventListener("click", () => { uploader.clear(); $("#output").replaceChildren(); $("#input-card").scrollIntoView(); });

  $("#output").replaceChildren(verdict, el("div", { class: "pair" }, left, details), signs, notes, again, disclaimer());
  verdict.scrollIntoView({ behavior: "smooth" });
}

$("#check").addEventListener("click", async () => {
  const file = uploader.getFile();
  if (!file) return showError("E-01");
  showError("");
  const abort = new AbortController();
  const overlay = showAnalyzing({
    steps: ["Reading the receipt", "Checking the details", "Looking for signs of editing", "Working out the risk level"],
    onCancel: () => abort.abort(),
  });
  try {
    render(await analyzeReceipt(file, { signal: abort.signal }), URL.createObjectURL(file));
  } catch (error) {
    if (error.name !== "AbortError") showError(MESSAGES[error.code] ? error.code : "E-07");
  } finally {
    overlay.close();
  }
});

const sample = receiptSamples[new URLSearchParams(location.search).get("state")]; // demo only: ?state=high|medium|low
if (sample) render(sample, null);

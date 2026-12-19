import { el, icon } from "../components/dom.js";
import { renderHeader } from "../components/header.js";
import { showAnalyzing } from "../components/analyzing.js";
import { riskBadge, demoRibbon, disclaimer } from "../components/ui.js";
import { checkSeller } from "../api.js";
import { MESSAGES } from "../messages.js";

renderHeader("Home", { back: true });

const $ = (selector) => document.querySelector(selector);
$("#demo").append(demoRibbon());

const BANNER = {
  HIGH: { style: "verdict-high", icon: "gpp_bad", title: "Strong warning signs found" },
  MEDIUM: { style: "verdict-medium", icon: "warning", title: "Some warning signs found" },
  LOW: { style: "verdict-low", icon: "info", title: "No strong warning signs found in the link" },
};
const TIPS = [
  "Do not send advance money to a seller you cannot meet or verify.",
  "Meet in a busy public place and check the item before you pay.",
  "Prefer cash on delivery or the platform's own payment protection.",
  "Be careful if a seller moves the chat to WhatsApp or asks you to pay outside the platform.",
];

function showError(code) {
  const box = $("#error");
  box.textContent = code ? (MESSAGES[code] ?? code) : "";
  box.hidden = !code;
}

function render(result) {
  const banner = BANNER[result.riskLevel];
  const verdict = el("section", { class: `verdict ${banner.style}` }, icon(banner.icon),
    el("div", { class: "verdict-text" }, el("h2", {}, banner.title),
      el("p", {}, "These are warning signs only. They do not prove a seller is honest or fake.")));
  const summary = el("section", { class: "card", "aria-labelledby": "sum-title" },
    el("h2", { id: "sum-title" }, "Link checked"),
    el("div", {}, riskBadge(result.riskLevel)),
    el("p", {}, el("strong", {}, "Platform in the link: "), result.platform),
    el("code", { class: "link-box" }, result.link), // shown as text, never as a link
    el("p", { class: "field-hint" }, "ScamShield does not use Daraz, OLX or Facebook data, so it cannot see the seller's profile, reviews or prices."));
  const signs = el("section", { class: "card", "aria-labelledby": "signs-title" }, el("h2", { id: "signs-title" }, "Warning signs found"),
    result.indicators.length
      ? el("ul", { class: "reasons" }, ...result.indicators.map((i) => el("li", { class: "reason" }, el("strong", {}, i.text), el("p", {}, i.explanation))))
      : el("p", {}, "The link itself looks normal. That does not mean the seller is honest."));
  const tips = el("section", { class: "card next", "aria-labelledby": "tips-title" }, el("h2", { id: "tips-title" }, "Buy safely"),
    el("ul", { class: "reasons" }, ...TIPS.map((tip) => el("li", {}, tip))));
  const actions = el("div", { class: "result-actions" },
    ...(result.riskLevel === "LOW" ? [] : [el("a", { class: "btn btn-soft", href: "/pages/history.html#report" }, icon("flag"), "Report this seller")]));
  $("#output").replaceChildren(verdict, el("div", { class: "pair" }, summary, signs), tips, actions, disclaimer());
  verdict.scrollIntoView({ behavior: "smooth" });
}

$("#ex-official").addEventListener("click", () => { $("#link").value = "https://www.daraz.pk/shop/example-store"; showError(""); });
$("#ex-fake").addEventListener("click", () => { $("#link").value = "http://daraz-pk-deals.example/shop/example-store"; showError(""); });

$("#seller-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const link = $("#link").value.trim();
  if (!link) return showError("E-05");
  showError("");
  const abort = new AbortController();
  const overlay = showAnalyzing({
    steps: ["Reading the link", "Checking the web address", "Looking at the reported-sellers list", "Working out the risk level"],
    onCancel: () => abort.abort(),
  });
  try {
    render(await checkSeller(link, { signal: abort.signal }));
  } catch (error) {
    if (error.name !== "AbortError") showError(MESSAGES[error.code] ? error.code : "E-07");
  } finally {
    overlay.close();
  }
});

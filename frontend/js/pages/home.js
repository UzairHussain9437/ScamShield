import { el, icon } from "../components/dom.js";
import { renderHeader } from "../components/header.js";
import { riskBadge } from "../components/ui.js";
import { showAnalyzing } from "../components/analyzing.js";
import { currentUser, getRecentChecks, analyzeText } from "../api.js";
import { MESSAGES } from "../messages.js";

renderHeader("Home");

const EXAMPLE = "Dear customer, your bank account will be blocked today. Share your OTP now to keep it active: http://bit.ly/example";

const TOOLS = [
  { icon: "chat", title: "Check message", text: "Paste a suspicious SMS, WhatsApp or e-mail message.", action: "Check a message", href: "/pages/check.html" },
  { icon: "image_search", title: "Upload screenshot", text: "Read the text in a screenshot and check it.", action: "Upload a screenshot", href: "/pages/check.html?mode=screenshot" },
  { icon: "receipt_long", title: "Verify payment receipt", text: "Look for signs that a payment receipt was edited.", action: "Check a receipt", href: "/pages/receipt.html", soon: true },
  { icon: "qr_code_scanner", title: "Scan QR code", text: "See where a QR code leads before you open it.", action: "Scan a QR code", href: "/pages/qr.html", wide: true },
  { icon: "storefront", title: "Check seller link", text: "Check Daraz, OLX and Facebook seller links for warning signs.", action: "Check a seller", href: "/pages/seller.html", soon: true, wide: true },
];
const TIPS = [
  "Banks never ask for your OTP or PIN in a message. If someone asks, stop and call your bank on its official number.",
  "A message that rushes you to act is a warning sign. Take a minute and check it another way.",
  "Do not pay in advance to a seller you cannot meet or verify.",
  "Look at a link carefully before you open it. Shortened links hide where they go.",
];
const TYPE_ICON = { TEXT: "chat", SCREENSHOT: "image_search", QR: "qr_code_scanner", RECEIPT: "receipt_long", SELLER: "storefront" };

const user = currentUser();
const mode = new URLSearchParams(location.search).get("state"); // demo only: ?state=guest|empty

document.querySelector("#greeting").textContent = `Assalam-o-Alaikum, ${user?.name ?? "Guest"}`;
document.querySelector("#guest-notice").hidden = Boolean(user);
document.querySelector("#tip").textContent = TIPS[new Date().getDate() % TIPS.length];

// Quick Hero Message Analysis (uses exact same backend analyzeText flow as check.js)
const quickForm = document.querySelector("#quick-form");
const quickMessage = document.querySelector("#quick-message");
const quickError = document.querySelector("#quick-error");
const quickAnalyze = document.querySelector("#quick-analyze");

function showQuickError(code) {
  quickError.textContent = code ? (MESSAGES[code] ?? code) : "";
  quickError.hidden = !code;
}

document.querySelector("#quick-example").addEventListener("click", () => {
  quickMessage.value = EXAMPLE;
  showQuickError("");
  quickMessage.focus();
});
quickMessage.addEventListener("input", () => showQuickError(""));

quickForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  const text = quickMessage.value.trim();
  if (!text) return showQuickError("E-01");

  showQuickError("");
  quickAnalyze.disabled = true;
  const controller = new AbortController();
  const overlay = showAnalyzing({
    steps: [
      "Reading the wording of the message",
      "Checking warning signs and links",
      "Working out the risk level",
    ],
    onCancel: () => controller.abort(),
  });

  try {
    const result = await analyzeText(text, { signal: controller.signal });
    sessionStorage.setItem("ss_result", JSON.stringify(result));
    location.href = "/pages/result.html";
  } catch (error) {
    overlay.close();
    quickAnalyze.disabled = false;
    if (error.name === "AbortError") return;
    showQuickError(MESSAGES[error.code] ? error.code : "E-07");
  }
});

document.querySelector("#tools").append(...TOOLS.map((tool) =>
  el("a", { class: `tool-card${tool.wide ? " wide" : ""}`, href: tool.href },
    el("div", { class: "tool-head" },
      el("span", { class: "tool-icon" }, icon(tool.icon)),
      ...(tool.soon ? [el("span", { class: "chip chip-demo" }, "Demo: FYP-II")] : [])),
    el("h3", {}, tool.title),
    el("p", {}, tool.text),
    el("span", { class: "tool-go" }, tool.action, icon("arrow_forward")))));

function emptyState(title, text, action, iconName = "shield") {
  const box = el("div", { class: "empty" }, icon(iconName), el("h3", {}, title), el("p", {}, text));
  if (action) box.append(action);
  return box;
}

async function showRecent() {
  const box = document.querySelector("#recent");
  if (!user || mode === "guest") {
    box.append(emptyState("Log in to see your checks", "Checks are saved only for logged-in users.",
      el("a", { class: "btn", href: "/pages/login.html" }, "Log in"), "lock"));
    return;
  }
  let items;
  try {
    items = mode === "empty" ? [] : await getRecentChecks();
  } catch (error) {
    box.append(emptyState("Could not load your checks", error.message, null, "error_outline"));
    return;
  }
  if (!items.length) {
    box.append(emptyState("No checks yet", "Check a message, screenshot or QR code to get started.", null, "radar"));
    return;
  }
  document.querySelector("#view-all").hidden = false;
  box.append(el("ul", { class: "checks" }, ...items.map((item) =>
    el("li", {}, el("a", { class: "check-row", href: `/pages/result.html?id=${item.id}` },
      el("span", { class: "tool-icon" }, icon(TYPE_ICON[item.inputType] ?? "chat")),
      el("span", { class: "check-text" }, el("strong", {}, item.title), el("span", {}, item.when)),
      riskBadge(item.riskLevel))))));
}
showRecent();

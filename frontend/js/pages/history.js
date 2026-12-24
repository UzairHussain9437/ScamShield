import { el, icon } from "../components/dom.js";
import { renderHeader } from "../components/header.js";
import { createUploader } from "../components/uploader.js";
import { riskBadge, demoRibbon, toast } from "../components/ui.js";
import { currentUser, getHistory, deleteAnalysis } from "../api.js";
import { MESSAGES } from "../messages.js";

renderHeader("History");

const $ = (selector) => document.querySelector(selector);
const SIZE = 10;
const TYPE_ICON = { TEXT: "chat", SCREENSHOT: "image_search", QR: "qr_code_scanner", RECEIPT: "receipt_long", SELLER: "storefront" };
const TYPE_LABEL = { TEXT: "Message", SCREENSHOT: "Screenshot", QR: "QR code", RECEIPT: "Receipt", SELLER: "Seller link" };
const tabs = { history: $("#tab-history"), report: $("#tab-report") };
let shown = 0;
let deleting = null;

// ---- tabs ----
function setTab(name) {
  const loggedIn = Boolean(currentUser());
  for (const [key, button] of Object.entries(tabs)) button.setAttribute("aria-selected", String(key === name));
  $("#guest").hidden = loggedIn;
  $("#panel-history").hidden = !loggedIn || name !== "history";
  $("#panel-report").hidden = !loggedIn || name !== "report";
  history.replaceState(null, "", name === "report" ? "#report" : location.pathname);
}
tabs.history.addEventListener("click", () => setTab("history"));
tabs.report.addEventListener("click", () => setTab("report"));

// ---- history list ----
const filters = () => ({ q: $("#q").value, type: $("#type").value, risk: $("#risk").value });
const hasFilters = () => Object.values(filters()).some((value) => value.trim());

function emptyBox(title, text, action) {
  const box = el("div", { class: "empty" }, el("h2", {}, title), el("p", {}, text));
  if (action) box.append(action);
  return box;
}

function row(item) {
  const open = el("a", { class: "check-row", href: `/pages/result.html?id=${item.id}` },
    el("span", { class: "tool-icon" }, icon(TYPE_ICON[item.inputType] ?? "chat")),
    el("span", { class: "check-text" }, el("strong", {}, item.title), el("span", {}, `${TYPE_LABEL[item.inputType] ?? "Check"} · ${item.when}`)),
    riskBadge(item.riskLevel));
  const remove = el("button", { class: "icon-btn", type: "button", "aria-label": `Delete ${item.title}` }, icon("delete"));
  remove.addEventListener("click", () => {
    deleting = item;
    $("#confirm-text").textContent = `"${item.title}" will be removed from your history. This cannot be undone.`;
    $("#confirm").showModal();
  });
  return el("li", { class: "history-item" }, open, remove);
}

async function load(reset) {
  if (reset) shown = 0;
  const list = $("#list");
  try {
    const { items, total } = await getHistory({ ...filters(), page: Math.floor(shown / SIZE), size: SIZE });
    $("#count").textContent = total ? `${total} ${total === 1 ? "check" : "checks"}` : "";
    if (reset) list.replaceChildren();
    if (!total) {
      const clear = el("button", { class: "btn btn-soft", type: "button" }, "Clear filters");
      clear.addEventListener("click", () => { $("#filters").reset(); load(true); });
      list.replaceChildren(hasFilters()
        ? emptyBox("No checks match", "Try a different search or filter.", clear)
        : emptyBox("No checks yet", "Check a message, screenshot or QR code and it will appear here.", el("a", { class: "btn", href: "/pages/check.html" }, "Check a message")));
    } else {
      (list.querySelector("ul") ?? list.appendChild(el("ul", { class: "checks" }))).append(...items.map(row));
    }
    shown += items.length;
    $("#more").hidden = shown >= total;
  } catch (error) {
    list.replaceChildren(emptyBox("Could not load your history", error.message));
  }
}

let timer;
$("#q").addEventListener("input", () => { clearTimeout(timer); timer = setTimeout(() => load(true), 250); });
$("#type").addEventListener("change", () => load(true));
$("#risk").addEventListener("change", () => load(true));
$("#filters").addEventListener("submit", (event) => { event.preventDefault(); load(true); });
$("#more").addEventListener("click", () => load(false));

// ---- delete confirmation (an in-page dialog, not confirm()) ----
$("#confirm-no").addEventListener("click", () => $("#confirm").close());
$("#confirm-yes").addEventListener("click", async () => {
  $("#confirm").close();
  try {
    await deleteAnalysis(deleting.id);
    toast("Check deleted");
    load(true);
  } catch {
    toast(MESSAGES["E-07"]);
  }
});

// ---- report a scam (demo until FYP-II) ----
$("#demo").append(demoRibbon());
const uploader = createUploader({ onError: (code) => showReportError(code), onChange: () => showReportError(""), label: "Add a screenshot (optional)" });
$("#report-upload").append(uploader.element);

function showReportError(codeOrText) {
  const box = $("#report-error");
  box.textContent = codeOrText ? (MESSAGES[codeOrText] ?? codeOrText) : "";
  box.hidden = !codeOrText;
}

$("#report-form").addEventListener("submit", (event) => {
  event.preventDefault();
  if (!$("#description").value.trim()) return showReportError("Please describe what happened.");
  showReportError("");
  $("#report-form").hidden = true;
  $("#report-done").hidden = false;
});
$("#report-again").addEventListener("click", () => {
  $("#report-form").reset();
  uploader.clear();
  $("#report-form").hidden = false;
  $("#report-done").hidden = true;
});

const tabFromHash = () => setTab(location.hash === "#report" ? "report" : "history");
addEventListener("hashchange", tabFromHash); // "Report Scam" link while already on this page
tabFromHash();
if (currentUser()) load(true);

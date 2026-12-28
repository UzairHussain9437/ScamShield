import { el, icon } from "../components/dom.js";
import { renderHeader } from "../components/header.js";
import { riskBadge, toast } from "../components/ui.js";
import { currentUser, getHistory, deleteAnalysis } from "../api.js";

const $ = (selector) => document.querySelector(selector);
const TYPE_ICON = { TEXT: "chat", SCREENSHOT: "image_search", QR: "qr_code_scanner", RECEIPT: "receipt_long", SELLER: "storefront" };
const TYPE_LABEL = { TEXT: "Message", SCREENSHOT: "Screenshot", QR: "QR code", RECEIPT: "Receipt", SELLER: "Seller link" };

const tabHistory = $("#tab-history");
const tabReport = $("#tab-report");
const panelHistory = $("#panel-history");
const panelReport = $("#panel-report");
const filtersCard = $("#filters-card");
const listArea = $("#list-area");

function setTab(name) {
  const isReport = name === "report";
  renderActiveHeader(isReport ? "Report Scam" : "History");
  tabHistory.setAttribute("aria-selected", String(!isReport));
  tabReport.setAttribute("aria-selected", String(isReport));
  panelHistory.hidden = isReport;
  panelReport.hidden = !isReport;
}

function renderActiveHeader(label) {
  const target = label === "Report Scam" ? "/pages/history.html#report" : "/pages/history.html";
  document.querySelectorAll(".nav a").forEach((a) => {
    const href = a.getAttribute("href");
    if (href === target) a.setAttribute("aria-current", "page");
    else if (href?.startsWith("/pages/history.html")) a.removeAttribute("aria-current");
  });
}

renderHeader(location.hash === "#report" ? "Report Scam" : "History");

tabHistory.addEventListener("click", () => {
  history.replaceState(null, "", "/pages/history.html");
  setTab("history");
});
tabReport.addEventListener("click", () => {
  history.replaceState(null, "", "/pages/history.html#report");
  setTab("report");
});
addEventListener("hashchange", () => setTab(location.hash === "#report" ? "report" : "history"));

function showEmpty(iconName, title, text, action = null) {
  const box = el("div", { class: "history-empty" }, icon(iconName), el("h2", {}, title), el("p", {}, text));
  if (action) box.append(action);
  listArea.replaceChildren(box);
}

async function loadHistory() {
  if (!currentUser()) {
    filtersCard.hidden = true;
    showEmpty("lock", "Log in to see your history", "Saved checks are kept only for logged-in users. Guest checks are never stored.",
      el("a", { class: "btn btn-accent", href: "/pages/login.html" }, "Log in"));
    return;
  }

  filtersCard.hidden = false;
  const q = $("#q").value;
  const type = $("#filter-type").value;
  const risk = $("#filter-risk").value;

  let data;
  try {
    data = await getHistory({ q, type, risk, page: 0, size: 50 });
  } catch (error) {
    $("#count").textContent = "";
    showEmpty("error_outline", "Could not load your history", error.message);
    return;
  }

  $("#count").textContent = `${data.total} ${data.total === 1 ? "check" : "checks"} shown`;

  if (!data.items.length) {
    const filtered = Boolean(q.trim() || type || risk);
    showEmpty(filtered ? "search_off" : "radar",
      filtered ? "No matching checks" : "No checks saved yet",
      filtered ? "Try clearing your search or changing the filters." : "Analyze a message, screenshot, or QR code to build your history.",
      filtered ? null : el("a", { class: "btn btn-accent", href: "/pages/check.html" }, icon("shield"), "Check a message"));
    return;
  }

  const list = el("ul", { class: "history-list" }, ...data.items.map((item) => {
    const remove = el("button", { class: "btn btn-danger", type: "button", "aria-label": `Delete ${item.title}` },
      icon("delete"), "Delete");
    remove.addEventListener("click", async () => {
      remove.disabled = true;
      try {
        await deleteAnalysis(item.id);
        toast("Check deleted");
        loadHistory();
      } catch (error) {
        remove.disabled = false;
        toast(error.message);
      }
    });

    const verdictLabel = item.verdict ? item.verdict.replaceAll("_", " ") : "";
    const categoryLabel = item.category ?? "No scam type identified";
    const metaTags = el("div", { class: "history-tags" },
      el("span", { class: "history-tag" }, `Score: ${item.score}/100`),
      el("span", { class: "history-tag" }, categoryLabel),
      ...(verdictLabel ? [el("span", { class: "history-tag" }, verdictLabel)] : []));

    return el("li", { class: "history-row" },
      el("a", { class: "history-link", href: `/pages/result.html?id=${item.id}` },
        el("span", { class: "history-icon" }, icon(TYPE_ICON[item.inputType] ?? "chat")),
        el("span", { class: "history-meta" },
          el("strong", {}, item.title),
          el("span", {}, `${TYPE_LABEL[item.inputType] ?? item.inputType} · ${item.when}`),
          metaTags)),
      el("div", { class: "history-actions" }, riskBadge(item.riskLevel), remove));
  }));

  listArea.replaceChildren(list);
}

let searchTimer = null;
$("#q").addEventListener("input", () => {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(loadHistory, 180);
});
$("#filter-type").addEventListener("change", loadHistory);
$("#filter-risk").addEventListener("change", loadHistory);

setTab(location.hash === "#report" ? "report" : "history");
loadHistory();

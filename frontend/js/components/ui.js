import { el, icon } from "./dom.js";

const RISK = {
  HIGH: ["badge-high", "gpp_bad", "High risk"],
  MEDIUM: ["badge-medium", "warning", "Medium risk"],
  LOW: ["badge-low", "info", "No strong warning signs found"],
};

export function riskBadge(level) {
  const [style, iconName, label] = RISK[level];
  return el("span", { class: `badge ${style}` }, icon(iconName), label);
}
export const disclaimer = () =>
  el("p", { class: "disclaimer" }, "This is an indication, not a guarantee.");
export const demoRibbon = () =>
  el("p", { class: "ribbon" }, icon("science"), "Demo data: coming in FYP-II");

export function toast(message) {
  document.querySelector(".toast")?.remove();
  const node = el("div", { class: "toast", role: "status" }, message);
  document.body.append(node);
  setTimeout(() => node.remove(), 4000);
}

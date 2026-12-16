import { el, icon } from "./dom.js";

const link = (href, iconName, label, active) =>
  el("a", { href, ...(active === label ? { "aria-current": "page" } : {}) }, icon(iconName), label);

// Usage: renderHeader("Home") or renderHeader("Home", { back: true })
export function renderHeader(active, { back = false } = {}) {
  const top = el("nav", { class: "nav nav-top", "aria-label": "Main" },
    link("/pages/home.html", "home", "Home", active),
    link("/pages/history.html", "history", "History", active),
    link("/pages/history.html#report", "flag", "Report Scam", active),
    link("/pages/login.html", "login", "Log in", active));
  const bottom = el("nav", { class: "nav nav-bottom", "aria-label": "Main" },
    link("/pages/home.html", "home", "Home", active),
    link("/pages/history.html", "history", "History", active));
  const brand = el("a", { class: "brand", href: "/pages/home.html" }, icon("verified_user"), "ScamShield");
  document.body.prepend(el("header", { class: "header" }, brand, top));
  document.body.append(bottom);
  if (back) {
    const button = el("button", { class: "btn btn-soft", type: "button" }, icon("arrow_back"), "Back");
    button.addEventListener("click", () => history.back());
    document.querySelector("main").prepend(button);
  }
}

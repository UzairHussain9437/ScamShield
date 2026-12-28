import { el, icon } from "./dom.js";
import { initAmbientNetwork } from "./ambient.js";
import { currentUser, logout, syncUser } from "../api.js";

const link = (href, iconName, label, active, extraClass = "") =>
  el("a", {
    href,
    ...(extraClass ? { class: extraClass } : {}),
    ...(active === label ? { "aria-current": "page" } : {}),
  }, icon(iconName), label);

// Usage: renderHeader("Home") or renderHeader("Home", { back: true })
export function renderHeader(active, { back = false } = {}) {
  initAmbientNetwork();
  syncUser();

  let account;
  let mobileAccount;
  if (currentUser()) {
    const onLogout = async () => {
      await logout();
      location.href = "/index.html";
    };
    account = el("button", { type: "button", class: "nav-account" }, icon("logout"), "Log out");
    account.addEventListener("click", onLogout);
    mobileAccount = el("button", { type: "button", class: "btn btn-soft mobile-account" }, icon("logout"), "Log out");
    mobileAccount.addEventListener("click", onLogout);
  } else {
    account = link("/pages/login.html", "login", "Log in", active, "nav-account");
    mobileAccount = el("a", { class: "btn btn-soft mobile-account", href: "/pages/login.html" }, icon("login"), "Log in");
  }

  const brand = el("a", { class: "brand", href: "/pages/home.html", "aria-label": "ScamShield Home" },
    el("img", { class: "brand-mark", src: "/assets/img/scamshield-mark.svg?v=2", alt: "", width: "34", height: "34" }),
    el("span", { class: "brand-word" }, "Scam", el("span", { class: "brand-accent" }, "Shield")));

  const top = el("nav", { class: "nav nav-top", "aria-label": "Main" },
    link("/pages/home.html", "home", "Home", active),
    link("/pages/history.html", "history", "History", active),
    link("/pages/history.html#report", "flag", "Report Scam", active),
    link("/pages/help.html", "help", "Help", active),
    account);

  const bottom = el("nav", { class: "nav nav-bottom", "aria-label": "Main" },
    link("/pages/home.html", "home", "Home", active),
    link("/pages/check.html", "radar", "Check", active),
    link("/pages/history.html", "history", "History", active),
    link("/pages/help.html", "help", "Help", active));

  const footer = el("footer", { class: "site-footer" },
    el("p", {}, "ScamShield gives an indication, not a guarantee."),
    el("div", { class: "footer-links" },
      el("a", { href: "/pages/help.html" }, "Help"),
      el("a", { href: "/pages/help.html#privacy" }, "Privacy")));

  document.body.prepend(el("header", { class: "header" }, el("div", { class: "header-inner" }, brand, top, mobileAccount)));
  document.body.append(footer, bottom);

  if (back) {
    const button = el("button", { class: "btn btn-soft back-btn", type: "button" }, icon("arrow_back"), "Back");
    button.addEventListener("click", () => history.back());
    document.querySelector("main").prepend(button);
  }
}

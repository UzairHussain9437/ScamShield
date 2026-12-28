import { el, icon } from "./dom.js";

// Full-screen "Analyzing" dialog. The server gives no step-by-step progress,
// so it lists what is being checked and shows one busy bar instead of fake progress.
export function showAnalyzing({ steps, onCancel }) {
  const cancel = el("button", { class: "btn btn-soft", type: "button" }, icon("close"), "Cancel");
  const radar = el("div", { class: "scan-radar", "aria-hidden": "true" },
    el("img", { src: "/assets/img/scamshield-mark.svg?v=2", alt: "" }));
  const dialog = el("dialog", { class: "analyzing", "aria-labelledby": "analyzing-title" },
    el("div", { class: "card stack analyzing-card" },
      radar,
      el("div", {},
        el("h2", { id: "analyzing-title" }, "Scanning for warning signs…"),
        el("p", { role: "status", style: "margin-bottom:0" }, "This usually takes a few seconds.")),
      el("div", { class: "busy-bar", "aria-hidden": "true" }),
      el("ol", { class: "steps" }, ...steps.map((text) => el("li", {}, icon("radar"), text))),
      el("p", { class: "disclaimer", style: "margin:0" }, "Images are deleted after they are analyzed."),
      cancel));
  cancel.addEventListener("click", onCancel);
  dialog.addEventListener("cancel", (event) => { event.preventDefault(); onCancel(); }); // Esc key
  document.body.append(dialog);
  dialog.showModal();
  return { close() { dialog.close(); dialog.remove(); } };
}

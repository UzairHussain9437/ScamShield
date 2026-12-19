import { el, icon } from "./dom.js";

// Full-screen "Analyzing" dialog. The server gives no step-by-step progress,
// so it lists what is being checked and shows one busy bar instead of fake progress.
export function showAnalyzing({ steps, onCancel }) {
  const cancel = el("button", { class: "btn btn-soft", type: "button" }, icon("close"), "Cancel");
  const dialog = el("dialog", { class: "analyzing", "aria-labelledby": "analyzing-title" },
    el("div", { class: "card stack" },
      el("h2", { id: "analyzing-title" }, "Analyzing…"),
      el("p", { role: "status" }, "This usually takes a few seconds."),
      el("div", { class: "busy-bar", "aria-hidden": "true" }),
      el("ol", { class: "steps" }, ...steps.map((text) => el("li", {}, icon("radio_button_unchecked"), text))),
      el("p", { class: "disclaimer" }, "Images are deleted after they are analyzed."),
      cancel));
  cancel.addEventListener("click", onCancel);
  dialog.addEventListener("cancel", (event) => { event.preventDefault(); onCancel(); }); // Esc key
  document.body.append(dialog);
  dialog.showModal();
  return { close() { dialog.close(); dialog.remove(); } };
}

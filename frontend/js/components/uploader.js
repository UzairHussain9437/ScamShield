import { el, icon } from "./dom.js";

const MAX_BYTES = 5 * 1024 * 1024; // MAX_IMAGE_SIZE
const TYPES = ["image/jpeg", "image/png"];

// Image picker with drag and drop and a preview. The server checks the real file type again.
// onError receives "E-02" or "E-03"; onChange receives the File or null.
export function createUploader({ onError, onChange = () => {}, label = "Upload a screenshot" }) {
  let file = null;
  let previewUrl = null;

  const input = el("input", { type: "file", accept: "image/png,image/jpeg", class: "visually-hidden" });
  const zone = el("label", { class: "dropzone" },
    input, icon("add_photo_alternate"),
    el("strong", {}, label),
    el("span", {}, "Drag and drop here, or click to browse"),
    el("span", { class: "chip" }, "JPG or PNG, up to 5 MB"));
  const image = el("img", { alt: "Preview of the selected image" });
  const name = el("figcaption", {});
  const remove = el("button", { class: "btn btn-soft", type: "button" }, icon("close"), "Remove image");
  const preview = el("figure", { class: "preview", hidden: "" }, image, name, remove);
  const element = el("div", {}, zone, preview);

  function clear() {
    if (previewUrl) URL.revokeObjectURL(previewUrl);
    previewUrl = null;
    file = null;
    input.value = "";
    preview.hidden = true;
    zone.hidden = false;
    onChange(null);
  }

  function accept(candidate) {
    if (!candidate) return;
    if (!TYPES.includes(candidate.type)) return onError("E-02");
    if (candidate.size > MAX_BYTES) return onError("E-03");
    clear();
    file = candidate;
    previewUrl = URL.createObjectURL(candidate);
    image.src = previewUrl;
    name.textContent = candidate.name;
    zone.hidden = true;
    preview.hidden = false;
    onChange(candidate);
  }

  input.addEventListener("change", () => accept(input.files[0]));
  remove.addEventListener("click", clear);
  zone.addEventListener("dragover", (event) => { event.preventDefault(); zone.classList.add("is-over"); });
  zone.addEventListener("dragleave", () => zone.classList.remove("is-over"));
  zone.addEventListener("drop", (event) => {
    event.preventDefault();
    zone.classList.remove("is-over");
    accept(event.dataTransfer.files[0]);
  });

  return { element, getFile: () => file, clear };
}

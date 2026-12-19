import { icon } from "../components/dom.js";
import { renderHeader } from "../components/header.js";
import { createUploader } from "../components/uploader.js";
import { showAnalyzing } from "../components/analyzing.js";
import { toast } from "../components/ui.js";
import { analyzeText, analyzeImage } from "../api.js";
import { MESSAGES } from "../messages.js";

renderHeader("Home", { back: true });

const $ = (selector) => document.querySelector(selector);
const EXAMPLE = "Dear customer, your bank account will be blocked today. Share your OTP now to keep it active: http://bit.ly/example";
const message = $("#message");
const analyze = $("#analyze");
let mode = "text";

const uploader = createUploader({ onError: showError, onChange: () => showError("") });
$("#screenshot-panel").append(uploader.element);

function showError(code) {
  const box = $("#error");
  box.textContent = code ? (MESSAGES[code] ?? code) : "";
  box.hidden = !code;
}

function setMode(next) {
  mode = next;
  const screenshot = mode === "screenshot";
  $("#tab-text").setAttribute("aria-selected", String(!screenshot));
  $("#tab-screenshot").setAttribute("aria-selected", String(screenshot));
  $("#text-panel").hidden = screenshot;
  $("#screenshot-panel").hidden = !screenshot;
  showError("");
}

function updateCounter() {
  $("#counter").textContent = `${message.value.length.toLocaleString("en")} / 2,000`;
}

$("#tab-text").addEventListener("click", () => setMode("text"));
$("#tab-screenshot").addEventListener("click", () => setMode("screenshot"));
message.addEventListener("input", () => { updateCounter(); showError(""); });
$("#example").addEventListener("click", () => { message.value = EXAMPLE; updateCounter(); showError(""); message.focus(); });
$("#paste").addEventListener("click", async () => {
  try {
    message.value = (await navigator.clipboard.readText()).slice(0, 2000);
    updateCounter();
    showError("");
  } catch {
    toast("Could not paste automatically. Press Ctrl+V in the box instead.");
  }
});

$("#check-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const text = message.value.trim();
  const file = uploader.getFile();
  if (mode === "text" ? !text : !file) return showError("E-01");

  showError("");
  analyze.disabled = true;
  const controller = new AbortController();
  const steps = [
    ...(mode === "screenshot" ? ["Reading the text in your image"] : []),
    "Reading the wording of the message",
    "Checking warning signs and links",
    "Working out the risk level",
  ];
  const overlay = showAnalyzing({ steps, onCancel: () => controller.abort() });

  try {
    const options = { signal: controller.signal };
    const result = mode === "text" ? await analyzeText(text, options) : await analyzeImage("screenshot", file, options);
    sessionStorage.setItem("ss_result", JSON.stringify(result));
    location.href = "/pages/result.html";
  } catch (error) {
    overlay.close();
    analyze.disabled = false;
    if (error.name === "AbortError") return;
    showError(MESSAGES[error.code] ? error.code : "E-07");
  }
});

setMode(new URLSearchParams(location.search).get("mode") === "screenshot" ? "screenshot" : "text");

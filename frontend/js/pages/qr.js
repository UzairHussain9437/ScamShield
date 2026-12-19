import { el, icon } from "../components/dom.js";
import { renderHeader } from "../components/header.js";
import { createUploader } from "../components/uploader.js";
import { showAnalyzing } from "../components/analyzing.js";
import { riskBadge, demoRibbon, toast } from "../components/ui.js";
import { USE_MOCK, analyzeImage } from "../api.js";
import { MESSAGES } from "../messages.js";

renderHeader("Home", { back: true });

const $ = (selector) => document.querySelector(selector);
const video = $("#video");
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
let stream = null;
let scanning = false;
let controller = null;

if (USE_MOCK) {
  const note = demoRibbon();
  note.textContent = "Demo mode: any image, or the camera after a few seconds, gives a sample result.";
  $("#demo").append(note);
}

// ---- messages and result ----
function showError(code) {
  const box = $("#error");
  box.textContent = code ? (MESSAGES[code] ?? code) : "";
  box.hidden = !code;
}

function showResult(result) {
  showError("");
  const level = result.riskLevel;
  const warning = level === "LOW"
    ? "No strong warning signs found. Still check the address carefully before you open it."
    : "Do not open this link. ScamShield has not opened it and will not.";
  const copy = el("button", { class: "btn btn-soft", type: "button" }, icon("content_copy"), "Copy link");
  copy.addEventListener("click", async () => {
    try { await navigator.clipboard.writeText(result.qrContent); toast("Link copied"); }
    catch { toast("Could not copy. Select the link and copy it yourself."); }
  });
  $("#output").replaceChildren(el("div", { class: "stack" },
    el("div", {}, riskBadge(level)),
    el("p", {}, el("strong", {}, "The QR code contains:")),
    el("code", { class: "link-box" }, result.qrContent), // shown as text, never as a link
    copy,
    el("p", { class: level === "LOW" ? "camera-msg" : "alert" }, warning),
    ...(result.indicators.length ? [el("h3", {}, "Why we think so"),
      el("ul", { class: "reasons" }, ...result.indicators.map((i) =>
        el("li", { class: "reason" }, el("strong", {}, i.text), el("p", {}, i.explanation))))] : []),
    el("p", { class: "field-hint" }, result.saved ? "Saved to your history." : "Log in to save your checks.")));
}

// ---- upload ----
const uploader = createUploader({ onError: showError, onChange: () => showError(""), label: "Upload a QR code image" });
$("#upload").append(uploader.element);

$("#check-image").addEventListener("click", async () => {
  const file = uploader.getFile();
  if (!file) return showError("E-01");
  showError("");
  const abort = new AbortController();
  const overlay = showAnalyzing({
    steps: ["Reading the QR code", "Checking the link for warning signs", "Working out the risk level"],
    onCancel: () => abort.abort(),
  });
  try {
    showResult(await analyzeImage("qr", file, { signal: abort.signal }));
  } catch (error) {
    if (error.name !== "AbortError") showError(MESSAGES[error.code] ? error.code : "E-07");
  } finally {
    overlay.close();
  }
});

// ---- camera ----
function cameraState(state) {
  const live = state === "active";
  $("#camera-idle").hidden = state !== "idle";
  video.hidden = !live;
  $("#viewfinder").hidden = !live;
  $("#status").hidden = !live;
  $("#stop").hidden = !live;
  const messages = {
    starting: "Starting the camera. If your browser asks, choose Allow.",
    denied: "Camera access was blocked. Allow the camera in your browser settings, or upload an image instead.",
    unavailable: "The camera is not available on this device or connection. Upload an image instead.",
  };
  $("#camera-msg").textContent = messages[state] ?? "";
  $("#camera-msg").hidden = !messages[state];
  if (state === "denied" || state === "unavailable") $("#camera-idle").hidden = false;
}

function stopCamera() {
  scanning = false;
  controller?.abort();
  stream?.getTracks().forEach((track) => track.stop());
  stream = null;
  video.srcObject = null;
}

function captureFrame() {
  if (!video.videoWidth) return Promise.resolve(null);
  const scale = Math.min(1, 960 / video.videoWidth);
  const canvas = document.createElement("canvas");
  canvas.width = Math.round(video.videoWidth * scale);
  canvas.height = Math.round(video.videoHeight * scale);
  canvas.getContext("2d").drawImage(video, 0, 0, canvas.width, canvas.height);
  return new Promise((resolve) => canvas.toBlob((blob) =>
    resolve(blob && new File([blob], "frame.jpg", { type: "image/jpeg" })), "image/jpeg", 0.8));
}

// Sends one frame at a time. "No QR code" (E-06) just means: try the next frame.
async function scanLoop() {
  scanning = true;
  while (scanning) {
    const frame = await captureFrame();
    if (!frame) { await sleep(300); continue; }
    controller = new AbortController();
    try {
      const result = await analyzeImage("qr", frame, { signal: controller.signal });
      if (!scanning) return;
      stopCamera();
      cameraState("idle");
      showResult(result);
      return;
    } catch (error) {
      if (error.name === "AbortError") return;
      if (error.code === "E-06") { await sleep(700); continue; }
      stopCamera();
      cameraState("idle");
      showError("E-07");
      return;
    }
  }
}

async function startCamera() {
  showError("");
  if (!navigator.mediaDevices?.getUserMedia) return cameraState("unavailable");
  cameraState("starting");
  try {
    stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: "environment" }, audio: false });
  } catch (error) {
    return cameraState(["NotAllowedError", "SecurityError"].includes(error.name) ? "denied" : "unavailable");
  }
  video.srcObject = stream;
  await video.play();
  cameraState("active");
  scanLoop();
}

$("#start").addEventListener("click", startCamera);
$("#stop").addEventListener("click", () => { stopCamera(); cameraState("idle"); });
addEventListener("pagehide", stopCamera);
cameraState("idle");

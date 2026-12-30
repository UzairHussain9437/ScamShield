import { el, icon } from "../components/dom.js";
import { renderHeader } from "../components/header.js";
import { createUploader } from "../components/uploader.js";
import { showAnalyzing } from "../components/analyzing.js";
import { riskBadge, demoRibbon, toast } from "../components/ui.js";
import { USE_MOCK, REAL_QR_CHECK, analyzeImage } from "../api.js";
import { MESSAGES } from "../messages.js";

renderHeader("Home", { back: true });

const $ = (selector) => document.querySelector(selector);
const video = $("#video");
const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
let stream = null;
let scanning = false;
let controller = null;

const CAMERA_ENABLED = false; // Image upload only for now; enable camera scanning in a later phase.

const KNOWN_LEVELS = new Set(["LOW", "MEDIUM", "HIGH"]);
const VERDICT_LABELS = {
  NO_STRONG_SIGNS: "No strong warning signs found",
  SUSPICIOUS: "Suspicious warning signs found",
  SCAM: "Scam warning: high risk detected",
};

if (!REAL_QR_CHECK && USE_MOCK) {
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

function warningBanner(level) {
  if (level === "HIGH") {
    return el("p", { class: "alert qr-banner" },
      "Do not open this link. ScamShield has not opened it and will not.");
  }
  if (level === "MEDIUM") {
    return el("p", { class: "qr-callout qr-callout-medium" },
      "Be careful: some warning signs were found. Verify this link another way before opening it.");
  }
  return el("p", { class: "qr-callout qr-callout-low" },
    "No strong warning signs found. Still check the address carefully before you open it.");
}

function showResult(result) {
  showError("");

  const rawLevel = String(result?.riskLevel ?? "LOW").toUpperCase();
  const level = KNOWN_LEVELS.has(rawLevel) ? rawLevel : "LOW";
  const levelClass = level.toLowerCase();

  const parsedScore = Number(result?.score);
  const score = Number.isFinite(parsedScore)
    ? Math.max(0, Math.min(100, Math.round(parsedScore)))
    : 0;

  const rawVerdict = result?.verdict ? String(result.verdict) : "";
  const verdictText = VERDICT_LABELS[rawVerdict]
    ?? (rawVerdict ? rawVerdict.replaceAll("_", " ") : "Analysis complete");

  const categoryText = result?.category
    ? String(result.category)
    : "No specific scam category detected";

  const qrContent = result?.qrContent ?? "";
  const hasContent = qrContent.length > 0;

  const indicators = Array.isArray(result?.indicators) ? result.indicators : [];

  const adviceText = result?.advice
    ? String(result.advice)
    : "Stay careful and verify links before opening them.";

  const copy = el("button", { class: "btn btn-soft qr-copy-btn", type: "button" },
    icon("content_copy"), "Copy content");
  copy.disabled = !hasContent;
  copy.addEventListener("click", async () => {
    try {
      await navigator.clipboard.writeText(qrContent);
      toast("Content copied");
    } catch {
      toast("Could not copy. Select the content and copy it yourself.");
    }
  });

  const levelChip = el("span", { class: `qr-level-pill qr-level-${levelClass}` },
    `Risk Level: ${rawLevel}`);

  const headerRow = el("div", { class: "qr-result-head" },
    riskBadge(level),
    levelChip);

  const scoreCard = el("div", { class: "qr-stat qr-stat-wide" },
    el("div", { class: "qr-stat-top" },
      el("span", { class: "qr-stat-label" }, "Risk Score"),
      el("span", { class: `qr-score-value qr-text-${levelClass}` }, `${score} / 100`)),
    el("div", {
      class: "meter",
      role: "meter",
      "aria-label": "QR risk score",
      "aria-valuemin": "0",
      "aria-valuemax": "100",
      "aria-valuenow": String(score),
    }, el("div", { class: `meter-fill meter-${levelClass}`, style: `width:${score}%` })));

  const verdictCard = el("div", { class: "qr-stat" },
    el("span", { class: "qr-stat-label" }, "Verdict"),
    el("strong", { class: "qr-stat-value" }, verdictText),
    ...(rawVerdict ? [el("code", { class: "qr-code-tag" }, rawVerdict)] : []));

  const categoryCard = el("div", { class: "qr-stat" },
    el("span", { class: "qr-stat-label" }, "Category"),
    el("strong", { class: "qr-stat-value" }, categoryText));

  const contentSection = el("div", { class: "qr-block" },
    el("div", { class: "qr-content-head" },
      el("strong", { class: "qr-block-title" }, "Decoded QR content"),
      copy),
    // Plain text only — never rendered as a clickable link.
    el("code", { class: "link-box" }, hasContent ? qrContent : "No content decoded"),
    el("p", { class: "field-hint" }, "Shown as plain text. ScamShield never opens QR links."));

  const indicatorSection = el("div", { class: "qr-block" },
    el("h3", { class: "qr-block-title" }, "Detection indicators"),
    indicators.length
      ? el("ul", { class: "reasons" }, ...indicators.map((item) =>
          el("li", { class: `reason risk-${levelClass}` },
            el("strong", {}, item.text ?? "Warning sign"),
            el("p", {}, item.explanation ?? ""),
            ...(item.matchedText ? [el("code", {}, String(item.matchedText))] : []))))
      : el("p", { class: "qr-empty-note" },
          icon("verified_user"),
          "No suspicious indicators were detected in this QR code."));

  const adviceSection = el("div", { class: "qr-block qr-advice" },
    el("div", { class: "qr-advice-head" },
      icon("security"),
      el("strong", { class: "qr-block-title" }, "Advice")),
    el("p", { class: "qr-advice-text" }, adviceText));

  const savedStatus = result?.saved
    ? el("div", { class: "qr-saved-row" },
        el("span", { class: "saved" }, icon("check_circle"), "Saved to your history"),
        el("a", { class: "link-btn", href: "/pages/history.html" }, "View history", icon("arrow_forward")))
    : el("p", { class: "field-hint" }, "Log in to save your checks.");

  $("#output").replaceChildren(
    el("div", { class: "qr-result stack" },
      headerRow,
      warningBanner(level),
      el("div", { class: "qr-metrics" }, scoreCard, verdictCard, categoryCard),
      contentSection,
      indicatorSection,
      adviceSection,
      savedStatus));
}

// ---- upload ----
const uploader = createUploader({
  onError: showError,
  onChange: () => showError(""),
  label: "Upload a QR code image",
});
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
      showError(MESSAGES[error.code] ? error.code : "E-07");
      return;
    }
  }
}

async function startCamera() {
  if (!CAMERA_ENABLED) {
    $("#camera-msg").textContent = "Live camera scanning is coming in a later update. Upload a QR code image below.";
    $("#camera-msg").hidden = false;
    return;
  }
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
if (!CAMERA_ENABLED) {
  $("#start").disabled = true;
  $("#start").title = "Live camera scanning is coming in a later update";
  $("#camera-msg").textContent = "Upload a QR code image below to inspect it. Live camera scanning will be enabled in a later update.";
  $("#camera-msg").hidden = false;
}

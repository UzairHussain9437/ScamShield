// Demo data for the receipt screen (real analysis arrives in FYP-II). Fictional values only.
import { MESSAGES } from "../messages.js";

const fields = (flagAmount, flagId) => [
  { label: "Amount", value: "Rs. 45,000", note: flagAmount ? "Looks different from the text around it" : null },
  { label: "Transaction ID", value: flagId ? "Not found" : "29481048201", note: flagId ? "The ID could not be read" : null },
  { label: "Date", value: "14 Oct 2026", note: null },
  { label: "Time", value: "04:32 PM", note: null },
  { label: "Status", value: "Successful", note: null },
];
const amount = { text: "Amount shown inconsistently", explanation: "The amount looks different in size and sharpness from the text around it." };
const edited = { text: "Possible edited region in image", explanation: "An area near the amount looks as if it was changed after the screenshot was taken." };
const noId = { text: "Transaction ID not found", explanation: "A genuine receipt normally shows a transaction ID." };

export const receiptSamples = {
  high: { riskLevel: "HIGH", score: 85, fields: fields(true, true), indicators: [noId, amount, edited], showRegion: true },
  medium: { riskLevel: "MEDIUM", score: 55, fields: fields(true, false), indicators: [amount, edited], showRegion: true },
  low: { riskLevel: "LOW", score: 0, fields: fields(false, false), indicators: [], showRegion: false },
};

// Demo rule: file names containing "fake" or "clean" pick High or Low, "blank" gives E-04, anything else is Medium.
export function receiptMock(fileName) {
  const name = fileName.toLowerCase();
  if (name.includes("blank")) throw Object.assign(new Error(MESSAGES["E-04"]), { code: "E-04" });
  return name.includes("fake") ? receiptSamples.high : name.includes("clean") ? receiptSamples.low : receiptSamples.medium;
}

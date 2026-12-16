// Same shape as the real API (docs/architecture.md section 5). Fictional data only.
const make = (riskLevel, verdict, score, category, indicators, advice, extractedText) => ({
  id: null, saved: false, inputType: "TEXT", riskLevel, verdict, score, category,
  aiScore: null, indicators, advice, extractedText, qrContent: null,
});

export const results = {
  high: make("HIGH", "SCAM", 90, "OTP phishing", [
    { code: "OTP_REQUEST", text: "OTP requested", explanation: "Banks do not ask for your OTP in a message.", matchedText: "Share your OTP" },
    { code: "URGENT_THREAT", text: "Urgent account threat", explanation: "Pressure is used to stop you checking.", matchedText: "will be blocked" },
    { code: "SUSPICIOUS_LINK", text: "Suspicious link", explanation: "A shortened link hides where it goes.", matchedText: "http://bit.ly/example" },
  ], "Do not reply or click. Call your bank on its official number.",
  "Share your OTP now or your account will be blocked: http://bit.ly/example"),
  medium: make("MEDIUM", "SUSPICIOUS", 30, "Suspicious link", [
    { code: "SUSPICIOUS_LINK", text: "Suspicious link", explanation: "A shortened link hides where it goes.", matchedText: "http://bit.ly/example" },
  ], "Check with the sender another way before opening the link.",
  "Your parcel details: http://bit.ly/example"),
  low: make("LOW", "NO_STRONG_SIGNS", 0, null, [], "Stay careful with unexpected messages.",
  "Your OTP is 4821. Never share it with anyone."),
};

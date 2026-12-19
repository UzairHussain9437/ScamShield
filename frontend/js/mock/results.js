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

// Sample QR result (fictional address on the reserved ".example" domain)
results.qr = {
  ...make("HIGH", "SCAM", 70, "QR code phishing", [
    { code: "SUSPICIOUS_LINK", text: "Look-alike web address", explanation: "The address copies a well-known shop name but is not that shop's official site.", matchedText: "daraz-win-pk.example" },
    { code: "SUSPICIOUS_LINK", text: "No secure connection (HTTP)", explanation: "The link does not use HTTPS, so details you type could be seen by others.", matchedText: "http://" },
    { code: "PAYMENT_OR_LOGIN_LINK", text: "Reward bait in the address", explanation: "Words like \"claim-reward\" are often used to lure people.", matchedText: "claim-reward" },
  ], "Do not open this link. If you need the offer, go to the official app or website yourself.", null),
  inputType: "QR",
  qrContent: "http://daraz-win-pk.example/claim-reward?user=0000",
};

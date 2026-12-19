// Demo seller check. It only looks at the link text; it never contacts Daraz, OLX or Facebook.
import { MESSAGES } from "../messages.js";

const PLATFORMS = [
  { name: "Daraz", hosts: ["daraz.pk"], brand: "daraz" },
  { name: "OLX", hosts: ["olx.com.pk"], brand: "olx" },
  { name: "Facebook", hosts: ["facebook.com", "fb.com"], brand: "facebook" },
];
const unsupported = () => Object.assign(new Error(MESSAGES["E-05"]), { code: "E-05" });

export function checkSellerMock(input) {
  let url;
  try { url = new URL(/^https?:\/\//i.test(input) ? input : `https://${input}`); } catch { throw unsupported(); }
  const host = url.hostname.toLowerCase().replace(/^www\./, "");
  const platform = PLATFORMS.find((p) => p.hosts.some((h) => host === h || host.endsWith(`.${h}`)));
  const lookalike = PLATFORMS.find((p) => !platform && host.includes(p.brand));
  if (!platform && !lookalike) throw unsupported();

  const indicators = [];
  let score = 0;
  if (lookalike) {
    score += 60;
    indicators.push({ text: "Look-alike web address", explanation: `The address uses the name ${lookalike.name} but is not ${lookalike.name}'s official website.` });
  }
  if (url.protocol === "http:") {
    score += 15;
    indicators.push({ text: "No secure connection (HTTP)", explanation: "The link does not use HTTPS, so details you type could be seen by others." });
  }
  if (/reported/i.test(input)) {
    score += 40;
    indicators.push({ text: "Link is on the reported-sellers list", explanation: "Other users reported this seller link." });
  }
  const riskLevel = score >= 60 ? "HIGH" : score >= 30 ? "MEDIUM" : "LOW";
  return { riskLevel, score: Math.min(score, 100), platform: (platform ?? lookalike).name, link: input, indicators };
}

# ScamShield: Design

Figma: "ScamShield – FYP Prototype", page node 39:2. **Figma decides the look. The SRS decides behaviour, content and claims.**

## 1. Screens
| SRS | Screen | Figma node | File |
|---|---|---|---|
| S-01 | Splash / Welcome | 39:129 | index.html |
| S-02 | Login / Sign Up | 39:3 | pages/login.html |
| S-03 | Home Dashboard | 39:481 | pages/home.html |
| S-04 | Check Message / Screenshot | 39:193 | pages/check.html |
| S-05 | Analyzing | 39:1575 | overlay in check.html |
| S-06 | Message Result | 39:877 | pages/result.html |
| S-07 | Payment Receipt | 39:1183 | pages/receipt.html |
| S-08 | QR Scanner | 39:1767 | pages/qr.html |
| S-09 | Seller Verifier | 39:2055 | pages/seller.html |
| S-10 | History and Report | 39:2426 | pages/history.html |

## 2. Tokens (`css/tokens.css`)
Values marked * were read from Figma layers; the rest are chosen to match and should be checked in Figma.
```css
:root {
  --navy-900:#001540; /* * headings */   --navy-700:#0f2a5f; /* * primary button */
  --teal-700:#006b5f; /* * accent */     --mint-300:#71f8e4; /* * */
  --bg:#f8f9ff; /* * */  --surface:#ffffff; /* * */
  --surface-2:#eff4ff; /* * */ --surface-3:#e5eeff; /* * */ --line:#dce9ff; /* * */
  --text:#0b1c30; /* * */ --muted:#44464f; /* * */
  --high:#ba1a1a; /* * */ --high-bg:#ffdad6; /* * */ --high-text:#93000a; /* * */
  --medium:#b45309; /* * */ --medium-bg:#fef3c7; /* * */ --medium-text:#78350f; /* * */
  --low:#006b5f; --low-bg:#d7fbf4;
  --radius-sm:8px; --radius:12px; --radius-lg:16px; --radius-pill:9999px;
  --shadow:0 4px 6px -1px #0000001a, 0 2px 4px -2px #0000001a;
  --space-1:4px; --space-2:8px; --space-3:12px; --space-4:16px; --space-6:24px; --space-8:32px;
  --font:"Inter", system-ui, sans-serif;
}
```
Icons: Material Symbols Outlined. Self-host Inter and the icon font in `assets/fonts`.
Type: 30/36 bold (display), 20/26 semibold (title), 18/24 semibold, 14/20 (body), 12/16 (caption), 11/14 bold uppercase (label).

## 3. Components
Header (logo; Home, History, Report Scam; Log in/out) · Bottom nav on phones (Home, History) · Back button · Buttons (primary navy, accent teal, soft) · Card · Feature card · Risk badge (**colour + icon + text**) · Verdict banner · Reason card · Uploader with preview and remove · Character counter · Progress steps · History row · Filter chips · Toast / inline error · "Demo data" ribbon · Disclaimer line.

## 4. Layout
The Figma frames are 1280 px desktop, but the SRS asks for mobile-first. Build from 360 px up: one column by default; two columns from 768 px; full Figma layout from 1024 px; content max width 1216 px. Login and Welcome use a 448 px centred card. Sidebars move below main content on phones. Touch targets at least 44 px.

## 5. Changes to Figma before or while coding
Several screens show data or integrations the project will not have. A panel can reasonably ask to see them working.

| In Figma | Do instead |
|---|---|
| Login: phone/+92, Gmail, Forgot password, Fast Biometrics, password grade | E-mail and password only; sign-up adds **Name** (FR-UA-01) |
| "Limited 5 checks/day", "256-bit encrypted", "National Verification Network" | Remove |
| 2,500 characters, 10 MB, WEBP | 2,000 characters, 5 MB, JPG/PNG |
| "Roman Urdu, Nastaliq and English supported", Roman Urdu sample | "English only in this version"; English sample |
| "SAFE" labels | "No strong warning signs found" |
| Accuracy 89.4%, confidence 99.4%, scam counts, live feeds, "Engine v4.2", telemetry console | Remove. Show only values the system computes |
| FIA, PTA, SBP databases or "sync", "Report to FIA", "Sandbox Isolation", evidence vault | Remove |
| "FIA Helpline 1991" | Cybercrime complaints moved to NCCIA; use **NCCIA helpline 1799** in advice (re-check before release) |
| Receipt "checksum / Mod-97" validation | Only SRS indicators: missing field, inconsistent amount, unusual format, possible edited region |
| Seller account age, reviews, price and reverse-image analysis, IMEI, Instagram | Link format, look-alike domain, reported-sellers list; Daraz, OLX, Facebook only |
| Profile nav item (no screen exists) | Remove |
| Footer "Verified Database", "API Protection" | Keep Help and Privacy only |

Layout faults to fix: the result verdict banner wraps into a narrow column ("DETEC / TED"); the receipt screen's lower content overlaps the footer; Home shows the icon name `receipt_long` as text.

## 6. States still to design
Low and Medium results; register tab; empty uploader and file preview; errors E-01 to E-08; QR before scan, camera denied, no code found; empty history; guest visiting History (prompt to log in); loading and offline.

## 7. Content and accessibility
Plain English, one short sentence per reason. Always show "This is an indication, not a guarantee." Receipt adds "Indicators only, not proof. Resized or compressed images can cause false indicators." Contrast 4.5:1, visible focus, labelled inputs, keyboard usable, `aria-live` for progress and results.

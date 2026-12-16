# ScamShield: UI Batch Prompts
Paste one batch at a time into your AI coding assistant. Review and commit before the next.

**Start every batch with this:**
```
Read docs/rules.md, docs/design.md, docs/ui-prototype-rules.md and docs/architecture.md (sections 3 and 5).
Stack: plain HTML, CSS, JavaScript ES modules. No frameworks. Mobile first from 360px.
If you have Figma access, inspect the node IDs given; otherwise ask me for screenshots.
List the files you will create, then build only this batch.
```
Figma file: https://www.figma.com/design/LlkacP7UvTvpf6bKaF2Bfm/ScamShield-%E2%80%93-FYP-Prototype?node-id=39-2

## Batch 1: Foundation
```
Create css/tokens.css, base.css, components.css; self-hosted font setup; js/components for header, bottom-nav,
back button, buttons, card, risk badge (low/medium/high), disclaimer, toast, demo ribbon; js/api.js with USE_MOCK
and js/mock/. Add pages/styleguide.html showing every component in every state.
```
## Batch 2: Welcome and Login (nodes 39:129, 39:3)
```
Build index.html and pages/login.html. Welcome: logo, name, tagline, Get Started, Log In, Continue as Guest.
Login: tabs Log In / Create Account. Fields: name (sign up only), email, password with show/hide.
Show E-08 on wrong login. No phone, Gmail, biometrics or forgot password.
```
## Batch 3: Home (node 39:481)
```
Build pages/home.html: greeting with the user's name or "Guest"; five cards (Check Message, Upload Screenshot,
Verify Payment Receipt, Scan QR Code, Check Seller Link); recent checks (empty state and guest state);
safety tip. No statistics, live feeds or threat intelligence panels.
```
## Batch 4: Check and Analyzing (nodes 39:193, 39:1575)
```
Build pages/check.html: textarea with 0/2000 counter and paste button; uploader (JPG/PNG, 5 MB) with preview
and remove; Analyze button; errors E-01..E-04, E-07; Analyzing overlay with four steps (reading text,
understanding message, checking warning signs, calculating risk) and Cancel. For typed text skip step 1.
In FYP-I label step 2 "Reading the wording" so it does not claim AI. Deep link ?mode=screenshot.
```
## Batch 5: Result (node 39:877)
```
Build pages/result.html rendering the result JSON from sessionStorage: verdict banner (full width, text must not
wrap into a narrow column), risk badge, score, category, reason cards, message with matchedText highlighted
(build with DOM nodes, not innerHTML), extracted text editable with "Check again", advice, saved status or
"Log in to save", Report button, disclaimer. All three risk levels. Show no AI confidence while aiScore is null.
```
## Batch 6: QR scanner (node 39:1767)
```
Build pages/qr.html: camera view with permission request and denied state, image upload, decoded link as
non-clickable text with copy, risk level, reasons, warning, E-06. Stop the camera on leaving the page.
```
## Batch 7: Receipt and Seller (nodes 39:1183, 39:2055), demo only
```
Build pages/receipt.html and seller.html with mock data and the demo ribbon.
Receipt: uploader, fields (amount, transaction ID, date, time, status), inconsistencies, highlighted region,
risk level, "indicators only, not proof". Fix the overlapping footer.
Seller: link input, E-05 for unsupported domains, warning signs (look-alike domain, on reported list), risk level.
```
## Batch 8: History, Report, Help (node 39:2426)
```
Build pages/history.html: tabs History / Report a scam. History: newest first, search, filter by type and risk,
open, delete with in-page confirmation, empty and guest states. Report form (demo): scam type, description,
optional screenshot. Build help.html explaining Low/Medium/High, each reason, safety tips, privacy note
(images deleted after analysis; text and results saved only for logged-in users).
```
## Batch 9: Polish and audit
```
Check every page against the checklist in ui-prototype-rules.md. Report each failure, then fix.
Search for and remove any: "safe", "FIA", "PTA", "State Bank", accuracy percentages, or dead links.
```
## Later: connect backend
```
Set USE_MOCK false for <endpoint>. Use the contract in architecture.md section 5, send the CSRF token,
map E-codes to messages, handle 401 and 429. Do not change the layout.
```

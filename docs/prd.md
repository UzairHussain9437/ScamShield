# ScamShield: Product Requirements (FYP-I)

Source: SRS v1.0 Draft (IDs below are the SRS IDs). Team: Iftikhar Hussain (018), Muneeb Ahmed Nadeem (042), Uzair Hussain (057). Supervisor: Sir Waqas Ahmed.

## 1. Problem and product
People receive scam SMS/WhatsApp messages, fake payment screenshots, harmful QR codes and doubtful seller links. ScamShield is a web app where a user submits one of these and gets a risk level (Low, Medium, High) with plain-language reasons. It gives indications, never proof.

## 2. Users
| User | Needs |
|---|---|
| Guest | Run checks without an account; results are not saved (FR-UA-05; closes OD-1) |
| Registered user | Checks, history, reporting |
| Project team | Review reports and the reported-sellers list (directly in the database) |

## 3. FYP-I goal (supervisor: 30% complete)
Full UI for all screens, plus **three working core features**.

| Core | Feature | Requirements | Why now |
|---|---|---|---|
| C1 | Message check: rules + URL detection + risk + reasons | FR-IN-01/04/07, FR-RB-01..07, FR-RK-01..04 | Needs no dataset; every other check reuses it |
| C2 | Screenshot check with OCR | FR-IN-02/05/06, FR-OCR-01..05 | Adds Tesseract on top of C1 |
| C3 | QR code scanner (upload and camera) | FR-QR-01..06 | ZXing plus the C1 link checks |

Supporting: register/login (FR-UA-01..06) and history (FR-RK-05/06).

This covers about 37 of the 61 functional requirements. FR-RK-01 is only partly met, because the BERT score arrives in FYP-II.

## 4. Deferred to FYP-II
BERT classification (FR-AI-01..06), receipt analysis (FR-RC), seller verifier (FR-SL), report submission (FR-RK-07), team maintenance (FR-MT). Their screens exist in FYP-I with a visible **"Demo data: coming in FYP-II"** label.

## 5. Out of scope
Native mobile app; reading the user's SMS/WhatsApp; blocking anything; connecting to banks, Easypaisa, JazzCash, Daraz, OLX, Facebook, FIA, NCCIA, PTA or SBP systems; Urdu or Roman Urdu support in this version.

## 6. User stories and acceptance criteria
| Story | Accepted when |
|---|---|
| As a user I paste a message to see if it is risky | "Share your OTP now or your account will be blocked: http://bit.ly/x" gives High with at least 3 reasons |
| As a user I don't want false alarms on real OTP messages | "Your OTP is 4821. Never share it with anyone." does not fire "OTP requested" |
| As a user I upload a screenshot | Extracted text is shown, editable, and can be re-checked; unreadable image shows E-04 |
| As a user I scan a QR code | The decoded link is shown as plain text before anything else; it is never opened; no code shows E-06 |
| As a registered user I see my history | Newest first, search and filter by type and risk, open and delete only my own records |
| As a user I can tell what a result means | Every result says it is an indication, not a guarantee; Low reads "No strong warning signs found" |

## 7. Limits and messages
- Text: 2,000 characters. Image: 5 MB. Types: JPG, PNG.
- Use messages E-01 to E-08 word for word from SRS Table 12.

## 8. Quality targets
Text under 5 s, screenshot under 10 s, QR under 5 s (95% of requests); history of 100 records under 2 s; message check reachable from Home in three steps; current Chrome, Edge, Firefox, Safari; 360 px width upwards.

## 9. Success at FYP-I evaluation
1. `docker compose up` starts the whole system on a clean laptop.
2. All screens are navigable on phone and desktop widths.
3. C1, C2 and C3 work with real input, live.
4. JUnit tests pass for rules, link checks and risk scoring.

## 10. Risks
| Risk | Action |
|---|---|
| Panel expects "AI" in FYP-I | Agree the three features with the supervisor now; state that rules come first and BERT plugs into the same interface |
| SRS Table 1 says backend and features are planned for FYP-II | Update the SRS so it matches this plan |
| OCR fails on poor screenshots | Preprocessing, editable text, clear test images |
| Figma shows features the SRS does not have | Follow `design.md` section 5 |

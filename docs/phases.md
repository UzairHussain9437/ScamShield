# ScamShield: Phases

Weeks count from 14 December 2026. Compress or stretch them to your real FYP-I evaluation date.

Suggested split (swap as you like): **Iftikhar**: front end. **Muneeb**: backend, auth, database, Docker. **Uzair**: rules, OCR, QR, testing.

## FYP-I

| Phase | Week | Work | Done when |
|---|---|---|---|
| 0 Setup | 1 | Repo, folders, Docker Compose, Spring skeleton, health page, fix Figma items (design.md §5), confirm core features with supervisor | `docker compose up` shows a page and `/api/auth/csrf` or a health endpoint answers |
| 1 UI shell | 2 | Tokens, components, Welcome, Login, Home | Screens work at 360 px and 1280 px |
| 2 UI complete | 3–4 | Check, Analyzing, Result, Receipt, QR, Seller, History/Report, Help, all states with mock data | All S-01..S-10 clickable |
| 3 Accounts | 4 | Users table, register, login, logout, CSRF | UC-01, UC-02 pass |
| 4 Core 1: message check | 5–6 | RuleEngine, UrlChecker, RiskScorer, text endpoint, connect result screen | PRD acceptance examples pass; JUnit green |
| 5 Core 2: screenshot | 7 | Upload validation, preprocessing, Tess4J, editable text | 10 sample screenshots tried, results recorded |
| 6 Core 3: QR | 8 | ZXing upload and camera scanning, link checks | Test QR set passes |
| 7 History | 9 | Save, list, search, filter, open, delete | Users cannot see each other's records |
| 8 Test and demo | 10 | Selenium for main flows, bug fixing, README, demo script, update SRS | Runs on a clean machine |

Phases 3 and 4 can run in parallel with the UI because `architecture.md` §5 fixes the API shape.

**If time runs short:** drop camera scanning (keep QR upload), then history search and filters. Keep the three core features.

## FYP-II
| Phase | Work |
|---|---|
| 9 | Choose dataset (OD-2), fine-tune BERT, `ml-service`, report precision, recall, F1 |
| 10 | Receipt analysis with OCR and OpenCV (OD-6) |
| 11 | Seller verifier, reports, reported-sellers approval (OD-5) |
| 12 | Blend AI and rule scores, benchmarks, HTTPS deployment, user testing, final report |

Start collecting sample receipts (with permission, details masked) and looking at datasets during FYP-I.

## Demo script (FYP-I)
1. `docker compose up`, open the app on laptop and narrow window.
2. Guest checks a scam message, then a genuine OTP message.
3. Register, upload a screenshot, correct the text, re-check.
4. Scan a QR code and show the link is not opened.
5. Open history, filter, delete.
6. Show JUnit results and the labelled FYP-II screens.

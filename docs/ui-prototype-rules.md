# ScamShield: UI Prototype Rules
Applies to the front-end stage (phases 1–2), before the backend is connected.

## Build
1. Plain HTML, CSS and ES modules. No framework or build step. Served by the `web` container.
2. Follow `design.md`: tokens, components, screen list, and the section 5 changes. Where Figma and section 5 differ, section 5 wins.
3. Figma's exported code is React with Tailwind and absolute positioning. Use it only to read sizes and colours; rebuild with flexbox and grid.
4. Export the logo and icons from Figma into `assets/`. Do not link Figma asset URLs; they expire.
5. Header, bottom nav, risk badge, uploader and disclaimer are shared components. Never copy their markup between pages.

## Data
6. Mock data lives in `js/mock/` and has the same JSON shape as `architecture.md` §5.
7. `js/api.js` has `const USE_MOCK = true`; switching it off per endpoint connects the real backend.
8. Screens for FYP-II features show the "Demo data: coming in FYP-II" ribbon.
9. Sample content is fictional: no real phone numbers, account numbers or people.

## Behaviour
10. Every button and link does something or is removed.
11. Each screen has its default, loading, empty and error states. Add `?state=high|medium|low|empty|error` for demos while mocks are on.
12. Client checks show E-01 to E-03 before sending.
13. The Analyzing overlay shows while the request is pending and has a Cancel button (`AbortController`). Do not add fake delays or fake log lines once the real API is on.

## Review checklist per screen
- [ ] Matches the Figma look
- [ ] Works at 360, 768 and 1280 px without sideways scrolling
- [ ] Keyboard and focus work; inputs labelled
- [ ] Risk shown with text and icon, not colour alone
- [ ] No unsupported claims
- [ ] No console errors

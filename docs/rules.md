# ScamShield: Project Rules
For every developer and AI assistant. Read `prd.md`, `architecture.md` and `design.md` first.

## Scope and stack
1. Use only the stack in `architecture.md`. No React, Angular, Vue, Tailwind, Bootstrap or TypeScript.
2. Build only what the current phase in `phases.md` asks for.
3. Order of authority: SRS, then these docs, then Figma. Ask when they conflict.
4. Never invent statistics, integrations or capabilities.

## Product safety
5. Never open, fetch, resolve or make clickable any submitted link.
6. Never label anything "safe" or "genuine".
7. Every result shows the disclaimer. Seller results are warning signs, not accusations.
8. Never ask users for an OTP, PIN or card number.

## Security and privacy
9. Validate everything on the server, including real file type and size.
10. Delete uploaded images in a `finally` block. Never log message text, images or passwords.
11. No secrets in Git. `.env` is ignored.
12. Every history query is scoped to the logged-in user.
13. Use `textContent` for user-supplied or OCR text.

## Java
14. Layers: controller → service → repository. No logic in controllers, no entities in API responses (use record DTOs).
15. Constructor injection. One global `@RestControllerAdvice` for errors with E-codes.
16. Analyzers sit behind interfaces. Rules, keywords and weights live in `rules.yml`.
17. Schema changes only through new Flyway files (`V2__...sql`). Never edit an applied one.

## Front end
18. Semantic HTML; colours and spacing only from `tokens.css`; no inline styles.
19. All requests go through `js/api.js`. Classes in kebab-case, variables in camelCase.
20. Mobile first; test at 360 px.

## Testing
21. Each rule has a matching and a non-matching test. Each FYP-I requirement has at least one test case (QA-T-01), named with its ID.
22. Use made-up data only in tests and demos.

## Git
23. `main` always runs. Work on `feature/<name>`; merge by pull request reviewed by one teammate.
24. Small commits, for example `feat(rules): detect OTP requests (FR-RB-01)`.

## Done means
Works in Docker, handles errors, responsive, tested, reviewed, docs updated.

## AI assistants
Make small changes, list the files you will touch, do not add dependencies without saying why, and do not claim something works unless you ran it. Every team member must be able to explain the code in the viva.

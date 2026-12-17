# ScamShield
1. Install Docker Desktop and Git.
2. Copy `.env.example` to `.env` and change the passwords.
3. `docker compose up --build`
4. Open http://localhost:8080 — you should see the ScamShield welcome screen. Backend check: http://localhost:8080/api/health shows {"status":"UP"}.

Plan and rules are in `docs/`.

# ScamShield: Architecture

## 1. Tech stack (from SRS CON-01)
| Layer | Choice |
|---|---|
| Front end | HTML, CSS, vanilla JavaScript (ES modules, no framework, no build step) |
| Backend | Java 21, Spring Boot 4.1.x (Web MVC, Security, Data JPA, Validation), Maven |
| Database | MySQL 8.4, Flyway migrations |
| OCR | Tesseract through Tess4J |
| QR | ZXing |
| AI (FYP-II) | BERT with Hugging Face Transformers |
| Image checks (FYP-II) | OpenCV |
| Testing | JUnit 5, Selenium |
| Delivery | Docker Compose, Nginx, Git/GitHub |

Additions not named in the SRS (confirm with supervisor and add to it): Docker, Nginx, Flyway, and a Python FastAPI service for BERT.

## 2. System view
```mermaid
flowchart LR
  B["Browser"] -->|HTTP/HTTPS| N["web: Nginx + static UI"]
  N -->|/api| S["backend: Spring Boot"]
  S -->|JDBC| D[("db: MySQL")]
  S --> T["Tesseract (in backend image)"]
  S --> Z["ZXing (library)"]
  S -.->|FYP-II| M["ml: FastAPI + BERT"]
```
Only `web` is exposed to users. Decision for OD-4: BERT runs as a separate internal container, because Hugging Face is Python-first.

## 3. Folder structure
```
scamshield/
├── docker-compose.yml
├── .env.example
├── .gitignore
├── README.md
├── docs/                      # these .md files and the SRS
├── docker/nginx/default.conf
├── frontend/
│   ├── index.html             # S-01 Welcome
│   ├── pages/
│   │   ├── login.html         # S-02
│   │   ├── home.html          # S-03
│   │   ├── check.html         # S-04, S-05 (analyzing overlay)
│   │   ├── result.html        # S-06
│   │   ├── receipt.html       # S-07
│   │   ├── qr.html            # S-08
│   │   ├── seller.html        # S-09
│   │   ├── history.html       # S-10 (history + report tabs)
│   │   └── help.html
│   ├── css/  tokens.css  base.css  components.css  pages/
│   ├── js/
│   │   ├── api.js             # all fetch calls
│   │   ├── components/        # header, bottom-nav, risk-badge, uploader, analyzing
│   │   ├── pages/             # one file per page
│   │   └── mock/              # demo data for FYP-II screens
│   └── assets/  icons/  img/  fonts/
├── backend/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/
│       ├── main/java/pk/scamshield/
│       │   ├── ScamShieldApplication.java
│       │   ├── config/        # security, app properties
│       │   ├── common/        # error handling, file validation
│       │   ├── auth/          # controller, service, repository, entity, dto
│       │   ├── analysis/      # controller, service, RiskScorer, dto
│       │   │   ├── rules/     # RuleEngine, UrlChecker
│       │   │   ├── ocr/       # OcrEngine, TesseractOcrEngine
│       │   │   ├── qr/        # QrDecoder, ZxingQrDecoder
│       │   │   ├── classifier/# MessageClassifier, NoOpClassifier
│       │   │   ├── receipt/   # FYP-II
│       │   │   └── seller/    # FYP-II
│       │   ├── history/
│       │   └── report/        # FYP-II
│       ├── main/resources/  application.yml  rules.yml  db/migration/
│       └── test/java/pk/scamshield/
├── ml-service/                # FYP-II: Dockerfile, app/, models/ (not in Git)
└── e2e/                       # Selenium tests
```

## 4. Analysis pipeline
```
text ──────────────────────────────┐
screenshot → validate → OCR ───────┼→ clean → RuleEngine + UrlChecker → [Classifier] → RiskScorer → response → save if logged in
QR image  → validate → ZXing decode┘
```
Analyzers sit behind interfaces (`OcrEngine`, `QrDecoder`, `MessageClassifier`) and all return `Indicator(code, text, explanation, weight, matchedText)` (QA-M-01, QA-E-01).

### Risk scoring (proposed answer to OD-3 for FYP-I; tune with tests)
| Code | Indicator | Weight |
|---|---|---|
| OTP_REQUEST | OTP requested | 40 |
| SUSPICIOUS_LINK | Suspicious link characteristics | 30 |
| BANK_IMPERSONATION | Possible bank impersonation | 20 |
| URGENT_THREAT | Urgent language / account threat | 20 |
| PAYMENT_OR_LOGIN_LINK | Link leads to a payment or login page | 20 |

Score = sum, capped at 100. **High ≥ 60, Medium 30–59, Low below 30.** In FYP-II the BERT score is blended in.

Rule notes: OTP detection must look for a *request* (share, send, enter, reply with) and ignore warnings ("never share"). Link checks: known shorteners, IP-address host, plain HTTP, look-alike or brand name on an unofficial domain, punycode, `@` in the URL. **Links are parsed as text and never fetched** (FR-RB-07), and no DNS or WHOIS lookups are made.

## 5. API
| Method and path | Auth | Phase |
|---|---|---|
| GET `/api/auth/csrf`, POST `/api/auth/register`, `/login`, `/logout`, GET `/api/auth/me` | public | FYP-I |
| POST `/api/analyses/text` `{ "text": "..." }` | optional | FYP-I |
| POST `/api/analyses/screenshot`, `/qr` (multipart `file`) | optional | FYP-I |
| GET `/api/history?q=&type=&risk=&page=`, GET/DELETE `/api/history/{id}` | required | FYP-I |
| POST `/api/analyses/receipt`, `/seller`, POST `/api/reports` | per SRS | FYP-II |

Result:
```json
{ "id": 12, "saved": true, "inputType": "SCREENSHOT", "riskLevel": "HIGH", "score": 90,
  "verdict": "SCAM", "category": "OTP phishing", "aiScore": null,
  "indicators": [{ "code": "OTP_REQUEST", "text": "OTP requested",
                   "explanation": "Banks do not ask for your OTP in a message.", "matchedText": "share your OTP" }],
  "extractedText": "...", "qrContent": null, "advice": "Do not reply or click. Call your bank on its official number." }
```
Verdict: High = `SCAM`, Medium = `SUSPICIOUS`, Low = `NO_STRONG_SIGNS`.
Errors: `{ "code": "E-03", "message": "This image is too large. Please upload a smaller one." }`

Camera scanning: the browser captures a frame and posts it to `/api/analyses/qr`, sending the next only after the reply arrives. Camera frames with no QR code are not an error or a history entry. Nginx rate limits must allow for this.

## 6. Database
| Table | Columns |
|---|---|
| users | user_id, name, email (unique), password_hash, created_at |
| analysis_history | analysis_id, user_id FK, input_type, extracted_text, verdict, risk_level, score, ai_score NULL, category, indicators JSON, created_at |
| reports (FYP-II) | report_id, user_id FK, scam_type, description, screenshot_path NULL, status, created_at |
| reported_sellers (FYP-II) | seller_id, normalized_url (unique), platform, report_id NULL, approved_at |

Images are deleted after analysis (SEC-05).

## 7. Security
BCrypt passwords; session cookie (HttpOnly, SameSite=Lax, 24 h inactivity) with CSRF token; history queries always filtered by the session user; check file magic bytes, size and pixel dimensions; never log message text or images; JPA only; escape all output (`textContent`, never `innerHTML` for user data); secrets in `.env`; rate limit at Nginx. HTTPS is required for any deployment (SEC-02); set the cookie `Secure` flag there. Browsers allow the camera only on `localhost` or HTTPS, so phone testing over a LAN IP needs HTTPS.

## 8. Docker

### docker-compose.yml
```yaml
services:
  web:
    image: nginx:1.28-alpine
    ports: ["8080:80"]
    volumes:
      - ./frontend:/usr/share/nginx/html:ro
      - ./docker/nginx/default.conf:/etc/nginx/conf.d/default.conf:ro
    depends_on: [backend]

  backend:
    build: ./backend
    environment:
      SPRING_DATASOURCE_URL: jdbc:mysql://db:3306/${DB_NAME}
      SPRING_DATASOURCE_USERNAME: ${DB_USER}
      SPRING_DATASOURCE_PASSWORD: ${DB_PASSWORD}
    depends_on:
      db:
        condition: service_healthy

  db:
    image: mysql:8.4
    environment:
      MYSQL_DATABASE: ${DB_NAME}
      MYSQL_USER: ${DB_USER}
      MYSQL_PASSWORD: ${DB_PASSWORD}
      MYSQL_ROOT_PASSWORD: ${DB_ROOT_PASSWORD}
    volumes: ["db_data:/var/lib/mysql"]
    healthcheck:
      test: ["CMD-SHELL", "mysqladmin ping -h 127.0.0.1 -u$$MYSQL_USER -p$$MYSQL_PASSWORD"]
      interval: 5s
      timeout: 5s
      retries: 30

volumes:
  db_data:
```

### backend/Dockerfile
```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

FROM eclipse-temurin:21-jre-noble
RUN apt-get update && apt-get install -y --no-install-recommends \
    tesseract-ocr tesseract-ocr-eng libtesseract-dev && rm -rf /var/lib/apt/lists/*
ENV TESSDATA_PREFIX=/usr/share/tesseract-ocr/5/tessdata
WORKDIR /app
RUN useradd --system app
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### docker/nginx/default.conf
```nginx
limit_req_zone $binary_remote_addr zone=api:10m rate=5r/s;

server {
    listen 80;
    root /usr/share/nginx/html;
    index index.html;
    client_max_body_size 6m;

    location /api/ {
        limit_req zone=api burst=20 nodelay;
        limit_req_status 429;
        proxy_pass http://backend:8080;
        proxy_set_header Host $http_host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
    location / { try_files $uri $uri/ =404; }
}
```

### .env.example
```
DB_NAME=scamshield
DB_USER=scamshield
DB_PASSWORD=change_me
DB_ROOT_PASSWORD=change_me_too
```

Run: `cp .env.example .env`, set passwords, `docker compose up --build`, open http://localhost:8080.

Maven dependencies to include: the Spring Boot 4 starters for web MVC, security, data JPA, validation, Flyway and test; `flyway-mysql`; `mysql-connector-j`; `net.sourceforge.tess4j:tess4j`; `com.google.zxing:core` and `javase`. Generate the base `pom.xml` from start.spring.io.

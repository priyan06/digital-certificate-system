# Digital Certificate Request, Approval, Signature & Verification System

A production-ready college **Digital Certificate Request, Approval, Two-Staff Sequential Signature, Issuance & Public Verification System** built with:

- **Backend:** Java 21, Spring Boot 3.4.5, Spring Security 6, Spring Data JPA / Hibernate, Flyway, MySQL 8, Thymeleaf, ZXing (QR Codes), OpenHTMLtoPDF (PDF generation), Spring `RestClient`
- **Frontend:** Pure HTML5, CSS3, Vanilla JavaScript (ES6+), Fetch API, HTML5 Canvas Charts & Signature Pad (zero frontend frameworks)
- **Email Provider:** **Resend REST API** exclusively over HTTPS (`NO SMTP`)

---

## Key Features

1. **Single Administrator Account** configured via `application.yml` / environment variables (no admin registration page).
2. **Admin-Created Student Accounts** with auto-generated strong temporary passwords, Resend welcome email, and mandatory first-login password change.
3. **15 Predefined Read-Only Certificate Templates** seeded automatically via Flyway (`V2__seed_certificate_templates.sql`):
   - Bonafide, Course Completion, Character, Conduct, Transfer, Course Pursuing, Medium of Instruction, English Proficiency, No Due, Internship Permission, Internship Completion, Attendance, Fee Payment, Academic Performance, Student Identification.
4. **Strict Sequential Two-Signature Workflow**:
   - `SUBMITTED` → `UNDER_REVIEW` → `AWAITING_FIRST_SIGNATURE` → `AWAITING_SECOND_SIGNATURE` → `AWAITING_FINAL_ISSUANCE` → `ISSUED`
   - Second signatory **never** receives an email before the first signatory approves.
   - Rejection by either signatory stops the workflow immediately, invalidates all unused signing tokens, marks the request read-only, and logs the rejection reason into the request communication history.
   - **Content Version Locking:** After the first staff signature is captured, certificate content and signatory assignments are locked against edits.
5. **Standalone Token-Gated Staff Signing Page (`/sign?token=...`)**:
   - No staff login/account required.
   - Only SHA-256 token hashes are stored in MySQL; tokens are single-use and expiring.
   - Handwritten signature capture using an HTML5 Canvas Signature Pad (mouse & touch).
6. **Exact Preview-to-PDF Rendering** via shared Thymeleaf template + OpenHTMLtoPDF + ZXing embedded QR code.
7. **Request-Specific Chat & Visual Audit Timeline** (automatically read-only on rejected requests).
8. **Public Certificate Verification (`/verify`)**:
   - Verify via QR code URL or manual certificate number entry — no login required.
   - Displays `VALID`, `REVOKED`, or `INVALID CERTIFICATE`.
   - Strictly filters out personal contact info, comments, chat, and tokens.
9. **Resend API Email Integration** (Zero SMTP):
   - Idempotency keys, DB delivery history, controlled automatic retries for transient failures, webhook endpoint (`/api/webhooks/resend`), and Admin Email Configuration UI (never exposes API key).
10. **Certificate Revocation** with immediate update to public QR verification status.

---

## Local Setup (Windows / Linux / macOS)

### Prerequisites
- **Java 21** (e.g., `C:\Program Files\Java\jdk-21.0.12.1`)
- **MySQL 8**
- **Maven 3.9+**

### 1. Create the MySQL database
```sql
CREATE DATABASE cert_system CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2. Configure Environment Variables
Copy `.env.example` to `.env` and fill in your values:
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- `ADMIN_NAME`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD_HASH` (recommended BCrypt hash) or `ADMIN_PASSWORD` (for local dev)
- `RESEND_API_KEY`, `RESEND_FROM_EMAIL`, `RESEND_FROM_NAME`
- `APP_BASE_URL` (used in signing emails and QR verification links)

### 3. Build & Run Tests
```bash
# On Windows PowerShell if JAVA_HOME is not yet pointing to JDK 21:
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.12.1"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

mvn clean verify
```

### 4. Start the Application
```bash
mvn spring-boot:run
```
Flyway will automatically create all 15 normalized MySQL tables and seed the 15 predefined certificate templates on first startup.

- Landing Page: `http://localhost:8080/`
- Login Page: `http://localhost:8080/login`
- Admin Dashboard: `http://localhost:8080/admin`
- Student Dashboard: `http://localhost:8080/student`
- Public Verification: `http://localhost:8080/verify`

---

## Docker Compose Deployment

```bash
cp .env.example .env
# Edit .env with strong secrets and your Resend API key
docker compose up --build -d
```

---

## Resend Setup (Domain & API Key)

1. Sign up at [resend.com](https://resend.com).
2. Add and verify your college domain under **Domains** (add the SPF/DKIM DNS records shown by Resend).
3. Create an API key under **API Keys** and set `RESEND_API_KEY` in your environment.
4. Set `RESEND_FROM_EMAIL` to an address on your verified domain (e.g., `certificates@yourdomain.edu`).
5. Optional: Configure a Resend Webhook pointing to `https://your-domain/api/webhooks/resend` for `email.delivered` and `email.bounced` status updates.
6. Use **Admin Dashboard → Email Configuration → Test Resend Connectivity / Send Test Email** to confirm setup.

---

## Running Automated Tests

The test suite uses H2 in MySQL compatibility mode (no external MySQL required to run `mvn test`) and verifies:
- Single admin & student authentication and role-based authorization
- Full 2-staff sequential signature happy path + PDF/QR generation + issuance
- First signatory rejection stops workflow (second signatory never receives email)
- Second signatory rejection prevents certificate issuance
- Duplicate signing attempt blocked
- Expired and invalid signing tokens denied
- Content modification after first signature blocked (version locking)
- Student isolation (student cannot access another student's request)
- Rejected requests are read-only (chat replies blocked)
- Certificate revocation immediately reflects `REVOKED` on public verification
- Public verification privacy filtering

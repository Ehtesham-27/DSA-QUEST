# QUESTDSA — Gamified DSA Mastery & 1v1 Code Battles Platform

QUESTDSA is a full-stack Data Structures and Algorithms (DSA) learning, adaptive planning, and competitive coding platform built with React, TypeScript, Spring Boot, and MySQL.

---

## Features

- **403-Question DSA Catalog**: Covers **28 core topics** and **29 algorithmic patterns** across `Easy`, `Medium`, and `Hard` difficulty tiers with key hints and direct problem links.
- **Hybrid Personalized Roadmap**: Generates deterministic schedules across **15, 30, 45, 60, 90, or custom day durations**, with adaptive replanning proposals based on your current pace.
- **Dynamic Daily Missions**: Syncs daily question targets with your active personalized roadmap while preserving completed problems when switching durations.
- **Progress Tracking, Notes & Revision Room**: Track problem statuses (`Not Started`, `In Progress`, `Done`), save study notes, flag questions for reattempt, and schedule spaced-repetition revisions.
- **Focus Timer**: Built-in deep-work study timer linked to problems and logged in daily activity.
- **Gamification & Analytics**: Server-authoritative XP awards (with idempotency keys), levels, 9 unlockable achievement badges, timezone-aware streaks, and interactive progress charts.
- **1v1 Code Battles Arena**: Ranked matchmaking queue and private friend challenges supporting **Java**, **Python**, **C++**, and **JavaScript** (`mock` provider for offline dev or **Judge0 CE**), correctness-first scoring, server-side hidden test isolation, and **Elo ratings**.
- **Authentication & Security**: Email/password auth (BCrypt work factor 12), optional Google Sign-In (ID-token verification), short-lived in-memory JWT access tokens, rotating SHA-256 hashed `HttpOnly` refresh cookies, and login rate limiting.

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Frontend** | React 19, TypeScript, Vite 8, Tailwind CSS v4, React Router 7, Framer Motion, Recharts, Lucide React, IndexedDB (`idb`) |
| **Backend** | Java 21, Spring Boot 3.4.2, Spring Security, Spring Data JPA, Maven, JJWT 0.12.6, Flyway |
| **Database** | MySQL 8 |
| **Execution Engine** | Pluggable `CodeExecutionProvider` (`mock` for local offline dev, `judge0` for live execution) |

---

## Architecture Overview

```text
questdsa/
├── src/                        # React + TypeScript SPA frontend
│   ├── components/             # Layout, route guards, UI components, Google Sign-In
│   ├── state/                  # State initialization and reducer
│   ├── hooks/                  # AuthProvider (in-memory JWT) & AppProvider state
│   ├── pages/                  # Dashboard, Roadmap, Missions, Questions, Revision, Analytics, Battles
│   └── services/api/           # Typed REST API client with single-flight token refresh
├── backend/                    # Spring Boot 3.4.2 REST API
│   ├── src/main/java/          # Controllers, Services, Security (JWT/Google/Rate Limit), Battle Engine
│   └── src/main/resources/
│       ├── application.yml     # Shared non-secret defaults
│       ├── application-dev.yml # Local dev profile configuration
│       ├── application-prod.yml# Strict fail-secure production configuration
│       └── db/migration/       # Flyway SQL schema & seed migrations (V1–V8)
├── docs/                       # Local setup & security documentation
├── scripts/                    # Catalog utilities and roadmap smoke test
└── .env.example                # Environment variable template (placeholders only)
```

---

The catalog source is `DSA_Complete_Roadmap.xlsx`. With Python and `openpyxl` installed, run `python scripts/audit_catalog.py` to inspect it and `python scripts/update_initial_data.py` to refresh the frontend data. Review the generated diff before committing. Backend catalog changes go in a new Flyway migration. Keep applied SQL files unchanged.

## Prerequisites

- **Java Development Kit (JDK)**: 21+
- **Apache Maven**: 3.9+
- **Node.js & npm**: Node 20+ & npm 10+
- **MySQL**: 8.0+ running locally on port `3306`

---

## Environment Variables

Copy `.env.example` to `.env` for local frontend settings:

```bash
cp .env.example .env
```

> **Security Rule:** Never commit `.env` files, and never place backend secrets (`JWT_SECRET`, `DB_PASSWORD`, `JUDGE0_API_KEY`) into `VITE_*` variables because `VITE_*` values are bundled into client-side JavaScript.

| Variable | Scope | Required in `dev` | Required in `prod` | Description |
|---|---|:---:|:---:|---|
| `VITE_API_URL` | Frontend `.env` | Yes | Yes | Backend API base URL (e.g. `http://localhost:8080`) |
| `VITE_GOOGLE_CLIENT_ID` | Frontend `.env` | Optional | Yes | Public Google OAuth 2.0 Client ID for browser Sign-In |
| `JWT_SECRET` | Backend OS Env | Yes | Yes | 256-bit+ (32+ chars) HMAC signing secret |
| `GOOGLE_CLIENT_ID` | Backend OS Env | Optional | Yes | Google OAuth Client ID for backend ID-token audience validation |
| `DB_HOST` | Backend OS Env | Optional (`localhost`) | Yes | MySQL host |
| `DB_PORT` | Backend OS Env | Optional (`3306`) | Optional (`3306`) | MySQL port |
| `DB_NAME` | Backend OS Env | Optional (`questdsa_db`) | Yes | MySQL database name |
| `DB_USERNAME` | Backend OS Env | Optional (`root`) | Yes | MySQL username |
| `DB_PASSWORD` | Backend OS Env | Optional | Yes | MySQL password |
| `CORS_ALLOWED_ORIGINS` | Backend OS Env | Optional | Yes | Comma-separated allowed frontend origins |
| `CODE_EXECUTION_PROVIDER` | Backend OS Env | Optional (`mock`) | Optional | `mock` (offline dev) or `judge0` (real execution) |
| `JUDGE0_API_URL` | Backend OS Env | Optional | If `judge0` | Judge0 API base URL |
| `JUDGE0_API_KEY` | Backend OS Env | Optional | If RapidAPI | Judge0 / RapidAPI auth key |
| `SERVER_PORT` | Backend OS Env | Optional (`8080`) | Optional (`8080`) | Spring Boot HTTP port |

---

## Database Setup

1. Start **MySQL 8** locally on `localhost:3306`.
2. In the `dev` profile, Hibernate validates schema against **Flyway** (`V1`–`V8`), which automatically creates `questdsa_db` (`createDatabaseIfNotExist=true`) and seeds all 403 questions, 28 topics, 29 patterns, achievements, and battle problems on first boot.
3. In the `prod` profile, pre-create the target database schema cleanly and supply `DB_HOST`, `DB_NAME`, `DB_USERNAME`, and `DB_PASSWORD` via OS environment variables (`createDatabaseIfNotExist=false`, `useSSL=true`).

---

## Quick Start & Running Locally

For detailed multi-terminal setup and profile safeguards, see the **[Local Development Setup Guide](docs/LOCAL_DEVELOPMENT_SETUP.md)**.

### 1. Install Frontend Dependencies

```bash
npm install
```

### 2. Start MySQL

Ensure MySQL is running on `localhost:3306`.

### 3. Start Backend (`dev` profile)

```powershell
$env:JWT_SECRET = "YOUR_JWT_SECRET_MIN_32_CHARS"
$env:GOOGLE_CLIENT_ID = "YOUR_GOOGLE_CLIENT_ID"
cd backend
mvn spring-boot:run
```

> `spring-boot-maven-plugin` activates the `dev` profile by default and starts the API at `http://localhost:8080`. The application fails safely if `JWT_SECRET` is missing or under 32 characters.

### 4. Start Frontend

From the repository root:

```powershell
npm run dev
```

Open `http://localhost:5173`.

### Production Profile Note

Production startups require explicit `prod` profile activation (`-Dspring.profiles.active=prod`) and refuse to boot if `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, or `GOOGLE_CLIENT_ID` are missing, weak, or set to template placeholders.

---

## Verification & Testing

- **Frontend Production Build:** `npm run build`
- **Frontend Linter:** `npm run lint`
- **Backend Tests** (requires local MySQL on port `3306`):
  ```bash
  cd backend
  mvn test
  ```

---

## Contributing

1. Fork the repository and create a feature branch (`git checkout -b feature/your-feature`).
2. Keep changes focused and run `npm run build` and `cd backend && mvn test` before opening a pull request.
3. Never commit `.env` files, personal machine paths, database credentials, API keys, or temporary logs.
4. Open a pull request describing your changes and how they were verified.

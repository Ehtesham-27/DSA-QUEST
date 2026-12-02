# QUESTDSA — Local Development & Profile Setup Guide

This document defines the verified procedure for running the QUESTDSA application locally, configuring environments securely, and avoiding common pitfalls such as port duplication or credential leakage.

---

## 1. Architecture & Profile Security

The Spring Boot backend enforces a **fail-secure** profile activation model:

| Profile | Target Environment | Behavior & Safeguards |
| :--- | :--- | :--- |
| **`dev`** | Local Developer Machine | Safe development defaults permitted for local MySQL at `localhost:3306`, `Lax` cookies, HTTP. Explicitly selected via `mvn spring-boot:run`. Still requires `JWT_SECRET` via environment variable. |
| **`prod`** | Production Deployment | **Strict Zero-Fallback:** Refuses to boot if `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, or `GOOGLE_CLIENT_ID` are missing, blank, weak (< 256 bits), or equal to dev placeholders. Enforces SSL and `SameSite=None; Secure=true`. |
| **None / Empty** | Misconfigured Boot | **Immediate Startup Abort:** Refuses to run without an explicit active profile to prevent silent assumption of development defaults in production. |
| **`prod,dev`** | Invalid Combination | **Immediate Startup Abort:** Conflicting profiles are strictly prohibited. |

---

## 2. Prerequisites

- **Java Development Kit:** JDK 21 (verified compatible with Spring Boot 3.4.2)
- **Apache Maven:** 3.9+
- **Node.js & npm:** Node 20+ & npm 10+
- **MySQL:** 8.0+ running on `localhost:3306` with database `questdsa_db`

---

## 3. Starting Services in Separate Terminals

Local development runs across 3 separate terminal sessions. Follow this order:

### Terminal 1: MySQL Database

Start the local MySQL daemon or ensure the Windows MySQL service is active:

```powershell
# If using standalone portable MySQL:
& "<path-to-mysql-bin>\mysqld.exe" --datadir="<path-to-mysql-data>" --console

# Or if running as a Windows Service:
net start MySQL80
```

**Verify MySQL is listening on port 3306:**
```powershell
netstat -ano | findstr :3306
```

---

### Terminal 2: Spring Boot Backend

The backend reads `JWT_SECRET` and `GOOGLE_CLIENT_ID` from the environment. To configure them for your session without hardcoding or tracking secrets in Git:

```powershell
# Set required environment variables in the current PowerShell terminal session memory:
$env:JWT_SECRET = "<your-256-bit-jwt-secret>"
$env:GOOGLE_CLIENT_ID = "<your-google-oauth-client-id>.apps.googleusercontent.com"

# From the repository root, navigate to the backend directory and run:
cd backend
mvn spring-boot:run
```

*Note:* `spring-boot-maven-plugin` is pre-configured to activate the `dev` profile. The backend will boot at `http://localhost:8080`.

**Verify Backend is listening on port 8080:**
```powershell
netstat -ano | findstr :8080
```

---

### Terminal 3: React Frontend (Vite)

Before launching Vite, verify whether an existing Vite development server is already running to avoid creating duplicate processes on port 5174:

```powershell
# Check if port 5173 is already in use:
netstat -ano | findstr :5173
```

- **If port 5173 is already listening:** Do **not** launch a new server. An existing Vite instance is already active and serving `http://localhost:5173`. Simply refresh your browser tab.
- **If port 5173 is free:** Start the development server:

```powershell
# From the repository root:
npm run dev
```

The frontend will start at `http://localhost:5173`.

---

## 4. Environment Variables Reference

| Variable | Location | Scope | Required In Prod | Purpose |
| :--- | :--- | :--- | :---: | :--- |
| `VITE_API_URL` | Frontend `.env` | Frontend | Yes | Base URL of backend REST API (`http://localhost:8080` in dev). |
| `VITE_GOOGLE_CLIENT_ID` | Frontend `.env` | Frontend | Yes | Public Google OAuth 2.0 Client ID for Google Identity Services button. |
| `GOOGLE_CLIENT_ID` | OS Environment | Backend | Yes | Client ID used by backend token verifier to validate token audience (`aud`). |
| `DB_USERNAME` | OS Environment | Backend | Yes | Database username (defaults to `root` only in `dev`). |
| `DB_PASSWORD` | OS Environment | Backend | Yes | Database password (defaults to blank only in `dev`). |
| `JWT_SECRET` | OS Environment | Backend | Yes | 256-bit+ HMAC-SHA secret (required in both `dev` and `prod`). |
| `SERVER_PORT` | OS Environment | Backend | Optional | Port for Spring Boot (defaults to `8080`). |

---

## 5. Security Rules for Development

1. **Never commit `.env` files:** The root `.env` file is ignored by `.gitignore`. Only `.env.example` with non-sensitive placeholders is tracked.
2. **Never put backend secrets in `VITE_` variables:** Variables prefixed with `VITE_` are baked into client-side JS bundles. Never store `JWT_SECRET` or `DB_PASSWORD` in `VITE_` variables.
3. **Never create launchers with hardcoded secrets:** Scripts, `.bat`, or `.ps1` files must not contain database passwords or private keys. Use session-scoped environment variables or local untracked `.env` files.
4. **Google Cloud Console Whitelisting:** For Google Sign-In to function locally, ensure `http://localhost:5173` is listed under **Authorized JavaScript origins** in Google Cloud Console for the client ID.

# QuestDSA

QuestDSA helps you plan daily data structures and algorithms practice, track solutions and notes, schedule reviews, and play one-on-one coding battles. The catalog includes 403 problems across 28 topics and 29 patterns.

The React and TypeScript frontend lives in [src](src/). The [Spring Boot API](backend/) uses MySQL and Flyway. The browser also uses IndexedDB for legacy profiles and migration.

## Run locally

Use Node.js 22.12 or newer, npm, JDK 21, Maven 3.9 and MySQL 8. Start MySQL before the API.

### API

In a PowerShell terminal at the repository root, generate a development signing secret for this session and start the API.

```powershell
$env:JWT_SECRET = node -e "console.log(require('node:crypto').randomBytes(64).toString('base64'))"
Set-Location backend
mvn spring-boot:run
```

Maven selects the `dev` profile. The API listens on port 8080. The default database is `questdsa_db` at `localhost:3306`, using `root` with an empty password. Set `DB_USERNAME`, `DB_PASSWORD`, `DB_HOST`, `DB_PORT` or `DB_NAME` in the API terminal before startup to override these defaults. The development connection can create the database if the account has permission. Flyway applies [schema and seed migrations](backend/src/main/resources/db/migration/).

### Web app

In a second terminal at the repository root, copy [.env.example](.env.example) to `.env` if you have no local configuration yet.

```powershell
if (!(Test-Path .env)) { Copy-Item .env.example .env }
npm ci
npm run dev
```

Open [localhost:5173](http://localhost:5173). If Vite uses another port, add its origin to `CORS_ALLOWED_ORIGINS` in the API environment. If you change `SERVER_PORT`, update `VITE_API_URL` too.

## Configuration

Only public browser settings belong in `VITE_*` variables. Supply backend settings through the environment of the Java process.

- **Google sign-in** uses the same OAuth client ID in `VITE_GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_ID`. Both are optional for local password sign-in.
- **Code battles** use the mock execution provider by default. For Judge0 set `CODE_EXECUTION_PROVIDER=judge0` and configure `JUDGE0_API_URL`, `JUDGE0_API_KEY` and `JUDGE0_RAPIDAPI_HOST` for your endpoint.
- **Production** requires an existing database. Run the packaged JAR with `SPRING_PROFILES_ACTIVE=prod`, set `DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS`, `GOOGLE_CLIENT_ID` and a private `JWT_SECRET` of at least 32 characters. Keep the signing secret stable across restarts. The app rejects an empty profile or simultaneous `dev` and `prod` profiles. See [production configuration](backend/src/main/resources/application-prod.yml) and [startup checks](backend/src/main/java/com/questdsa/config/ProductionSecurityValidator.java).

## Verification

| Working directory | Command | Purpose |
| --- | --- | --- |
| Root | `npm run lint` | Check frontend code |
| Root | `npm run build` | Type-check and build the web app into `dist/` |
| `backend/` | `mvn clean package` | Run tests and package the Spring Boot JAR |
| Root | `pwsh -File scripts/test_dynamic_roadmap.ps1` | Exercise six roadmap durations against a running API |

Use a dedicated MySQL database for integration tests by setting `DB_NAME` before running Maven. The PowerShell smoke test creates a user and saves progress. Run it against a disposable development API. It defaults to `http://localhost:8080` and accepts `API_BASE_URL` and `TEST_USER_PASSWORD` overrides.

## Catalog maintenance

The [source workbook](scripts/DSA_Complete_Roadmap.xlsx) is used only when maintaining the catalog. Install Python and `openpyxl` for this task.

- Run `python scripts/update_initial_data.py --check` to compare the workbook with [the bundled catalog](src/data/initialData.ts) and verify the original question titles against the V2 SQL seed.
- After editing the workbook, run `python scripts/update_initial_data.py` to regenerate the frontend catalog. Review the diff and rerun the check. The generator preserves existing question progress by ID.
- Apply backend catalog changes through a new Flyway migration. Keep previously applied migrations intact.

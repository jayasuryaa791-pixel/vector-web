# Vector (web)

Vector is a career-direction app for VTU engineering students. It covers:

- career discovery across engineering branches
- roadmaps informed by what employers ask for
- verified opportunities
- market intelligence that is honest about its evidence

This folder is the **web version**:

- a **Java backend** that holds all the business logic and exposes a JSON API
- a **React + TypeScript** frontend (Vite) that presents it, in the browser, on desktop, tablet and phone

The original Swing desktop app is untouched in `../vector` and stays there until the web version has been independently verified.

## Status

| Phase | State |
|---|---|
| 1. Java API connected to the existing domain logic | **Done**: see the test results below |
| 2. React end-to-end flow: profile → assessment → results → career profile → skill gaps → roadmap preview → follow → stage detail → progress | **Done**: browser-tested against the real API |
| 3. Remaining screens: Discover (career map, compare), Opportunities, Subjects, Market notes, Profile, Curator tools | **Done**: browser-tested against the real API |
| Desktop-first redesign (1440 / 1920 primary; tablet and phone adapted) | **Done** |
| 4. Public hosting | **Not done**: needs accounts and a storage adapter, see *Deployment* below |

## Run it locally

You need JDK 17+ and Node 20+. Then, from this folder:

```sh
./dev.sh        # Windows: dev.bat. Starts the Java API on :8080 and the web app on :5173
```

Open **http://localhost:5173**. The Vite dev server forwards `/api` to the Java API, so the browser only ever talks to one address.

To run every test (backend, frontend, bundle check and the end-to-end browser test):

```sh
./test-all.sh   # the browser test needs Python Playwright and Chrome
```

## Frontend

```
frontend/src/
  api/          client.ts (typed fetch wrapper, ApiError, prototype identity) and types.ts (mirrors backend/API.md)
  pages/        Start, Today, Assessment, Results, Role, Roadmap, Discover, Opportunities, Subjects, Market, Profile, Curator
  components/   Shell (sidebar / tablet top bar / phone drawer, toasts), CareerMap (SVG), States, ui, viz
  styles/       app.css: desktop-first; the palette, serif headings and terracotta accent carried over from the desktop app
```

- **All data comes from the Java API.** The production bundle contains no role, resource or programme data; `test-all.sh` checks this.
- **Scoring stays in Java.** The frontend sends answer indices and displays what the server returns.
- **Layouts by screen size** (desktop is the design target; smaller screens are adaptations):
  - Desktop (1024px+): a persistent sidebar, and master-detail layouts. Examples: the ranked list with the selected role's detail; the roadmap route, stage and checklist side by side; the map next to the role table; the subject × role matrix; the opportunity table with filters and a detail panel. Columns such as "Biggest gap" appear from 1700px.
  - Tablet (700–1023px): a top navigation bar, with the less-used sections in the profile menu. Results keep a compact list beside the detail; the roadmap keeps the route beside the stage.
  - Phone (under 700px): a menu drawer, single columns, tables that become stacked rows, and roadmap stages that open as their own page.
- **Profile id:** kept in `localStorage`, which is the prototype identity described below.
- **Unfinished assessment answers:** kept in `sessionStorage`, so a refresh doesn't lose them.

## Backend setup

You need **JDK 17 or newer**. There are no other dependencies: no Maven, Gradle or Spring.

```sh
cd backend
./build.sh          # Windows: build.bat   → compiles and packages vector-api.jar
./test.sh           # Windows: test.bat    → domain, JSON and HTTP API tests
./run.sh            # Windows: run.bat     → http://127.0.0.1:8080/api/v1/health
```

Configuration is through environment variables (see `.env.example`):

| Variable | Default | Meaning |
|---|---|---|
| `VECTOR_PORT` | `8080` | Port |
| `VECTOR_BIND` | `127.0.0.1` | Only this computer can connect by default |
| `VECTOR_DATA_DIR` | `data-store` | Where profiles and an imported snapshot are kept |
| `DATABASE_URL` | *(unset)* | PostgreSQL JDBC URL; when set, profiles are stored in PostgreSQL |
| `DATABASE_USER` / `DATABASE_PASSWORD` | *(unset)* | Optional separate PostgreSQL credentials |
| `VECTOR_WEB_DIR` | *(unset)* | Directory containing the built frontend; enables static frontend serving |
| `VECTOR_CURATOR_TOKEN` | *(unset)* | Enables curator import and reset. At least 16 characters. Server-side only |

The API is documented in [`backend/API.md`](backend/API.md).

## Architecture

```
backend/src/main/java/com/vector/
  model/ assessment/ engine/ roadmap/ data/   Domain logic, copied unchanged from the desktop app
  json/      Small strict JSON reader/writer (not a general library)
  service/   VectorService and storage (StudentRepository, JsonFileStudentRepository, ProfileId).
             Knows nothing about HTTP.
  api/
    http/      ApiRequest/ApiResponse/Router/JsonBody (server-neutral) and JdkHttpAdapter
               (the only class using the JDK HTTP server)
    handlers/  One class per area; each maps a request to a service call
    mapper/    Domain objects → JSON shapes
    ApiServer  Wiring and main()
```

How the layers stay separate:

- **Domain** classes import neither HTTP nor JSON. The service layer imports the domain only.
- **HTTP concerns** live in `api/`. Handlers depend on `ApiRequest`/`ApiResponse`, not on the JDK server.
- **Moving to Spring Boot** means replacing `JdkHttpAdapter` and `Router` with `@RestController` classes that call the same `VectorService` methods. The domain, service and mappers stay as they are.
- **Scoring stays on the server.** Assessment answers are sent as option indices (a short list for the subject question) and scored by the Java engine. Answer weights are never sent to the browser.
- **Short assessment, separate skill check.** The career assessment has 8 questions (7 in semester 1). Current skills are asked in a separate, optional skill check offered on the Results page; it shapes skill gaps, readiness and the roadmap's starting point, never the ranking. Retaking the assessment keeps skill levels.

## Security measures in this prototype

- **Profile ids** must be exactly 32 lowercase hex characters, and storage paths are re-checked to stay inside the profiles folder. Symlinks are refused. Encoded traversal (`..%2F`), NUL bytes and malformed escapes are rejected; each case is tested.
- **Request bodies:** at most 1 MB and strict UTF-8. JSON bodies must be objects with known fields of the right type. The content type is checked.
- **Curator token:** read only from the server environment and compared in constant time. It is never logged or returned; a test checks every response body for it. Tokens shorter than 16 characters disable curator actions.
- **Errors:** server errors return a generic message. Details go to the server log only.
- **Headers:** responses send `nosniff`, `no-store`, `no-referrer` and `DENY` framing headers.
- **Network:** the server binds to 127.0.0.1 by default.

## ⚠️ Prototype limitations: not for public deployment

- **No authentication.** A profile is identified only by a random id that the browser will keep. Anyone who has an id can read and change that profile.
- **Storage** is one JSON file per profile on the server's disk. It has no encryption, no backups, no migrations, and doesn't work across multiple servers. Replace it with a database (the `StudentRepository` interface is the seam).
- **Curator access** is one shared secret. Replace it with real accounts and roles.
- **No HTTPS, no rate limiting, and no CORS configuration.** During development the frontend reaches the API through the Vite dev-server proxy, so CORS isn't needed.
- **The Java server doesn't serve the built frontend yet.** For now the app runs through the Vite dev server.
- **Writes** are serialised through one lock. That is fine for a demo and not for heavy load.
- **The JSON code** is intentionally minimal and only supports what this API needs.

## Data honesty

These rules are carried over from the desktop app.

- **13 roles and 70 roadmap stages, with 97 resources.** Every resource URL was checked on 15 Dec 2026.
- **8 verified programmes**, each recorded only as its official page stated on that date.
- **Demo listings** are fictional, hidden by default and labelled.
- **No market statistics** appear unless a curator imports real, dated data.
- **No new opportunities, statistics, role profiles or URLs** were added in the web migration.

## Test results

After the redesign and Phase 3, from `./test-all.sh`:

| Suite | Result |
|---|---|
| Backend: DomainTests / JsonTests / ApiTests | 146 / 58 / 170 passed |
| Frontend: TypeScript check, 12 component tests (Vitest), production build | all passed |
| Bundle scan for hardcoded career data | 4 / 4 passed |
| `e2e/flow_test.py`: full journey in Chrome against the running Java API | 124 / 124 passed |

The browser test also covers:

- a refresh in the middle of the assessment
- a browser refresh after progress
- a **backend restart** (profile, results, progress and pace all unchanged)
- the backend being down (an error state with a working retry)
- not-found states and empty states
- the follow limit (409) and unfollowing
- skill-check-only retakes
- undoing a completed stage
- discover: the map, filtering, sorting and comparing roles
- opportunities: verified-only by default, search, save, saved-only, demo listings on request
- subjects matrix, market notes (no statistics without real data), profile editing and validation
- curator: a wrong token is refused, CSV import, the token is never stored in the browser, reset
- desktop (1440 and 1920px), tablet (768px) and phone (390px) layouts with no horizontal overflow
- no JavaScript errors in the console

It writes screenshots and an API transcript to `e2e/artifacts/`.

## Test results (Phase 1)

`backend/test.sh` runs three suites:

| Suite | What it covers | Result |
|---|---|---|
| `DomainTests` | Carried over unchanged from the desktop project: library integrity, assessment personas, roadmap adaptation, persistence, data reliability | 146 / 146 |
| `JsonTests` | Malformed input, escaping, Unicode, null values, depth limit, writer rules | 58 / 58 |
| `ApiTests` | Real HTTP requests to a running server: every endpoint's success and error cases, path traversal, body limits, curator token handling, 8 parallel writes, restart persistence, damaged storage | 170 / 170 |

## Deployment

The deployment bundle includes a Dockerfile and Render Blueprint. The container builds the frontend, compiles the Java API, and serves both from one HTTPS origin. When `DATABASE_URL` is set, profiles use PostgreSQL; without it, the local JSON adapter remains in use for development and tests.

**Important security limitation:** Vector still has no user authentication. Profile IDs are bearer credentials. Treat a public deployment as a demonstration only, use synthetic data, and do not enter personal or sensitive information. Add real authentication and authorization before production use.

Planned free setup (provider limits and pricing can change):

- **Render free web service (Docker):** the Java server serves both the built React app and the API from one HTTPS address. It auto-deploys on every push to GitHub. Free services sleep after 15 minutes idle, and the first visit after that takes about a minute.
- **Neon free Postgres:** stores the profiles. Render's disk is wiped on every restart, so the current JSON-file storage can't be used there.

The PostgreSQL adapter uses the existing versioned `StudentCodec`; domain logic, API contract and scoring stay unchanged. Render's free service may sleep after inactivity, and its local filesystem is ephemeral; profile persistence therefore depends on Neon being configured correctly.

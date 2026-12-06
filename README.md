# Squad-Up

Find teammates for side projects, hackathons and startups. Post an idea with the roles you need, let people join by
tap or QR code, chat in a per-squad workspace, and let the **AI Concierge** rank real members for the gaps in your team —
with reasons you can read.

- **Android app** (`android/`) — Kotlin, Jetpack Compose, Hilt, Retrofit, Room, CameraX + ML Kit, a neobrutalist UI
  with light and dark themes.
- **API** (`backend/`) — Kotlin, Spring Boot, PostgreSQL, STOMP over WebSocket for live chat.

## Features

| | |
|---|---|
| **Explore** | Search and filter projects by domain and open slots; infinite scroll; cached for offline browsing |
| **Projects** | Create with multiple roles and skills, team-size limit, close/reopen, delete; join codes visible only to members |
| **Join** | One-tap join, scan a squad's QR code, type a code, or open a `squadup://join/CODE` link |
| **SquadSpace** | Channels per squad, live messages, reactions, edit/delete, unread counts, day dividers |
| **AI Concierge** | Describe who you need (type or speak), pick target skills, get ranked candidates with a score breakdown, approve to invite the top matches, or redraft with feedback |
| **Inbox** | Invites (accept/decline in place), new-member alerts, mark read / read all |
| **Profile** | Headline, bio, links, experience, skills, interests, weekly availability grid; theme (system/light/dark); optional biometric app lock |

## Run it locally

Requirements: JDK 17+, Android Studio (or the Android SDK), a phone with USB debugging or an emulator.

### 1. API

```bash
cd backend
./gradlew bootRun
```

The API listens on `http://localhost:4000`. With no `DATABASE_URL` it starts an embedded PostgreSQL and seeds demo data
(fresh on every start). Sign in with **demo@squadup.app / demo1234**.

Optional settings go in `backend/.env` (see `.env.example`): `DATABASE_URL`, `JWT_SECRET`, and an LLM key —
`GROQ_API_KEY`, or `LLM_PROVIDER=anthropic` with `ANTHROPIC_API_KEY` (model via `ANTHROPIC_MODEL`). Without a key the
Concierge uses its deterministic scorer.

### 2. Android app

Open the repository root in Android Studio and run the `app` configuration, or:

```bash
./gradlew :app:installDebug
```

The app picks the API address automatically:

- **Emulator** → `http://10.0.2.2:4000/`
- **USB phone** → `http://127.0.0.1:4000/` — forward the port first: `adb reverse tcp:4000 tcp:4000`
- **Anything else** → build with `-PsquadupApiUrl=https://your-api.example.com/`

Cleartext HTTP is allowed in debug builds only.

## Deploy

`render.yaml` deploys the API and a PostgreSQL database to Render in one step.

## Project layout

```
android/app/src/main/java/app/squadup/mobile/
  data/        api (Retrofit + ApiResult), models, db (Room cache), realtime (STOMP), datastore, security
  ui/          components (Neo*), theme, shell (top bar, app VM), navigation, screens/*
backend/src/main/kotlin/app/squadup/
  modules/     auth, users, projects, teams, squadspace, ai, notifications, dashboard
  config/      security, rate limiting, WebSocket
```

## Author

[Ankit Kumar Prasad](https://github.com/Ankit-git801)

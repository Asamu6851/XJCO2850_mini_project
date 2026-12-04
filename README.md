# XJCO2850 Mini Project — Campus Club Activity App

A small Android app for campus club activities, built for the XJCO2850 mini project.

Clubs post activities (time, place, requirements, capacity, sign-up deadline). The server
generates a QR code for each published activity. Students browse activities and scan the
QR code to sign up. Organisers can review sign-ups and edit or cancel their activities.
Every activity has to be approved by a club-management teacher before it goes public.

## Tech stack

| Part | What we used |
|---|---|
| Android | Kotlin, Jetpack Compose, Material 3, Navigation Compose |
| Networking | Retrofit + kotlinx.serialization |
| QR code | ZXing (`zxing-android-embedded` for scanning) |
| Server | Ktor 2.3 (CIO) + kotlinx.serialization |
| Storage | CSV files (no database — the brief allows txt/csv) |
| Build | Gradle 8.4, JDK 17, minSdk 26, targetSdk 34 |

## Repository layout

```
.
├── android/          Android app (own Gradle project)
├── server/           Ktor server (own Gradle project)
├── docs/             plan, API notes, meeting notes
└── .github/          PR / issue templates, CI
```

## Running it

### 1. Server

```bash
cd server
./gradlew run
```

It starts on `http://0.0.0.0:8080` and loads the seed data from
`server/src/main/resources/data/*.csv`.

Quick check:

```bash
curl http://localhost:8080/api/clubs
```

### 2. Android app

Open `android/` in Android Studio (or build from the command line), set `BASE_URL` in
`AppContainer.kt`:

- emulator → `http://10.0.2.2:8080/`
- real phone on the same Wi-Fi → `http://<your-pc-ip>:8080/`

```bash
cd android
./gradlew :app:assembleDebug
```

### 3. Demo accounts

The login screen is a mock login — pick one of the seeded users, no password check.

| Role | Account |
|---|---|
| Student | 20210001 |
| Organiser | 20200002 |
| Teacher | T0001 |

## Team

| Member | Main area |
|---|---|
| Yufeng Qin | Server (Ktor, CSV storage, API, tests) |
| Jiahao Geng | Android — login, activity list, search, detail |
| Boyuan Ding | Android — QR scan, registration, my activities, reminders |
| Luyang Chen | Android — publish form, organiser views, teacher review, docs |

## Status

- [x] Requirements and API draft
- [ ] Server skeleton
- [ ] Activity list / detail
- [ ] Publish + review
- [ ] Scan and sign up
- [ ] Reminders
- [ ] Demo build

## Notes

- The login is fake on purpose. The brief says a full identity system is not expected, so
  `AuthService` is a placeholder for the real SSO integration later.
- Images are stored locally in `res/drawable`; we do not hotlink anything from the
  university website.

# Project plan

**Module:** XJCO2850 mini project
**Team:** 4 people
**Timeline:** week 10 to week 14

## 1. Goal

An Android app where campus clubs publish activities and students sign up by scanning a
QR code. Organisers manage the sign-ups, a teacher approves activities before they are
published.

## 2. Constraints from the brief

| Constraint | How we handle it |
|---|---|
| No full login system expected | Mock login screen: pick a seeded user, no password |
| Use txt / csv instead of a database | Server keeps everything in CSV files, loaded into memory at start |
| SSO comes later | `AuthService` is a stub; a comment marks where real SSO goes |
| No hotlinking images | Artwork copied into `android/app/src/main/res/drawable` |
| One tested feature per week | Each week ends with a merged PR and something we can demo |

## 3. Scope

### Must have

1. Mock login (student / organiser / teacher)
2. Activity list + keyword search
3. Activity detail (places left, deadline, QR entry)
4. Sign up (via QR scan or from the detail page)
5. "My sign-ups" list
6. Organiser creates an activity (with validation)
7. Organiser edits / cancels an activity
8. Teacher approves or rejects with a reason
9. QR code generated after publishing

### Nice to have

10. Local reminder after signing up
11. Filter by club, sort by time
12. Organiser can see the attendee list, export as CSV

### Out of scope

- Real SSO, SMS / email verification
- Push notifications, image upload
- Waiting list, payment, check-in
- Multi-language UI (English only, as the module is taught in English)

## 4. Tech choices

| Layer | Choice | Why |
|---|---|---|
| Android | Kotlin 1.9.22, Compose (BOM 2024.02.00) | What we learned in the labs |
| Navigation | navigation-compose 2.7.7 | Simple NavHost is enough for 9 screens |
| Networking | Retrofit 2.9 + kotlinx.serialization | More familiar than Ktor client |
| Images | Coil 2.5 | Activity covers |
| QR | zxing-core + zxing-android-embedded | Scanning without writing a camera pipeline |
| State | ViewModel + StateFlow, no DI framework | `AppContainer` holds the singletons by hand |
| Local prefs | DataStore | Just the logged-in user |
| Reminders | AlarmManager + NotificationCompat | Simpler than WorkManager for a one-shot reminder |
| Server | Ktor 2.3.7 (CIO) | Course material |
| Persistence | CSV, read/write by hand | Brief says no database |
| Build | Gradle 8.4, JDK 17, minSdk 26, targetSdk 34 | Matches the lab machines |
| Tests | JUnit 4 + ktor-server-test-host | Server routes only |
| CI | GitHub Actions: server tests on every PR | Cheap and gives us a green check |

Deliberately **not** used: Hilt, Koin, Room, Paging3, multi-module setup, Clean
Architecture layers, type-safe navigation.

## 5. Repository layout

```
XJCO2850_mini_project/
├── android/
│   └── app/src/main/java/com/swjtu/clubapp/
│       ├── AppContainer.kt
│       ├── data/{api,model,repo}/
│       ├── ui/{login,list,detail,scan,my,publish,review,components,theme}/
│       └── util/
├── server/
│   └── src/main/kotlin/com/swjtu/clubserver/
│       ├── Application.kt
│       ├── model/
│       ├── storage/
│       ├── routes/
│       └── util/
│   └── src/main/resources/data/   # seed CSV files
├── docs/
└── .github/
```

## 6. Data model (CSV columns)

**users.csv**
`id,studentNo,name,role,clubId`
role = `STUDENT | ORGANIZER | TEACHER`

**clubs.csv**
`id,name,description,logoPath`

**activities.csv**
`id,clubId,title,description,location,requirements,capacity,deadline,startTime,status,qrToken,createdBy,createdAt,rejectReason`
status = `DRAFT | PENDING | APPROVED | REJECTED | CANCELLED`

**registrations.csv**
`id,activityId,userId,createdAt,remindAt`

Rules:

- After the deadline the status stays APPROVED but the API refuses new sign-ups.
- Capacity reached → 409.
- Cancelling an activity sets `status=CANCELLED`, no hard delete.
- `qrToken` is a random UUID; QR content is `clubapp://activity/{id}?token={qrToken}`.
- Fields may not contain commas (we split on commas) — noted in `CsvStore`.

## 7. API

| Method | Path | What | Who |
|---|---|---|---|
| POST | `/api/login` | body `{studentNo}`, returns the user | anyone |
| GET | `/api/clubs` | club list | logged in |
| GET | `/api/activities` | list, `?keyword=&clubId=&status=` | logged in |
| GET | `/api/activities/{id}` | detail + registered count | logged in |
| POST | `/api/activities` | create (status PENDING) | organiser |
| PUT | `/api/activities/{id}` | edit | owner |
| POST | `/api/activities/{id}/cancel` | cancel | owner |
| GET | `/api/activities/pending` | waiting for review | teacher |
| POST | `/api/activities/{id}/review` | body `{approved, reason}` | teacher |
| POST | `/api/activities/{id}/register` | sign up | student |
| DELETE | `/api/registrations/{id}` | cancel sign-up | owner |
| GET | `/api/me/registrations` | my sign-ups | student |
| GET | `/api/activities/{id}/registrations` | attendee list | owner |

Every response is `{code, message, data}` with `code = 0` on success. The current user is
passed in the `X-User-Id` header — demo only, real auth later.

## 8. Screens

| # | Screen | Notes | Owner |
|---|---|---|---|
| 1 | Login | Dropdown of seeded users | B |
| 2 | Activity list | Search box, cards, pull to refresh, empty state | B |
| 3 | Activity detail | Info, places left, sign-up, QR button | B |
| 4 | Scan | Camera preview + manual code entry | C |
| 5 | My sign-ups | List, cancel, set reminder | C |
| 6 | Publish / edit | Form, required fields, date/time pickers | D |
| 7 | My activities (organiser) | My posts, attendee list, cancel | D |
| 8 | Pending review (teacher) | Approve / reject with reason | D |
| 9 | Profile | Current role, logout, about | A |

## 9. Who does what

| Member | Role | Owns |
|---|---|---|
| Yufeng Qin (A) | Lead / server | `server/**`: Ktor setup, CSV storage, login, activity CRUD, review endpoints, tests, CI |
| Jiahao Geng (B) | Android browsing | Android project setup, network layer, login, list, search, detail |
| Boyuan Ding (C) | Android sign-up | QR scan, sign-up, my sign-ups, cancel, reminders |
| Luyang Chen (D) | Android admin + QA | Publish/edit form, organiser views, teacher review, UI polish, docs |

Review pairs: A ↔ D, B ↔ C. Nobody approves their own PR.

## 10. Weekly milestones

| Week | Goal | Demo-able result | Who |
|---|---|---|---|
| 10 | Requirements, API draft, UI sketches | `docs/`, sketches | all |
| 11 | Server skeleton + login + list API; Android skeleton + list/detail | Activities from CSV shown in the app | A, B |
| 12 | Publish + review + scan sign-up | Full happy path works | A, C, D |
| 13 | My sign-ups, cancel, reminders, bug fixing | Main flows stable | C, D |
| 14 | Polish, tests, slides, screen recording | Demo video + slides | all |

## 11. Definition of done

- [ ] Four main flows work end to end
- [ ] `./gradlew test` in `server/` passes; login, publish, review, sign-up, capacity covered
- [ ] APK installs and runs on the emulator / a real phone without crashing
- [ ] README explains setup in three steps
- [ ] Every feature has a PR with a review and is merged into `main`
- [ ] Wiki has design notes and at least three meeting notes

## 12. Risks

| Risk | Fallback |
|---|---|
| Emulator camera / performance issues | Demo on a real phone; scan screen also accepts a manual code |
| Networking between phone and laptop | Server on `0.0.0.0:8080`; emulator uses `10.0.2.2` |
| ZXing dependency fails to build | Keep the manual code entry, QR becomes optional |
| Running out of time | Drop reminders and filters, keep the must-have list |
| A member drops out | D takes over that area, noted in the PR |

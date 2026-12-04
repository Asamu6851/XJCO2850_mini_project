# Project plan

**Module:** XJCO2850 mini project
**Team:** 4 people
**Timeline:** week 10 to week 14
**Form:** responsive web app (runs in a phone browser as well as on a laptop)

## 1. Goal

A campus club activity site where clubs publish activities and students sign up by
scanning a QR code. Organisers manage the sign-ups, a teacher approves activities before
they are published.

## 2. Constraints from the brief

| Constraint | How we handle it |
|---|---|
| No full login system expected | Mock login: pick a seeded user, no password |
| Use txt / csv instead of a database | Server keeps everything in CSV files, loaded into memory at start |
| SSO comes later | `AuthService` is a stub; a comment marks where real SSO goes |
| No hotlinking images | Artwork copied into `server/src/main/resources/static/img` |
| One tested feature per week | Each week ends with a merged PR and something we can demo |

## 3. Scope

### Must have

1. Mock login (student / organiser / teacher)
2. Activity list + keyword search
3. Activity detail (places left, deadline, QR code)
4. Sign up (from the detail page or by opening the QR link)
5. "My sign-ups" page
6. Organiser creates an activity (with validation)
7. Organiser edits / cancels an activity
8. Teacher approves or rejects with a reason
9. QR code generated after publishing

### Nice to have

10. "Add to calendar" file (.ics) so the student gets a reminder in their own calendar
11. Filter by club, sort by time
12. Organiser can export the attendee list as CSV

### Out of scope

- Real SSO, SMS / email verification
- Server push notifications (the .ics file covers reminders)
- Image upload
- Waiting list, payment, check-in
- Multi-language UI (English only, as the module is taught in English)

## 4. Tech choices

| Layer | Choice | Why |
|---|---|---|
| Server | Ktor 2.3.7 (CIO) | Course material |
| Templates | Ktor Freemarker | Server-side HTML, no build step, easy to debug |
| Styling | One hand-written CSS file | No npm, works offline, we can point at every line |
| Scripts | Small vanilla JS files | Only for the AJAX bits (sign up, cancel, review, attendee list) |
| Data | JSON over the existing REST API + form posts | Reuse the endpoints the tests already cover |
| Sessions | Ktor Sessions with a cookie | Keeps the "who am I" state, closer to a real login |
| QR | ZXing core, PNG rendered by the server | One dependency, no camera code needed |
| Persistence | CSV, read/write by hand | Brief says no database |
| Build | Gradle 8.4, JDK 17 | Matches the lab machines |
| Tests | JUnit 4 + ktor-server-test-host | API and a couple of page tests |
| CI | GitHub Actions: tests on every PR | Green check on the PR |

Deliberately **not** used: React/Vue, npm, a database, an ORM, a template framework with a
build step, websockets.

## 5. Repository layout

```
XJCO2850_mini_project/
├── server/
│   ├── src/main/kotlin/com/swjtu/clubserver/
│   │   ├── Application.kt
│   │   ├── model/
│   │   ├── storage/
│   │   ├── routes/          # api routes + web routes
│   │   └── util/
│   ├── src/main/resources/
│   │   ├── templates/       # freemarker pages
│   │   ├── static/          # style.css, app.js, images
│   │   └── data/            # seed csv files
│   └── src/test/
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

- After the deadline the status stays APPROVED but the server refuses new sign-ups.
- Capacity reached → 409.
- Cancelling an activity sets `status=CANCELLED`, no hard delete.
- `qrToken` is a random UUID; the QR image encodes `{baseUrl}/a/{id}?t={qrToken}`.
- Fields may not contain commas (we split on commas) — noted in `CsvStore`.

## 7. Pages and endpoints

| Page | Path | Who | Talks to |
|---|---|---|---|
| Login | `/login` | anyone | `POST /api/login` |
| Activity list | `/activities` | everyone | `GET /api/activities` |
| Activity detail | `/activities/{id}` | everyone | `GET /api/activities/{id}` |
| Short QR link | `/a/{id}?t=...` | everyone | redirects to the detail page |
| Publish form | `/activities/new` | organiser | `POST /api/activities` |
| Edit form | `/activities/{id}/edit` | owner | `PUT /api/activities/{id}` |
| My activities | `/my/activities` | organiser | `GET /api/activities?status=...` |
| My sign-ups | `/my/registrations` | student | `GET /api/me/registrations` |
| Review queue | `/review` | teacher | `GET /api/activities/pending` |
| QR image | `/activities/{id}/qr.png` | everyone | - |

The JSON API from `docs/plan.md` section 7 is unchanged; the pages either render on the
server or call it with `fetch`.

## 8. Who does what

| Member | Role | Owns |
|---|---|---|
| Yufeng Qin (A) | Lead / server | Ktor setup, sessions, QR image, API, tests, CI |
| Jiahao Geng (B) | Browsing | base layout, activity list, search, detail page |
| Boyuan Ding (C) | Sign-up | sign-up / cancel buttons, my sign-ups page, .ics download |
| Luyang Chen (D) | Admin + QA | publish/edit form, my activities, review queue, CSS polish, docs |

Review pairs: A ↔ D, B ↔ C. Nobody approves their own PR.

## 9. Weekly milestones

| Week | Goal | Demo-able result | Who |
|---|---|---|---|
| 10 | Requirements, API draft, page sketches | `docs/`, sketches | all |
| 11 | Server skeleton + API; base layout + login + list | Activities from CSV shown in a browser | A, B |
| 12 | Publish + review + sign-up | Full happy path works in the browser | A, C, D |
| 13 | My sign-ups, calendar file, bug fixing | Main flows stable | C, D |
| 14 | Polish, tests, slides, screen recording | Demo video + slides | all |

## 10. Definition of done

- [ ] Four main flows work end to end in a browser
- [ ] `./gradlew test` in `server/` passes; login, publish, review, sign-up, capacity covered
- [ ] Pages look fine at 375px wide (phone) and 1280px (laptop)
- [ ] README explains setup in three steps
- [ ] Every feature has a PR with a review and is merged into `main`
- [ ] Wiki has design notes and at least three meeting notes

## 11. Risks

| Risk | Fallback |
|---|---|
| Freemarker setup fights us | Render strings with `respondText` as a last resort |
| QR image library fails to build | Show the link as text, QR becomes optional |
| Networking between phone and laptop | Server on `0.0.0.0:8080`; phone uses `http://<laptop-ip>:8080` |
| Running out of time | Drop the .ics and the filters, keep the must-have list |
| A member drops out | D takes over that area, noted in the PR |

# XJCO2850 Mini Project — Campus Club Activity Site

A small web app for campus club activities, built for the XJCO2850 mini project.

Clubs post activities (time, place, requirements, capacity, sign-up deadline). The server
generates a QR code for each published activity. Students browse activities and open the
QR link on their phone to sign up. Organisers can see who signed up and edit or cancel
their activities. Every activity has to be approved by a club-management teacher before it
goes public.

## Tech stack

| Part | What we used |
|---|---|
| Server | Ktor 2.3.7 (CIO) + kotlinx.serialization |
| Pages | Ktor Freemarker templates, server-rendered HTML |
| Styling | One hand-written `style.css`, no framework |
| Scripts | Small vanilla JS files for the AJAX bits |
| QR code | ZXing (server renders the PNG) |
| Storage | CSV files (no database — the brief allows txt/csv) |
| Build | Gradle 8.4, JDK 17 |

## Repository layout

```
.
├── server/           Ktor server, templates and static files
├── docs/             plan, requirements, API notes
└── .github/          PR / issue templates, CI
```

## Running it

```bash
cd server
./gradlew run
```

Then open <http://localhost:8080>. It starts on `0.0.0.0:8080` and copies the seed data
from `server/src/main/resources/data` into `server/data` on first run.

Quick check without a browser:

```bash
curl http://localhost:8080/api/health
curl http://localhost:8080/api/clubs
```

On a phone (same Wi-Fi): `http://<your-laptop-ip>:8080`.

## Test accounts

The accounts are seeded with the project. Sign in with a student number and password;
the seeded accounts all use `123456`.

| Role | Student number |
|---|---|
| Student | 20210001 |
| Student | 20210004 |
| Organiser | 20200002 |
| Organiser | 20200003 |
| Teacher | T0001 |

The passwords are stored as SHA-256 hashes in `users.csv`; there is no self-registration
or password reset, as the brief does not ask for a full identity system.

## Screenshots

| Sign in | Activity list |
|---|---|
| ![Sign in](docs/screenshots/login.png) | ![Activity list](docs/screenshots/list.png) |

![Activity detail with the sign-up QR code](docs/screenshots/detail.png)

A step-by-step walkthrough script (accounts, flows, likely questions) is in
[docs/walkthrough.md](docs/walkthrough.md). The week 14 presentation is
[docs/XJCO2850-demo-slides.pptx](docs/XJCO2850-demo-slides.pptx).

## Team

| Member | Main area |
|---|---|
| Yufeng Qin | Server: Ktor setup, CSV storage, API, sessions, QR, tests |
| Jiahao Geng | Browsing: base layout, login page, activity list, detail |
| Boyuan Ding | Sign-up: sign-up / cancel, my sign-ups, calendar file |
| Luyang Chen | Admin: publish/edit forms, review queue, CSS, docs |

## Status

- [x] Requirements and API draft
- [x] Server skeleton and CSV storage
- [x] Full REST API with route tests
- [x] Base layout, login and activity list
- [x] Activity detail, QR image and short link
- [x] Sign-up, my sign-ups and cancel
- [x] Publish and edit forms
- [x] Review queue and organiser pages
- [x] Calendar file for reminders
- [x] Self-registration, with a teacher approving organiser and teacher accounts
- [x] Presentation build, screenshots and walkthrough script

## Notes

- The login is local: seeded accounts, SHA-256 password hashes, cookie session. The brief
  says a full identity system is not expected, so real SSO would replace `AuthService`
  later.
- Students can register themselves and sign in at once. Organiser and teacher accounts wait
  in `/accounts` until an existing teacher approves them.
- Organisers type their club name when registering; if no club has that name yet, one is
  created from the typed text.
- Images are served from `server/src/main/resources/static/img`; we do not hotlink
  anything from the university website.
- The QR code points at `/a/{id}?t=...`, which redirects to the activity page. Opening it
  on a phone is the "scan" step for the walkthrough.

## Known limitations

- The CSV store cannot hold commas in a field, so typed text is cleaned with `csvSafe()`.
- Capacity and duplicate-name checks are not atomic. Two requests at exactly the same
  moment could both pass; there is a TODO in the code where it matters.
- The session cookie is not signed. Fine for a local demo, not for production.
- No pagination: the list loads every activity.
- A cancelled activity does not update `.ics` files that were already downloaded.


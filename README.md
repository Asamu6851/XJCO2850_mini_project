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

## Demo accounts

The login page is a mock login — pick one of the seeded users, no password check.

| Role | Student number |
|---|---|
| Student | 20210001 |
| Student | 20210004 |
| Organiser | 20200002 |
| Organiser | 20200003 |
| Teacher | T0001 |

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
- [ ] Base layout, login and activity list
- [ ] Detail page and QR image
- [ ] Sign-up and my sign-ups
- [ ] Publish / edit / review pages
- [ ] Demo build

## Notes

- The login is fake on purpose. The brief says a full identity system is not expected, so
  `AuthService` is a placeholder for the real SSO integration later.
- Images are served from `server/src/main/resources/static/img`; we do not hotlink
  anything from the university website.
- The QR code points at `/a/{id}?t=...`, which redirects to the activity page. Opening it
  on a phone is the "scan" step for the demo.

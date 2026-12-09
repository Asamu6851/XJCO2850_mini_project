# Walkthrough script (week 14)

Everything runs locally, no internet needed. Ten minutes including questions.

## Before the room

```bash
cd server
./gradlew run
```

- Open <http://localhost:8080> on the laptop.
- Put the phone on the same Wi-Fi and check `http://<laptop-ip>:8080` loads.
- Delete `server/data` before the walkthrough if you want the clean seed data back.
- Have a terminal open for the test run (`./gradlew test`).

## 1. Sign in as a student (1 min)

- Open `/login`, sign in with `20210001` / `123456`.
- Point out: a normal sign-in form, no account list. Wrong password shows an error.
- Nav shows "My sign-ups".

## 2. Browse and search (1 min)

- `/activities` lists only approved activities.
- Search `poetry` -> one card. Search `guitar` -> one card. Clear.
- Open Poetry Night, show the facts (places taken, deadline) and the QR code.

## 3. Scan the QR on the phone (1 min)

- Phone camera -> opens `/a/a1?t=...` -> redirects to the activity page.
- Tap Sign up -> "You are signed up".
- Point out the token: edit `t=` in the URL and the server answers 400.

## 4. My sign-ups (1 min)

- `/my/registrations` shows the activity.
- "Add to calendar" downloads an .ics; open it in the calendar app to show the event.
- Cancel it, the list empties.

## 5. Organiser publishes an activity (2 min)

- Sign out, sign in as `20200002` / `123456`.
- "New activity": fill title, location, capacity, deadline, start time.
- Save -> lands on the detail page with a PENDING badge, and "submitted" notice.
- Open a private window: the activity is 404 for a visitor. That is requirement FR-13.
- Point out the edit form keeps the existing values.

## 6. Teacher reviews (2 min)

- Sign out, sign in as `T0001` / `123456`.
- "Review" shows the new activity. Reject it with "Please add a proper location".
- Sign back in as the organiser: the reason is on the detail page and in My activities.
- Edit and save again -> back to PENDING (the code resets it).
- Teacher approves -> the activity appears on `/activities` for students.

## 7. Technical bits to mention (2 min)

- CSV instead of a database, as the brief allows. `CsvStore` and one store per table.
- Passwords are SHA-256 hashes in `users.csv`; the `User` model never carries the hash.
- QR is generated on the server with ZXing, so no JS library and no camera code.
- Session cookie for the pages, `X-User-Id` for the JSON API used by tests/curl.
- `./gradlew test` runs 34 tests. CI runs the same command on every PR.
- GitHub flow: issue -> branch -> PR -> review -> squash merge, one per feature; the wiki
  has the design and the meeting notes.

## Questions we expect

**Why is DTEND two hours after the start?**
The activity only has a start time in the brief, so the calendar event needs an end. Two
hours is a guess, written in `CalendarFile.kt`.

**What happens when an organiser cancels after somebody downloaded the .ics?**
The calendar entry stays; we cannot update files that already left the server. The student
sees "Cancelled by the organiser" in My sign-ups. A real system would send an update email.

**Why no database?**
The brief says txt/csv is fine and the database is not introduced until later in the Ktor
material. Everything is loaded once and written back after each change.

**Why does a rejected activity go back to PENDING instead of being edited in place?**
The teacher has to see the new version; if we kept APPROVED while editing, a bad edit could
go live without review.

**Can two people sign up for the last place at the same time?**
Not really - the server is single threaded per request and the CSV is in memory, but there
is no lock between the check and the write. Worth saying out loud if asked about concurrency.

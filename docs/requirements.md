# Requirements

This document turns the module brief (*Mini Project: Campus Club Activity Release and
Registration App*) into numbered requirements, so we can point at the brief during the
demo. Every requirement has an ID that also appears in the issue tracker.

## 1. Background

The university has more than 100 student clubs (literature, guitar, basketball, ACM and so
on). Clubs currently promote activities through chat groups and posters, and students
often miss things they would have joined. The brief asks for an app where clubs post
activities, students find them and sign up, and the club management office keeps an eye
on what is published.

We build it as a responsive web app: the organiser and teacher use a laptop, students
usually open it on a phone browser, and the QR code takes them straight to the activity.

## 2. Actors

| Actor | Who they are | What they do |
|---|---|---|
| Student | Any enrolled student | Browse, search, open the QR link, sign up, add to calendar |
| Organiser | A club member who runs activities | Create, edit, cancel an activity, watch the sign-up list |
| Teacher | Club management teacher appointed by the university | Review activities, approve or reject with a reason |

## 3. Functional requirements

| ID | Requirement (from the brief) | Priority |
|---|---|---|
| FR-01 | Clubs publish news / announcements to recruit members and promote activities | Must |
| FR-02 | An activity must record: description, location, participant requirements, capacity, sign-up deadline | Must |
| FR-03 | Publishing an activity generates an online sign-up QR code | Must |
| FR-04 | Students log in, ideally through the university identity system | Must (mocked, see NFR-03) |
| FR-05 | Students can search and browse activities | Must |
| FR-06 | Students sign up by scanning the activity QR code | Must |
| FR-07 | Organisers can see the sign-up status of their activity | Must |
| FR-08 | Organisers can edit an activity: extend the deadline, raise capacity, change location | Must |
| FR-09 | Organisers can cancel an activity | Must |
| FR-10 | Students see their sign-ups in a "Registered Activities" list | Must |
| FR-11 | Students can set a reminder for an activity they joined | Should |
| FR-12 | Every activity is reviewed by a club management teacher before it is published | Must |
| FR-13 | Only approved activities are visible to students | Must |

### Notes on interpretation

- **FR-01**: a published activity is the announcement. The description field is what clubs
  use for promotion text. A separate news feed is out of scope (section 6).
- **FR-03**: the QR image encodes `{baseUrl}/a/{id}?t={token}`. Opening it on a phone is
  the scan step; the token stops people from signing up by guessing activity ids.
- **FR-07/08**: the brief lists "extend deadline, increase capacity, change location" as
  examples ("such as"), so the edit form allows all fields.
- **FR-12/13**: rejected activities go back to the organiser with a reason and can be
  edited and resubmitted.
- **FR-11**: implemented as a calendar file (.ics) rather than a push notification,
  because the app has no server-side push channel.

## 4. Non-functional requirements and constraints

| ID | Constraint | Where it comes from |
|---|---|---|
| NFR-01 | Local file storage (txt / csv) instead of a database | Brief, "Limitations" |
| NFR-02 | No hotlinking images; download and store locally | Brief, "Limitations" |
| NFR-03 | A fully integrated login is not expected; local storage is fine | Brief, "Limitations" |
| NFR-04 | Usable on a phone: responsive layout, big touch targets, QR flow | Brief, "mobile App" |
| NFR-05 | Team of at most 4 | Brief, "Group Rules" |
| NFR-06 | One tested feature per week, weekly portfolio | Brief, "Deliverables" |
| NFR-07 | GitHub repository for code, GitHub wiki for design and meeting notes | Brief, "Deliverables" |

> NFR-04: the brief says "mobile App". After the week 10 discussion we build a responsive
> web app that runs in a phone browser with the same flow (scan → open → sign up), instead
> of a native Android build. Everything else in the brief is unchanged.

## 5. Traceability

| Req | Feature slice | Page | Endpoint | Issue |
|---|---|---|---|---|
| FR-01 | Activity post doubles as the announcement | `/activities/new` | `POST /api/activities` | #15 |
| FR-02 | Activity fields + validation | `/activities/new` | `POST /api/activities` | #15 |
| FR-03 | QR image generated on create | `/activities/{id}` | `GET /activities/{id}/qr.png` | #13 |
| FR-04 | Mock login with seeded users | `/login` | `POST /api/login` | #12 |
| FR-05 | List + keyword search | `/activities` | `GET /api/activities` | #12 |
| FR-06 | QR link and sign-up | `/a/{id}`, `/activities/{id}` | `POST /api/activities/{id}/register` | #14 |
| FR-07 | Attendee list | `/my/activities` | `GET /api/activities/{id}/registrations` | #16 |
| FR-08 | Edit form (deadline / capacity / location) | `/activities/{id}/edit` | `PUT /api/activities/{id}` | #15 |
| FR-09 | Cancel with confirmation | `/my/activities` | `POST /api/activities/{id}/cancel` | #16 |
| FR-10 | My sign-ups page | `/my/registrations` | `GET /api/me/registrations` | #14 |
| FR-11 | Add to calendar | `/my/registrations` | `GET /my/registrations/{id}/calendar.ics` | #17 |
| FR-12 | Review queue with reason | `/review` | `POST /api/activities/{id}/review` | #16 |
| FR-13 | Only approved activities listed | `/activities` | `GET /api/activities?status=APPROVED` | #12 |

## 6. Out of scope

| Not doing | Why |
|---|---|
| Separate news / announcement feed | The activity post covers promotion; no time left in week 14 |
| Real SSO integration | Brief says it is not expected; mocked login is acceptable |
| Native Android / iOS build | The team delivers a responsive web app instead (NFR-04) |
| Server push notifications | No push channel; the .ics file covers reminders |
| Image upload for activities | Storage on the server is CSV only |
| Waiting list when an activity is full | Not in the brief; capacity check returns 409 |
| Payments, check-in, attendance tracking | Not in the brief |

## 7. Assumptions

1. One campus, one timezone (Asia/Shanghai). Times are stored as `yyyy-MM-dd HH:mm` strings.
2. Everyone has a student number and one role; a person cannot be both student and teacher.
3. A club has exactly one organiser account in the seed data.
4. The teacher account is pre-created; there is no admin UI to create teachers.
5. Demo runs on a laptop, with a phone on the same Wi-Fi for the QR step.

## 8. Acceptance scenarios

Written as the three flows we will demo in week 14.

**S1 – Student signs up**

1. Log in as student 20210001.
2. The list shows approved activities only.
3. Search "poetry" → one result.
4. Open it, tap "Sign up" → the button becomes "You are signed up".
5. Open My sign-ups → the activity is listed, "Add to calendar" downloads an .ics file.

**S2 – Organiser posts and edits**

1. Log in as organiser 20200002.
2. Publish "Book Swap" with all required fields → status becomes Pending.
3. It is not visible to students yet.
4. After approval, extend the deadline and raise capacity → both saved.
5. Cancel it → it disappears from the student list and shows as cancelled in My activities.

**S3 – Teacher reviews**

1. Log in as teacher T0001.
2. Review queue shows the new activity.
3. Reject with "Please add a proper location" → organiser sees the reason.
4. Edit and resubmit, then approve → visible to students.

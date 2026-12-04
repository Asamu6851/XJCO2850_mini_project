# Requirements

This document turns the module brief (*Mini Project: Campus Club Activity Release and
Registration App*) into numbered requirements, so we can point at the brief during the
demo. Every requirement has an ID that also appears in the issue tracker.

## 1. Background

The university has more than 100 student clubs (literature, guitar, basketball, ACM and
so on). Clubs currently promote activities through chat groups and posters, and students
often miss things they would have joined. The brief asks for a mobile app where clubs post
activities, students find them and sign up, and the club management office keeps an eye
on what is published.

## 2. Actors

| Actor | Who they are | What they do in the app |
|---|---|---|
| Student | Any enrolled student | Browse, search, scan the QR code, sign up, set a reminder |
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

- **FR-01**: we treat a published activity as the announcement. The description field is
  what clubs use for promotion text, and the activity card is what students see. A
  separate news feed is out of scope (see section 6).
- **FR-03**: the QR code encodes `clubapp://activity/{id}?token={qrToken}`. The token
  stops people from signing up by guessing activity IDs.
- **FR-07/08**: the brief lists "extend deadline, increase capacity, change location" as
  examples ("such as"), so the edit form allows all fields.
- **FR-12/13**: rejected activities go back to the organiser with a reason and can be
  edited and resubmitted.

## 4. Non-functional requirements and constraints

| ID | Constraint | Where it comes from |
|---|---|---|
| NFR-01 | Local file storage (txt / csv) instead of a database | Brief, "Limitations" |
| NFR-02 | No hotlinking images; download and store locally | Brief, "Limitations" |
| NFR-03 | A fully integrated login is not expected; local storage is fine | Brief, "Limitations" |
| NFR-04 | Mobile app (Android) | Brief, "mobile App" |
| NFR-05 | Team of at most 4 | Brief, "Group Rules" |
| NFR-06 | One tested feature per week, weekly portfolio | Brief, "Deliverables" |
| NFR-07 | GitHub repository for code, GitHub wiki for design and meeting notes | Brief, "Deliverables" |

## 5. Traceability

| Req | Feature slice | Screen | API | Issue / PR |
|---|---|---|---|---|
| FR-01 | Activity post doubles as the announcement | Publish form | `POST /api/activities` | #5 |
| FR-02 | Activity fields + validation | Publish form | `POST /api/activities` | #1, #5 |
| FR-03 | QR token generated on create | Detail (QR button) | `POST /api/activities` | #2 |
| FR-04 | Mock login with seeded users | Login | `POST /api/login` | #3 |
| FR-05 | List + keyword search + filters | List | `GET /api/activities` | #4 |
| FR-06 | QR scan and sign-up | Scan | `POST /api/activities/{id}/register` | #7 |
| FR-07 | Attendee list | My activities | `GET /api/activities/{id}/registrations` | #6 |
| FR-08 | Edit form (deadline / capacity / location) | Publish (edit mode) | `PUT /api/activities/{id}` | #5 |
| FR-09 | Cancel with confirmation | My activities | `POST /api/activities/{id}/cancel` | #6 |
| FR-10 | My sign-ups list | My sign-ups | `GET /api/me/registrations` | #8 |
| FR-11 | Reminder alarm + notification | My sign-ups | `POST /api/me/registrations/{id}/reminder` (local only, no API) | #8 |
| FR-12 | Review screen with reason | Review | `POST /api/activities/{id}/review` | #6 |
| FR-13 | Status filter on the list | List | `GET /api/activities?status=APPROVED` | #4 |

## 6. Out of scope

| Not doing | Why |
|---|---|
| Separate news / announcement feed | The activity post covers promotion; no time left in week 14 |
| Real SSO integration | Brief says it is not expected; mocked login is acceptable |
| Push notifications from the server | Needs FCM setup, local reminders cover the requirement |
| Image upload for activities | Storage on the server is CSV only |
| Waiting list when an activity is full | Not in the brief; capacity check returns 409 |
| Payments, check-in, attendance tracking | Not in the brief |

## 7. Assumptions

1. One campus, one timezone (Asia/Shanghai). Times are stored as `yyyy-MM-dd HH:mm` strings.
2. Everyone has a student number and one role; a person cannot be both student and teacher.
3. A club has exactly one organiser account in the seed data.
4. The teacher account is pre-created; there is no admin UI to create teachers.
5. Demo runs on a laptop plus one phone/emulator on the same network.

## 8. Acceptance scenarios

Written as the three flows we will demo in week 14.

**S1 – Student signs up**

1. Log in as student 20210001.
2. The list shows approved activities only.
3. Search "poetry" → one result.
4. Open it, tap "Sign up" → the button becomes "You are registered".
5. Open My sign-ups → the activity is listed, reminder can be set.

**S2 – Organiser posts and edits**

1. Log in as organiser 20200002.
2. Publish "Book Swap" with all required fields → status becomes Pending.
3. It is not visible to students yet.
4. After approval, extend the deadline and raise capacity → both saved.
5. Cancel it → it disappears from the student list and shows as cancelled in My activities.

**S3 – Teacher reviews**

1. Log in as teacher T0001.
2. Pending list shows the new activity.
3. Reject with "Please add a proper location" → organiser sees the reason.
4. Edit and resubmit, then approve → visible to students.

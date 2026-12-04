# API notes

Base URL: `http://localhost:8080`. On a phone in the same network: `http://<laptop-ip>:8080`.

Every JSON response is wrapped:

```json
{ "code": 0, "message": "ok", "data": ... }
```

`code = 0` means success. Auth is a stand-in: the web pages use a session cookie, the tests
and curl calls pass `X-User-Id: <id>`.

## Endpoints

| Method | Path | Who | What |
|---|---|---|---|
| GET | `/api/health` | anyone | quick check |
| POST | `/api/login` | anyone | `{studentNo, password}` → user |
| GET | `/api/clubs` | anyone | club list |
| GET | `/api/activities` | anyone | `?keyword=&clubId=&status=` (status defaults to APPROVED) |
| GET | `/api/activities/pending` | teacher | review queue |
| GET | `/api/activities/{id}` | anyone | detail + registeredCount + remaining |
| POST | `/api/activities` | organiser | create, status PENDING, qrToken generated |
| PUT | `/api/activities/{id}` | owner | edit; a rejected activity goes back to PENDING |
| POST | `/api/activities/{id}/cancel` | owner | status CANCELLED |
| POST | `/api/activities/{id}/review` | teacher | `{approved, reason}` |
| POST | `/api/activities/{id}/register` | student | checks deadline, capacity, duplicates |
| DELETE | `/api/registrations/{id}` | owner | cancel a sign-up |
| GET | `/api/me/registrations` | student | my sign-ups |
| GET | `/api/activities/{id}/registrations` | owner / teacher | attendee list |

## Examples

Login:

```bash
curl -X POST localhost:8080/api/login \
  -H "Content-Type: application/json" \
  -d '{"studentNo":"20210001","password":"123456"}'
```

Create an activity:

```bash
curl -X POST localhost:8080/api/activities \
  -H "Content-Type: application/json" \
  -H "X-User-Id: u2" \
  -d '{"title":"Board Game Night","location":"Student Centre","capacity":20,
       "deadline":"2030-01-10 18:00","startTime":"2030-01-12 19:00"}'
```

Approve it:

```bash
curl -X POST localhost:8080/api/activities/a1234567/review \
  -H "Content-Type: application/json" \
  -H "X-User-Id: u6" \
  -d '{"approved":true}'
```

Sign up:

```bash
curl -X POST localhost:8080/api/activities/a1234567/register -H "X-User-Id: u1"
```

## QR content

`{baseUrl}/a/{id}?t={qrToken}`

The PNG is rendered by `GET /activities/{id}/qr.png` with ZXing. `/a/{id}` checks the token
and redirects to the activity page, so scanning on a phone lands on the sign-up button.
The token is a random UUID created when the activity is posted, which stops people from
guessing activity ids.

## Error codes

| Status | When |
|---|---|
| 400 | validation failed, wrong status, deadline passed |
| 401 | wrong student number or password, or no session |
| 403 | wrong role or not the owner |
| 404 | unknown id |
| 409 | already signed up, or the activity is full |

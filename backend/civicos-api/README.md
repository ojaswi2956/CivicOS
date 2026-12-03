# CivicOS API

## Citizen email verification

New citizen accounts must verify their email address before signing in. The API
sends a single-use link that expires after 24 hours. Existing accounts remain
verified when the verification columns are added by Hibernate.

### Local development with MailHog

Start the local SMTP catcher from the repository root:

```powershell
docker compose -f docker-compose.mailhog.yml up -d
```

Run the API locally with its default SMTP settings, then open
`http://localhost:8025` to view verification emails. MailHog accepts SMTP on
`localhost:1025` without authentication or TLS. Its ports are bound to loopback
so the test inbox is not exposed to the network. Stop it with:

```powershell
docker compose -f docker-compose.mailhog.yml down
```

### SMTP configuration

For production, set SMTP credentials and TLS/authentication appropriately for
your email provider:

| Variable | Purpose | Default |
| --- | --- | --- |
| `SMTP_HOST` | SMTP server hostname | `localhost` (MailHog) |
| `SMTP_PORT` | SMTP server port | `1025` (MailHog) |
| `SMTP_USERNAME` | SMTP account username | empty |
| `SMTP_PASSWORD` | SMTP account password or provider app password | empty |
| `SMTP_FROM` | Sender address | `noreply@civicos.com` |
| `SMTP_AUTH` | Enable SMTP authentication | `false` (MailHog) |
| `SMTP_STARTTLS` | Enable STARTTLS | `false` (MailHog) |
| `FRONTEND_URL` | Public base URL used in verification links | `http://localhost:5173` |
| `FRONTEND_ORIGIN` | Exact allowed browser origin for API CORS | `http://localhost:5173` |

For a hosted SMTP provider, set `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`,
`SMTP_PASSWORD`, `SMTP_FROM`, `SMTP_AUTH`, and `SMTP_STARTTLS` in the API
deployment environment; do not commit credentials. Registration fails if the
verification email cannot be sent. If the API also runs in Docker, use
`host.docker.internal` for `SMTP_HOST` when connecting to MailHog on the host.

## Citizen notifications

The API stores in-app notifications for the citizen who reported an issue when
an admin or department updates its status, assigns it, or reviews a reopen
request. `GET /api/notifications/my` returns up to 30 of the signed-in user's
notifications and an unread count. Use `PATCH /api/notifications/{id}/read` to
mark one read or `PATCH /api/notifications/read-all` to mark all as read.
Notification records and ownership are enforced server-side.

## Planned: voice and low-connectivity issue reporting

This is a proposed capability; voice transcription and offline report submission
are not currently implemented.

- Residents could dictate an issue and review or edit the resulting transcript
  before submitting it. Speech recognition support varies by browser and may
  require an internet connection. If recognition is unavailable, residents
  should still be able to type a report.
- If connectivity drops while creating a report, the frontend could save the
  draft and any selected attachments in browser storage, then show that it is
  waiting to send. The draft would be submitted when the connection returns and
  the app is active, or by background sync where the browser supports it.
- The API should accept a stable client-generated submission ID and treat
  retries with the same ID as the same report, preventing duplicate reports
  after a timeout or interrupted upload.
- The frontend should confirm successful submission, retain drafts that need
  correction, and remove locally stored data after successful submission.
- Microphone use should require an explicit user action. Do not retain or upload
  audio by default; explain when a speech-recognition service may process it.

# CivicOS API

## Citizen email verification

New citizen accounts must verify their email address before signing in. The API
sends a single-use link that expires after 24 hours. Existing accounts remain
verified when the verification columns are added by Hibernate.

### Local database settings

The API reads its PostgreSQL connection settings from environment variables.
For local development, set these in the same PowerShell window used to run the
API. Enter your local PostgreSQL password at the secure prompt:

```powershell
$env:DB_HOST = "localhost"
$env:DB_PORT = "5432"
$env:DB_NAME = "civicos"
$env:DB_USERNAME = "postgres"
$secureDbPassword = Read-Host "Local PostgreSQL password" -AsSecureString
$dbPasswordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureDbPassword)
try {
    $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($dbPasswordPointer)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($dbPasswordPointer)
}
```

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

### Real email delivery with Gmail

MailHog accepts every recipient address and is only suitable for local testing.
To send verification links to real inboxes, configure Gmail SMTP instead:

1. Enable 2-Step Verification on the Gmail account.
2. Create a Google App Password for CivicOS. Use this app password, not the
   account's regular password.
3. In the same PowerShell window used to start the API, configure SMTP:

```powershell
$env:SMTP_HOST = "smtp.gmail.com"
$env:SMTP_PORT = "587"
$env:SMTP_USERNAME = "your-account@gmail.com"
$env:SMTP_FROM = $env:SMTP_USERNAME
$env:SMTP_AUTH = "true"
$env:SMTP_STARTTLS = "true"
$securePassword = Read-Host "Gmail app password" -AsSecureString
$passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
try {
    $env:SMTP_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
}

Set-Location D:\CivicOS\backend\civicos-api
.\mvnw.cmd spring-boot:run
```

Set `SMTP_FROM` to the Gmail account used for SMTP. Keep the app password in
your environment only; do not commit it. The verification email will go to the
address entered at signup, and the account remains unable to sign in until the
recipient opens the link. Mail delivery success does not prove a mailbox exists;
the recipient must receive and use the link.

### SMTP configuration

For production, set SMTP credentials and TLS/authentication appropriately for
your email provider:

| Variable | Purpose | Default |
| --- | --- | --- |
| `MAIL_PROVIDER` | Verification email transport: `smtp` or `brevo` | `smtp` |
| `BREVO_API_KEY` | Brevo API key; required when `MAIL_PROVIDER=brevo` | empty |
| `MAIL_FROM` | Verified sender address for Brevo | falls back to `SMTP_FROM` |
| `SMTP_FROM_NAME` | Display name for the sender | `CivicOS` |
| `SMTP_HOST` | SMTP server hostname | `localhost` (MailHog) |
| `SMTP_PORT` | SMTP server port | `1025` (MailHog) |
| `SMTP_USERNAME` | SMTP account username | empty |
| `SMTP_PASSWORD` | SMTP account password or provider app password | empty |
| `SMTP_FROM` | Sender address for SMTP mode | `noreply@civicos.com` |
| `SMTP_AUTH` | Enable SMTP authentication | `false` (MailHog) |
| `SMTP_STARTTLS` | Enable STARTTLS | `false` (MailHog) |
| `FRONTEND_URL` | Public base URL used in verification links | `http://localhost:5173` |
| `FRONTEND_ORIGIN` | Exact allowed browser origin for API CORS | `http://localhost:5173` |

For a hosted SMTP provider, set `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`,
`SMTP_PASSWORD`, `SMTP_FROM`, `SMTP_AUTH`, and `SMTP_STARTTLS` in the API
deployment environment; do not commit credentials. Registration fails if the
verification email cannot be sent. If the API also runs in Docker, use
`host.docker.internal` for `SMTP_HOST` when connecting to MailHog on the host.

## Public demo deployment on Render

The repository includes a Render Blueprint at [`render.yaml`](../../render.yaml)
for a public frontend, Spring Boot API, and PostgreSQL database. The Blueprint
uses Render's free plans, which are suitable for a short demonstration, not
production:

- The API sleeps after 15 minutes without traffic; its first request can take
  about a minute while it starts.
- Free PostgreSQL expires 30 days after creation.
- Uploaded issue images use temporary storage and can disappear when the API
  restarts or redeploys.

The Blueprint uses Brevo's HTTPS transactional email API because Render's free
services block Gmail SMTP's port. Before deploying, create a Brevo account,
verify a sender address, and create an API key. Keep the key private.

1. Push the project, including `render.yaml`, to the GitHub branch you want to
   deploy.
2. In Render, choose **New → Blueprint**, connect the CivicOS repository, and
   select that branch.
3. When prompted, enter the Brevo API key as `BREVO_API_KEY` and the verified
   sender email as `MAIL_FROM`. Do not use the Gmail App Password here.
4. Wait for the database, API, and static site to deploy. Open
   `https://civicos-demo-web.onrender.com` to register and test a verification
   email.

The Blueprint expects the public URLs
`https://civicos-demo-web.onrender.com` and
`https://civicos-demo-api.onrender.com`. If Render requires different service
names, update `FRONTEND_URL` and `FRONTEND_ORIGIN` on the API, and
`VITE_API_URL` on the frontend to match the actual URLs, then redeploy the
frontend. The deployed database starts empty; local users and reports are not
copied automatically.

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

# CivicOS Frontend

CivicOS is a public infrastructure reporting and management portal. This
frontend is a React single-page application built with Vite.

## Features

- Citizen, administrator, and department dashboards
- Citizen account registration with email verification
- Issue reporting with category, priority, address or landmark, map location,
  and optional evidence photo
- Issue status tracking, administrative assignment, and citizen notifications
- Interactive issue maps, hotspot views, and civic insights
- English and Hindi language support, responsive layouts, and dark mode
- In-app FAQ assistant for citizens

## Requirements

- Node.js and npm
- The CivicOS API running locally at `http://localhost:8080`

The API uses PostgreSQL. See the [API README](../backend/civicos-api/README.md)
for backend and local email setup instructions.

## Run locally

From the `frontend` directory:

```powershell
npm install
npm run dev
```

Open the URL printed by Vite, usually `http://localhost:5173`. Start the API
separately before signing in or using features that load or save data.

## Test from another device on the same Wi-Fi

The default email verification URL uses `localhost`, which only points to the
device opening the link. For local testing across devices on the same network:

1. On the computer running CivicOS, run `ipconfig` and note its Wi-Fi IPv4
   address (for example, `192.168.1.25`).
2. Stop the running API with Ctrl+C. In its PowerShell window, set the frontend
   URL and CORS origin to that address, then restart the API:

   ```powershell
   $env:FRONTEND_URL = "http://192.168.1.25:5173"
   $env:FRONTEND_ORIGIN = "http://192.168.1.25:5173"
   Set-Location D:\CivicOS\backend\civicos-api
   .\mvnw.cmd spring-boot:run
   ```

   Replace `192.168.1.25` with the computer's actual Wi-Fi IPv4 address. Keep
   the Gmail SMTP variables configured in this same PowerShell session if
   sending real verification emails.
3. In a separate PowerShell window, start Vite so other devices on the local
   network can reach it:

   ```powershell
   Set-Location D:\CivicOS\frontend
   npm run dev -- --host 0.0.0.0
   ```

4. On both devices, open `http://192.168.1.25:5173` (using that same IP). The
   verification link in new emails will use this address, and the frontend will
   send API requests to the backend on the same computer. Allow Node.js and
   Java through Windows Firewall for private networks if prompted.

This is for devices on the same trusted Wi-Fi only. To use CivicOS from anywhere
on the internet, deploy the frontend and API to public HTTPS addresses and set
`FRONTEND_URL`, `FRONTEND_ORIGIN`, and `VITE_API_URL` to those deployed URLs.

## Available commands

Run these from the `frontend` directory:

| Command | Description |
| --- | --- |
| `npm run dev` | Start the Vite development server |
| `npm run lint` | Run Oxlint |
| `npm run build` | Create the production build in `dist/` |
| `npm run preview` | Preview the production build locally |

## API URL

By default, the Axios client connects to port `8080` on the same hostname used
to open the frontend. Set `VITE_API_URL` to override it (include `/api`), and
configure the API's `FRONTEND_ORIGIN` to match the browser origin so its CORS
policy allows the frontend.

## Maps

Issue location selection and community maps use Leaflet and OpenStreetMap map
tiles. An internet connection is needed to load the map tiles.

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

## Available commands

Run these from the `frontend` directory:

| Command | Description |
| --- | --- |
| `npm run dev` | Start the Vite development server |
| `npm run lint` | Run Oxlint |
| `npm run build` | Create the production build in `dist/` |
| `npm run preview` | Preview the production build locally |

## API URL

The Axios client uses `http://localhost:8080/api` by default. To connect the
frontend to a different API host, update the `baseURL` in
[`src/api/axios.js`](./src/api/axios.js). Configure the API's
`FRONTEND_ORIGIN` to match the browser origin so its CORS policy allows the
frontend.

## Maps

Issue location selection and community maps use Leaflet and OpenStreetMap map
tiles. An internet connection is needed to load the map tiles.

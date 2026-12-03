# WayHome Frontend

React 18, Vite, Tailwind CSS, and React Router frontend. The production site is hosted on Vercel at <https://wayhomelive.vercel.app/>.

## Local development

Requirements: Node.js 20 or later and npm (React Router 7 requires Node 20+).

```powershell
npm ci
```

Create `.env.local` in this directory:

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

Run the Vite development server:

```powershell
npm run dev
```

Open the URL Vite prints in the terminal (this project config uses <http://localhost:4173/>). Start the backend separately; setup instructions are in [`../backend/README.md`](../backend/README.md).

## Checks

Run frontend unit tests with `npm test` and create the production bundle with `npm run build`.

See the [root README](../README.md) for the architecture, database design, live service links, and project overview.

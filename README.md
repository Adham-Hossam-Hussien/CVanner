# CVanner

CVanner compares a CV with a job offer. It shows how well the two match, what the CV is missing for that job, and what the candidate should do to improve their chances of being accepted.

> **Status:** early development. The repository holds the starter React app and an empty backend folder. Nothing described under "How it will work" is built yet.

## How it will work

1. **Input.** The candidate provides a CV and the job offer they want to apply for.
2. **Extraction.** The service pulls the text out of the CV.
3. **Parsing.** That text is sorted into structured data, such as skills, experience and education.
4. **Matching.** The parsed CV is compared with what the job offer asks for.
5. **Result.** The candidate sees how closely they match, which requirements they don't meet, and what to work on for each one.

## Tech stack

- **Frontend:** React 19, JavaScript, Vite 8
- **Linting:** Oxlint
- **Backend:** not chosen yet

## Run locally

Requires Node.js 20.19 or later in the 20.x line, or 22.12 or later.

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173.

Run these from `frontend/`:

| Command | What it does |
| --- | --- |
| `npm run dev` | Start the dev server with hot reload |
| `npm run build` | Build for production into `dist/` |
| `npm run preview` | Serve the production build locally |
| `npm run lint` | Run Oxlint |

## Project structure

```text
backend/          Empty for now
frontend/
  public/         Static files served as they are
  src/            React app
  index.html      Page shell
  vite.config.js  Vite configuration
```

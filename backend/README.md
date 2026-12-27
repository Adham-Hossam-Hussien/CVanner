# CVanner

CVanner compares a CV with a job offer. The goal is to show how well the two match, what the CV is missing for that job, and what the candidate should do to improve their chances of being accepted.

> **Status:** early development. The backend can read a PDF CV, save candidates and jobs, and score how well their skills match. The site has a landing page and a page where a job seeker uploads a CV, pastes a whole job offer or a link to it, and sees the match.

## How it works

1. **Input.** The API takes a CV as a PDF, and a job with a title, a description and a list of required skills.
2. **Extraction.** The backend pulls the text out of the PDF.
3. **Parsing.** It finds the email, phone number, GitHub and LinkedIn links, and asks the skill service in `nlp/` for the skills. It knows over 13,000, for many kinds of jobs.
4. **Matching.** The score is the percentage of the job's required skills that the candidate has.
5. **Ranking.** Candidates who have been scored for a job can be listed from best match to worst.

Not built yet:

- Returning the missing skills from the API (the screen works them out itself)
- Advice on what to improve
- Reading experience and education from the CV
- Reliably matching two different wordings of the same skill
- Telling required skills from nice-to-have ones

## Tech stack

- **Frontend:** React 19, JavaScript, Vite 8, Oxlint
- **Backend:** Java 21, Spring Boot 4.1, Spring Data JPA, Maven
- **Skill service:** Python 3.12, FastAPI, spaCy, a small language model (all-MiniLM-L6-v2), and the ESCO skill list
- **Database:** MySQL
- **PDF reading:** Apache PDFBox 3
- **Job links:** Apache HttpClient 5 and jsoup

## Run locally

The commands below are for PowerShell. Start each block from the repository root.

### Start everything

Install these first: JDK 21, Python 3.12, Node.js 22.12 or later, and MySQL. Then create the database in MySQL:

```sql
CREATE DATABASE resume_ats;
```

Run this each time you want to use CVanner:

```powershell
powershell -ExecutionPolicy Bypass -File start.ps1
```

The first run asks for your MySQL login and downloads what's missing, which takes a few minutes. The skill service, the backend and the site then open in three windows. Close the windows to stop them.

Your login is saved in `backend/local.properties`, which Git ignores. If you typed it wrong, delete that file and run the command again.

The sections below explain how to start each part by hand.

### Skill service

The backend needs this running to read a CV or a job offer. See [nlp/README.md](../nlp/README.md) for the setup, then start it from `nlp/`:

```powershell
.\.venv\Scripts\uvicorn app.main:app --port 8090
```

To run it at another address, set `SKILL_SERVICE_URL` for the backend.

### Backend

Requires JDK 21 and a running MySQL server. Maven doesn't need installing, because the included wrapper downloads it.

1. Create the database in MySQL:

   ```sql
   CREATE DATABASE resume_ats;
   ```

2. If you don't have `backend/local.properties` yet, set your own MySQL login for this terminal. The password isn't stored in the project, so the backend can't connect without it:

   ```powershell
   $env:SPRING_DATASOURCE_USERNAME = "your-mysql-user"
   $env:SPRING_DATASOURCE_PASSWORD = "your-mysql-password"
   ```

3. Start the server from the same terminal:

   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```

The API runs at http://localhost:8081. Tables are created on first start.

To run the tests, use `.\mvnw.cmd test` from `backend/`. They need the database too.

### Frontend

Requires Node.js 20.19 or later in the 20.x line, or 22.12 or later.

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:5173. The landing page is at `/` and the matching page is at `/check.html`.

In development, requests to `/api` are forwarded to the backend at http://localhost:8081, so call paths like `/api/jobs/find-skills` without a host. This applies only to `npm run dev`. A deployed site will need its own routing to the backend.

Run these from `frontend/`:

| Command | What it does |
| --- | --- |
| `npm run dev` | Start the dev server with hot reload |
| `npm run build` | Build for production into `dist/` |
| `npm run preview` | Serve the production build locally |
| `npm run lint` | Run Oxlint |

## Put it online

See [DEPLOY.md](../DEPLOY.md).

## API

There is no login yet, so the addresses marked "hidden" answer 404. They show other people's CV details or job offers, and the site doesn't use them. To use them on your own computer, add `lists.enabled=true` to `backend/local.properties` and restart the backend. Don't turn them on for a public site.

### Limits on input

Input that breaks a limit gets a `400` or `413`, and nothing is saved.

| Input | Limit |
| --- | --- |
| PDF | 1 MB, 50 pages, 100,000 characters of text. Broken files and files with a password are refused |
| Candidate name | 120 characters |
| Job | Title of 255 characters, description of 10,000, and 1 to 500 skills of 100 characters |
| Job offer text | 100,000 characters |
| Any other request | 1 MB |

Names and titles are cleaned of line breaks and invisible control characters. Characters like `<` and `'` are kept, because real names and offers use them. Queries go through Spring Data, which sends values apart from the SQL, and React shows them as text. Keep it that way: don't build SQL from strings, and don't use `dangerouslySetInnerHTML`.

### Resumes

Send the PDF as form data in a field called `file`.

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/resumes` | Return the text of the PDF |
| POST | `/api/resumes/extract-contact-info` | Return the contact details found |
| POST | `/api/resumes/analyze-and-save` | Extract contact details and skills, then save the candidate. Also needs a `name` field. The answer includes a secret `cvCode` |

### Candidates

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/candidates` | Hidden. Create a candidate from JSON: `name`, `email`, `skillNames`, and optional `phone`, `githubUrl`, `linkedinUrl` |
| GET | `/api/candidates/page` | Hidden. List all candidates, in pages |
| GET | `/api/candidates/search?name=` | Hidden. Search by name |
| GET | `/api/candidates/search/skill?skillName=` | Hidden. Search by skill |
| GET | `/api/candidates/search/by-job?jobId=&minScore=` | Hidden. Find candidates scored at or above `minScore` for a job |
| GET | `/api/candidates/search/by-job/page?jobId=&minScore=` | Hidden. The same search, in pages |

### Jobs

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/jobs` | Create a job from JSON: `title`, `description`, `requiredSkillNames` |
| POST | `/api/jobs/read-link` | Return the text of the job offer at a link, from JSON: `url`. Nothing is saved |
| POST | `/api/jobs/find-skills` | Return the skills named in `text`, without saving anything |
| GET | `/api/jobs/page?title=` | Hidden. Search jobs by title, in pages |

`read-link` opens only public `http` and `https` addresses on their normal ports. Addresses on this machine or a private network are refused, also after a redirect. It can't read pages that need a login or build the offer with JavaScript.

One visitor can open 10 links per minute and upload 30 CVs per hour, and gets a `429` with a `Retry-After` header after that. Change the numbers with `job-link.max-per-minute` and `upload.max-per-hour` in `application.properties`. Visitors are told apart by IP address, and the counts are kept in memory by each server. Behind Vercel and Railway, `visitor.behind-proxy=true` makes the backend use the visitor's address instead of the proxy's. The `online` profile turns it on. Leave it off anywhere else, because visitors could then make up an address.

### Skills

| Method | Path | What it does |
| --- | --- | --- |
| GET | `/api/skills/all` | List the names of all known skills |

### Matches

| Method | Path | What it does |
| --- | --- | --- |
| POST | `/api/matches/candidates/{candidateId}/jobs/{jobId}` | Calculate and save a match score. Needs the CV's `cvCode` in the `X-CV-Code` header, and answers 404 without it |
| DELETE | `/api/matches/candidates/{candidateId}` | Delete a CV and all its checks. Needs the CV's `cvCode` in the `X-CV-Code` header |
| GET | `/api/matches/jobs/{jobId}/ranking` | Hidden. Rank the candidates already scored for a job |

Paths ending in `/page` also accept `page` (starts at 0), `size` (up to 100), `sortBy` and `direction` (`ASC` or `DESC`).

## Project structure

```text
backend/
  pom.xml             Dependencies and build settings
  mvnw, mvnw.cmd      Maven wrapper
  src/main/java/com/example/resumeats/
    controller/       API endpoints
    service/          PDF and job link reading, parsing and match scoring
    repository/       Database queries
    Entity/           Database tables
    dto/              Request and response shapes
    exception/        Error handling
  src/main/resources/ Configuration
  src/test/           Tests
nlp/                  Python service that finds skills
frontend/
  public/             Static files served as they are
  src/                React app and styles
  index.html          Landing page (static, no React)
  check.html          Shell for the matching page
  vite.config.js      Vite configuration
```

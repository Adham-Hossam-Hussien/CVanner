# Put CVanner online

The site runs on Vercel. The backend, the skill service and MySQL run on Railway. Visitors only see the Vercel address, which passes `/api` on to the backend.

Don't type a password or key into a file in this repository. Railway fills in the database login itself.

## 1. Railway

Make one project with three services. In the Add menu, choose GitHub Repository and paste the link of this repository. It's public, so Railway needs no access to the GitHub account.

| Service | Source | Root directory | Health check | Serverless |
| --- | --- | --- | --- | --- |
| `MySQL` | Railway's MySQL database | | | Leave as it is |
| `nlp` | This repository | `/nlp` | `/health` | On |
| `backend` | This repository | `/backend` | `/api/health` | On |

Railway finds the Dockerfile in each folder. Serverless lets a service sleep when nobody visits, and the first visit after that takes longer. Changing it for MySQL ends Railway's support for that database. On the free plan it sleeps by itself.

Variables of `nlp`:

```text
PORT=8090
```

Variables of `backend`:

```text
PORT=8081
MYSQLHOST=${{MySQL.MYSQLHOST}}
MYSQLPORT=${{MySQL.MYSQLPORT}}
MYSQLUSER=${{MySQL.MYSQLUSER}}
MYSQLPASSWORD=${{MySQL.MYSQLPASSWORD}}
MYSQLDATABASE=${{MySQL.MYSQLDATABASE}}
SKILL_SERVICE_URL=http://${{nlp.RAILWAY_PRIVATE_DOMAIN}}:8090
ORIGIN_SECRET=${{secret(48)}}
```

Railway makes a random value for `ORIGIN_SECRET`. Give only `backend` a public address, under Settings, Networking. `nlp` and `MySQL` stay private.

New code doesn't go online by itself. After a merge, open the service, press Ctrl+K and choose "Deploy latest commit".

## 2. Vercel

1. Check that `frontend/vercel.json` has the public address of `backend`. Visitors' CVs are sent there, so it must be the exact address Railway shows.
2. Import this repository and set the root directory to `frontend`. Vercel recognises Vite by itself.
3. Copy the value of `ORIGIN_SECRET` from Railway into an environment variable with the same name in Vercel. Vercel adds it to every request, so the backend knows the visitor's address is real. Without it, the limits count all visitors of the site together.

## 3. Check it

- `https://<backend address>/api/health` answers `{"status":"ok"}`.
- `https://<backend address>/api/candidates/page` answers 404. If it shows a list, take the backend offline: `lists.enabled` must be off.
- A CV check on the site gives a score.
- A link to a job offer opens.
- Eleven links in a minute from one computer are refused, while another connection can still open one. If the other one is refused too, `ORIGIN_SECRET` isn't the same in Vercel and Railway.

## Limits of the free plans

- Railway's free plan gives each service 0.5 GB of memory and $5 of use a month. When the credit is used up, the services stop until the next month.
- If MySQL runs out of memory, add `--performance-schema=OFF --innodb-buffer-pool-size=64M` to its start command.

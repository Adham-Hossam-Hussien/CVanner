# Put CVanner online

The site runs on Vercel. The backend, the skill service and MySQL run on Railway. Visitors only see the Vercel address, which passes `/api` on to the backend.

Don't type a password or key into a file in this repository. Railway fills in the database login itself.

## 1. Railway

Make one empty project with three services, and set everything up before the first deploy.

| Service | Source | Root directory | Config file |
| --- | --- | --- | --- |
| `MySQL` | Railway's MySQL database | | |
| `nlp` | This repository | `/nlp` | `/nlp/railway.json` |
| `backend` | This repository | `/backend` | `/backend/railway.json` |

Variables of `nlp`:

```text
PORT=8090
```

Variables of `backend`:

```text
MYSQLHOST=${{MySQL.MYSQLHOST}}
MYSQLPORT=${{MySQL.MYSQLPORT}}
MYSQLUSER=${{MySQL.MYSQLUSER}}
MYSQLPASSWORD=${{MySQL.MYSQLPASSWORD}}
MYSQLDATABASE=${{MySQL.MYSQLDATABASE}}
SKILL_SERVICE_URL=http://${{nlp.RAILWAY_PRIVATE_DOMAIN}}:8090
```

Give only `backend` a public address, under Settings, Networking. `nlp` and `MySQL` stay private.

Turn on Serverless for all three services, so they sleep when nobody visits. The first visit after a quiet time then takes longer.

## 2. Vercel

1. In `frontend/vercel.json`, replace `backend-address.invalid` with the public address of `backend`. Use the exact address Railway shows, because visitors' CVs are sent there.
2. Import this repository in Vercel and set the root directory to `frontend`. Vercel recognises Vite by itself.

## 3. Check it

- `https://<backend address>/api/health` answers `{"status":"ok"}`.
- `https://<backend address>/api/candidates/page` answers 404. If it shows a list, take the backend offline: `lists.enabled` must be off.
- A CV check on the site gives a score.
- A link to a job offer opens.
- Eleven links in a minute from one computer are refused, while another connection can still open one. If the other one is refused too, the backend sees the proxy's address instead of the visitor's.

## Limits of the free plans

- Railway's free plan gives each service 0.5 GB of memory and $5 of use a month. When the credit is used up, the services stop until the next month.
- If MySQL runs out of memory, add `--performance-schema=OFF --innodb-buffer-pool-size=64M` to its start command.

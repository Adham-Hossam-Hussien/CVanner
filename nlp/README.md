# CVanner skill service

A small Python service that finds skills in the text of a CV or a job offer, for any kind of job. The Spring Boot backend calls it, so start this service first.

It runs on your own machine, has no fees and sends text nowhere. It doesn't store the text or write it to its logs.

## Run it

Requires Python 3.12. From `nlp/`, in PowerShell:

```powershell
python -m venv .venv
.\.venv\Scripts\pip install -r requirements-dev.txt
.\.venv\Scripts\python scripts\fetch_model.py
.\.venv\Scripts\uvicorn app.main:app --port 8090
```

`fetch_model.py` downloads a small language model (23 MB) once. The first start takes longer, because the service works out the meaning of every skill name and keeps the result in `data/.cache`.

It listens on http://127.0.0.1:8090, which only this computer can reach. Try it at http://127.0.0.1:8090/docs.

| Method | Path | What it does |
| --- | --- | --- |
| GET | `/health` | Says whether the service is ready and how many skills it knows |
| GET | `/skills` | Returns the names of all the skills it knows |
| POST | `/skills` | Takes `{"text": "..."}` and returns the skills found, with each place they were named |

## How it finds skills

1. It compares the text with the skill names in `data/`. Plurals and word endings may differ, so "managing staff" finds "manage staff".
2. When names overlap, the longest wins. "React Native" isn't also "React".
3. Names that are everyday words, such as Go and Excel, need their capital letter.
4. Skills the person says they don't have are left out, such as "no experience with Docker".

5. In the rest of the text it looks at list items and short phrases, and compares their meaning with the known skills. A very close one counts as the known skill, so "Forklift" becomes "operate forklift". A less close one is kept in its own words, because calling it the nearest skill would often be wrong.

It still misses skills, and some of what it finds isn't a skill. Two different wordings of one skill, such as "stock control" and "inventory management", only match if the lists connect them. The model rates such pairs no closer than "sales" and "marketing", so it can't be trusted to join them.

## Skill lists

| File | What it holds |
| --- | --- |
| `data/esco_skills.csv` | The ESCO skills in English. Written by `scripts/fetch_esco.py`, so don't edit it |
| `data/extra_skills.json` | Software, everyday wording and spellings that ESCO lacks. `exact` names need matching capitals |
| `data/ignored_names.txt` | ESCO names that are too general or have another meaning |

This service uses the ESCO classification of the European Commission. CVanner adds its own names to it and leaves some out.

The language model is [all-MiniLM-L6-v2](https://huggingface.co/sentence-transformers/all-MiniLM-L6-v2), under the Apache 2.0 licence. It runs on your computer.

## Check it

```powershell
.\.venv\Scripts\python -m pytest
.\.venv\Scripts\python scripts\measure.py -v
```

`measure.py` compares the service with the made-up CVs and offers in `tests/cases`, where skills are marked by hand. Use only the `tune` cases to improve the lists. The `held_out` cases helped choose how close a meaning must be. The `fresh` cases show how it does on jobs it wasn't adjusted for, so don't change anything just to make them pass.

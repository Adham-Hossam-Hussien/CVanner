"""Download the English ESCO skills through the official API and save the parts we use.

Run from nlp/:  python scripts/fetch_esco.py
Finished pages are kept in data/.pages, so a stopped run can be started again.
"""
import csv
import gzip
import json
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

API = "https://ec.europa.eu/esco/api/search?type=skill&language=en&text=&limit={}&offset={}&full={}"
PAGE_SIZE = 20  # larger pages take the server much longer
WORKERS = 2
DATA = Path(__file__).resolve().parent.parent / "data"
PAGES = DATA / ".pages"


def get(limit, page, full="true", tries=4):
    """The API's offset counts pages, not skills."""
    request = urllib.request.Request(API.format(limit, page, full), headers={"Accept-Encoding": "gzip"})
    for attempt in range(tries):
        try:
            with urllib.request.urlopen(request, timeout=120) as response:
                body = response.read()
                if response.headers.get("Content-Encoding") == "gzip":
                    body = gzip.decompress(body)
                return json.loads(body)
        except (OSError, ValueError):
            if attempt == tries - 1:
                raise
            time.sleep(3 * (attempt + 1))


def get_skills(page):
    try:
        return get(PAGE_SIZE, page)["_embedded"]["results"]
    except urllib.error.HTTPError:
        pass
    # One broken record makes its whole page fail, so ask for the skills one by one
    skills = []
    for position in range(page * PAGE_SIZE, (page + 1) * PAGE_SIZE):
        try:
            skills += get(1, position, tries=2)["_embedded"]["results"]
        except urllib.error.HTTPError:
            [skill] = get(1, position, full="false")["_embedded"]["results"]
            print(f"Only the name could be read: {skill['title']}", flush=True)
            skills.append(skill)
    return skills


def fetch_page(page):
    target = PAGES / f"{page}.json"
    if target.exists():
        return json.loads(target.read_text(encoding="utf-8"))
    rows = []
    for skill in get_skills(page):
        name = skill["preferredLabel"].get("en") or skill["title"]
        kinds = (skill.get("_links") or {}).get("hasSkillType") or [{}]
        rows.append(
            {
                "uri": skill["uri"],
                "name": name,
                "kind": kinds[0].get("uri", "").rsplit("/", 1)[-1],
                "other_names": (skill.get("alternativeLabel") or {}).get("en", []),
            }
        )
    target.write_text(json.dumps(rows), encoding="utf-8")
    return rows


def main():
    PAGES.mkdir(parents=True, exist_ok=True)
    total = get(1, 0)["total"]
    pages = range((total + PAGE_SIZE - 1) // PAGE_SIZE)
    skills = {}
    with ThreadPoolExecutor(WORKERS) as pool:
        for done, rows in enumerate(pool.map(fetch_page, pages), 1):
            skills.update((row["uri"], row) for row in rows)
            if done % 50 == 0:
                print(f"{done}/{len(pages)} pages", flush=True)
    if len(skills) != total:
        raise SystemExit(f"Expected {total} skills but got {len(skills)}. Nothing was saved.")

    with open(DATA / "esco_skills.csv", "w", encoding="utf-8", newline="") as file:
        writer = csv.writer(file, lineterminator="\n")
        writer.writerow(["uri", "kind", "name", "other_names"])
        for row in sorted(skills.values(), key=lambda row: row["uri"]):
            others = "|".join(n.replace("|", " ").strip() for n in row["other_names"])
            writer.writerow([row["uri"], row["kind"], row["name"], others])
    print(f"Saved {len(skills)} skills")


if __name__ == "__main__":
    main()

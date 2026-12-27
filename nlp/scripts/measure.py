"""Compare the service with the hand-marked test texts.

[[skill]] should be found and {{skill}} should not. A marked skill counts as found
when a match touches it. A match that touches no mark counts as wrong.

Run from nlp/:  python scripts/measure.py [-v]
"""
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

CASES = Path(__file__).resolve().parent.parent / "tests" / "cases"
MARK = re.compile(r"\[\[(.+?)\]\]|\{\{(.+?)\}\}")


def read_case(path):
    text, wanted, denied, last = "", [], [], 0
    marked = path.read_text(encoding="utf-8")
    for match in MARK.finditer(marked):
        text += marked[last : match.start()]
        span = (len(text), len(text) + len(match[1] or match[2]))
        (wanted if match[1] else denied).append(span)
        text += match[1] or match[2]
        last = match.end()
    return text + marked[last:], wanted, denied


def measure(finder, group):
    totals = {"wanted": 0, "found": 0, "matches": 0, "wrong": 0}
    details = []
    for path in sorted((CASES / group).glob("*.txt")):
        text, wanted, _ = read_case(path)
        spans = [(s, e, f.skill.name) for f in finder.find(text) for s, e, _ in f.mentions]
        touches = lambda a, b: a[0] < b[1] and b[0] < a[1]
        missed = [text[w[0] : w[1]] for w in wanted if not any(touches(w, s) for s in spans)]
        wrong = [f"{text[s[0]:s[1]]} ({s[2]})" for s in spans if not any(touches(w, s) for w in wanted)]
        totals["wanted"] += len(wanted)
        totals["found"] += len(wanted) - len(missed)
        totals["matches"] += len(spans)
        totals["wrong"] += len(wrong)
        details.append((path.stem, missed, wrong))
    totals["recall"] = totals["found"] / totals["wanted"]
    totals["precision"] = 1 - totals["wrong"] / max(1, totals["matches"])
    return totals, details


if __name__ == "__main__":
    from app.finder import SkillFinder

    finder = SkillFinder()
    for group in ("tune", "held_out", "fresh"):
        totals, details = measure(finder, group)
        print(
            f"{group}: found {totals['found']}/{totals['wanted']} ({totals['recall']:.0%}), "
            f"right {totals['matches'] - totals['wrong']}/{totals['matches']} ({totals['precision']:.0%})"
        )
        if "-v" in sys.argv and group == "tune":
            for name, missed, wrong in details:
                print(f"  {name}\n    missed: {missed}\n    wrong:  {wrong}")

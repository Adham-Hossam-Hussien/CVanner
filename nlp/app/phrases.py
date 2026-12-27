"""Picks the phrases of a text that may be skills, by where they stand.

People name skills in lists and bullet points. A whole list item is a good sign, two or more
words inside a sentence are a weaker one, and a single word inside a sentence is none.
"""
import re
from dataclasses import dataclass

MOST_WORDS = 4

_BREAK = re.compile(r"[,;:.()/|\n]|\b(?:and|or|but)\b", re.IGNORECASE)
_WORD = re.compile(r"[^\W\d_][\w+#]*")
_BULLET = re.compile(r"\s*[-•*·–▪]\s")
_SKILL_HEADING = re.compile(r"\b(?:skills?|tools|technologies|competenc\w*|requirements?|languages|software|qualif\w*)\b", re.IGNORECASE)
_OTHER_HEADING = re.compile(r"(?:work |professional )?(?:experience|education|profile|summary|employment)\b", re.IGNORECASE)

# Words that end a phrase
_SMALL = set(
    "a an the of for to in on at by with from into over under about as is are was were be been being have has had "
    "i we you they he she it our your my their his her its this that these those who which what when where while "
    "before after during until than then so if not no yes all each every both more most other some any such up down "
    "out off per via do does did can will would should must may around near within plus".split()
)
# Words that say nothing about the skill when they stand at its edge: "strong", "experience"
_FILLER = set(
    "good strong excellent basic solid proven great clear safe daily new better experience experienced knowledge "
    "skill skills understanding ability valid own needed required awareness licence eye lead led handle handled run "
    "ran give gave use used using keep kept make made plan planned carried work worked working write wrote improve "
    "support supported deliver look looked prepared read".split()
)


@dataclass(frozen=True)
class Phrase:
    start: int
    end: int
    words: int
    whole_item: bool


def phrases(text):
    """`text` has its wrapped lines joined already."""
    position, in_skills = 0, False
    for line in text.split("\n"):
        start, position = position, position + len(line) + 1
        plain = line.strip()
        if not plain:
            continue
        bullet = bool(_BULLET.match(line))
        if not bullet and "," not in plain and len(plain.split()) <= MOST_WORDS:
            # A short line is a heading or a job title, unless it stands in a list of skills
            if _SKILL_HEADING.search(plain):
                in_skills = True
                continue
            if not in_skills or _OTHER_HEADING.match(plain):
                in_skills = False
                continue
        is_list = bullet or in_skills or plain.count(",") >= 2
        yield from _in_line(line, start, is_list)


def _in_line(line, offset, is_list):
    edges = [0, *(edge for match in _BREAK.finditer(line) for edge in match.span()), len(line)]
    for begin, end in zip(edges[::2], edges[1::2]):
        runs = [[]]
        for word in _WORD.finditer(line, begin, end):
            if word[0].lower() in _SMALL:
                runs.append([])
            else:
                runs[-1].append(word)
        runs = [run for run in runs if run]
        for run in map(_without_filler, runs):
            whole = is_list and len(runs) == 1 and len(run) <= MOST_WORDS
            for first in range(len(run)):
                for last in range(first, min(first + MOST_WORDS, len(run))):
                    words = last - first + 1
                    is_item = whole and words == len(run)
                    if words > 1 or is_item:
                        yield Phrase(offset + run[first].start(), offset + run[last].end(), words, is_item)


def _without_filler(run):
    while run and run[0][0].lower() in _FILLER:
        run = run[1:]
    while run and run[-1][0].lower() in _FILLER:
        run = run[:-1]
    return run

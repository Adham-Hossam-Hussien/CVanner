"""Finds skills named in a CV or a job offer."""
import csv
import hashlib
import json
import os
import re
import sys
from dataclasses import dataclass, field
from functools import lru_cache
from pathlib import Path

import numpy as np
import snowballstemmer
import spacy

from .meaning import Meaning
from .phrases import phrases

DATA = Path(__file__).resolve().parent.parent / "data"

# How close a phrase must be in meaning to a known skill, from 0 to 1. Chosen with
# scripts/measure.py on the "tune" and "held_out" texts.
_CLOSE_ITEM_OF_ONE_WORD = 0.75
_CLOSE_ITEM = 0.65
_CLOSE_IN_SENTENCE = 0.9
# From here on it is the known skill. Below, it is a skill that keeps its own words.
_SAME = 0.85

# Far more than a CV or an offer has. It keeps a huge text from holding up the service.
_MOST_WORDINGS = 2000

# "I have no experience with X", "never worked with X or Y"
_DENIED_BEFORE = re.compile(
    r"\b(?:no|without|lack(?:ing)?|little)\s+(?:\w+\s+){0,2}(?:experience|knowledge|skills?|training)\b[^.;,\n]*$"
    r"|\b(?:never|not|haven't|don't)\s+(?:yet\s+)?(?:worked|used|learned|learnt|tried|know|have experience)\b[^.;,\n]*$",
    re.IGNORECASE,
)
# "no X experience"
_NO = re.compile(r"\b(?:no|without)\s+(?:\w+\s+)?$", re.IGNORECASE)
_EXPERIENCE = re.compile(r"\s+(?:experience|knowledge|skills?)\b", re.IGNORECASE)
_BUT = re.compile(r"\b(?:but|however|although)\b", re.IGNORECASE)

# "carry out wound care" is simply "wound care" in a CV
_EMPTY_VERB = re.compile(r"^(?:carry out|perform|conduct|execute|apply|undertake|practi[sc]e)\s+(?=\S+\s+\S)", re.IGNORECASE)
_SMALL_WORDS = {"a", "an", "and", "at", "by", "for", "from", "in", "of", "on", "or", "the", "to", "up", "with"}

_AFTER_A_SKILL = {"and", "or", "experience", "knowledge", "skills", "programming", "development", "developer", "certification"}

_stem = lru_cache(maxsize=100_000)(snowballstemmer.stemmer("english").stemWord)


@dataclass(frozen=True)
class Skill:
    id: str
    name: str
    source: str


@dataclass
class Found:
    skill: Skill
    mentions: list = field(default_factory=list)


def _singular(word):
    if len(word) > 3 and word.endswith("s") and not word.endswith(("ss", "us", "is", "ics")):
        return word[:-3] + "y" if word.endswith("ies") and len(word) > 4 else word[:-1]
    return word


def _flatten(text):
    """Join wrapped lines and split hyphens, without moving any character."""
    text = re.sub(r"\n(?=[a-z])", " ", text)
    return re.sub(r"(?<=\w)[-‐‑–](?=\w)", " ", text)


class _Names:
    """Finds names in a list of words. A dictionary holds 100,000 names in a few megabytes."""

    def __init__(self):
        self._skill_ids = {}
        self._longest = {}  # by first word

    def add(self, words, skill_id):
        name = tuple(map(sys.intern, words))
        self._skill_ids.setdefault(name, skill_id)
        self._longest[name[0]] = max(len(name), self._longest.get(name[0], 0))

    def find(self, words):
        for start, first in enumerate(words):
            for end in range(start + 1, min(start + self._longest.get(first, 0), len(words)) + 1):
                skill_id = self._skill_ids.get(tuple(words[start:end]))
                if skill_id is not None:
                    yield start, end, skill_id


class SkillFinder:
    def __init__(self, data=DATA):
        self._nlp = spacy.blank("en")
        self._skills = {}
        # One word: only plurals may differ, because "accountant" is not "accounting".
        # Several words: endings may differ, so "managing staff" finds "manage staff".
        self._words = _Names()
        self._phrases = _Names()
        # Names that are also everyday words, such as Go and Excel: capitals must match
        self._exact = _Names()
        self._load(data)
        _stem.cache_clear()
        self._meaning = Meaning(data / "model")
        self._known, self._known_vectors = self._load_vectors(data / ".cache")

    def __len__(self):
        return len(self._skills)

    def names(self):
        return sorted({skill.name for skill in self._skills.values()}, key=str.lower)

    def _load(self, data):
        # A tokenizer of its own, because spaCy remembers every word it has seen
        split = spacy.blank("en").make_doc
        ignored = {
            line.strip().lower()
            for line in (data / "ignored_names.txt").read_text(encoding="utf-8").splitlines()
            if line.strip() and not line.startswith("#")
        }
        extra = json.loads((data / "extra_skills.json").read_text(encoding="utf-8"))
        exact = {name.lower() for row in extra for name in row.get("exact", [])}
        self._never = ignored | exact
        ids = {}
        # The first skill to claim a name keeps it, so main names go before other names
        claimed = {}
        others = []

        def claim(name, skill_id):
            key = name.lower()
            if len(key) < 2 or key in ignored or key in exact or key in claimed:
                return
            claimed[key] = (name, skill_id)
            # "CTA" is an abbreviation, but "cta" or "did" in small letters is not
            if skill_id.startswith("http") and len(name) <= 5 and name.isupper():
                self._exact.add([t.text for t in split(name)], skill_id)
                claimed[key] = None

        with open(data / "esco_skills.csv", encoding="utf-8", newline="") as file:
            esco = list(csv.DictReader(file))
        for row in esco:
            # "Java (computer programming)" is written "Java" in a CV
            name = re.sub(r"\s*\([^)]*\)\s*$", "", row["name"]).strip()
            ids.setdefault(name.lower(), row["uri"])
            self._skills[row["uri"]] = Skill(row["uri"], name, "esco")

        for row in extra:
            name = row["name"]
            skill_id = ids.get(name.lower())
            if skill_id is None:
                skill_id = "cvanner:" + re.sub(r"[^a-z0-9+#.]+", "-", name.lower()).strip("-")
            self._skills[skill_id] = Skill(skill_id, name, "esco" if skill_id.startswith("http") else "cvanner")
            claim(name, skill_id)
            others += [(other, skill_id) for other in row.get("other_names", [])]
            for spelling in row.get("exact", []):
                self._exact.add([t.text for t in split(spelling)], skill_id)
        self._everyday = others
        for other, skill_id in others:
            claim(other, skill_id)
        for row in esco:
            claim(re.sub(r"\s*\([^)]*\)\s*$", "", row["name"]).strip(), row["uri"])
        for row in esco:
            for other in filter(None, row["other_names"].split("|")):
                claim(re.sub(r"\s*\([^)]*\)\s*$", "", other).strip(), row["uri"])

        for row in esco:
            if _EMPTY_VERB.match(row["name"]):
                claim(_EMPTY_VERB.sub("", row["name"]), row["uri"])

        actions = {row["uri"] for row in esco if row["kind"] == "skill"}
        for name, skill_id in filter(None, claimed.values()):
            words = [t.lower_ for t in split(_flatten(name))]
            names, change = (self._words, _singular) if len(words) == 1 else (self._phrases, _stem)
            names.add(map(change, words), skill_id)
            if skill_id in actions and 2 <= len(words) <= 4 and not _SMALL_WORDS & set(words):
                # ESCO says "plan menus" where people write "menu planning"
                names.add(map(change, words[1:] + words[:1]), skill_id)

    def find(self, text):
        flat = _flatten(text)
        doc = self._nlp.make_doc(flat)
        lower = [t.lower_ for t in doc]
        matches = [
            match for match in self._exact.find([t.text for t in doc]) if not self._is_plain_word(doc, *match[:2])
        ]
        matches += self._words.find([_singular(word) for word in lower])
        matches += self._phrases.find([_stem(word) for word in lower])

        found = {}
        # Of overlapping names the longest wins: "React Native" is not also "React"
        for first, last, skill_id in _longest_first(matches):
            span = doc[first:last]
            if self._is_denied(flat, span.start_char, span.end_char):
                continue
            skill = self._skills[skill_id]
            entry = found.setdefault(skill.id, Found(skill))
            entry.mentions.append((span.start_char, span.end_char, _line(text, span.start_char)))
        named = [(doc[first:last].start_char, doc[first:last].end_char) for first, last, _ in matches]
        for start, end, skill in self._find_by_meaning(flat, named):
            entry = found.setdefault(skill.id, Found(skill))
            entry.mentions.append((start, end, _line(text, start)))
        for entry in found.values():
            entry.mentions.sort()
        return sorted(found.values(), key=lambda entry: entry.mentions[0])

    def _find_by_meaning(self, text, taken):
        """Skills in the parts of the text where no known name was found."""
        taken = list(taken)
        free = [
            phrase
            for phrase in phrases(text)
            if not _touches(phrase.start, phrase.end, taken)
            and text[phrase.start : phrase.end].lower() not in self._never
            and not self._is_denied(text, phrase.start, phrase.end)
        ]
        if not free:
            return []
        wordings = list(dict.fromkeys(text[p.start : p.end].lower() for p in free))[:_MOST_WORDINGS]
        closeness = self._meaning.vectors(wordings) @ self._known_vectors.T
        nearest = {
            wording: (float(row.max()), self._known[row.argmax()]) for wording, row in zip(wordings, closeness)
        }
        close = []
        for phrase in free:
            value, skill = nearest.get(text[phrase.start : phrase.end].lower(), (0, None))
            if not phrase.whole_item:
                limit = _CLOSE_IN_SENTENCE
            else:
                limit = _CLOSE_ITEM_OF_ONE_WORD if phrase.words == 1 else _CLOSE_ITEM
            if value >= limit:
                close.append((value + 0.03 * phrase.words, value, phrase, skill))
        result = []
        # The closest phrase wins its place, and longer ones go first when it's near
        for _, value, phrase, skill in sorted(close, key=lambda item: -item[0]):
            if _touches(phrase.start, phrase.end, taken):
                continue
            taken.append((phrase.start, phrase.end))
            if value < _SAME:
                words = " ".join(text[phrase.start : phrase.end].split()).lower()[:100]
                skill = Skill("text:" + words, words, "text")
            result.append((phrase.start, phrase.end, skill))
        return result

    def _load_vectors(self, cache):
        """The meaning of every known name. Working it out takes seconds, so it's kept on disk."""
        named = {}
        for skill in self._skills.values():
            if skill.name.lower() not in self._never:
                named.setdefault(skill.name, skill)
        for name, skill_id in self._everyday:
            if name.lower() not in self._never:
                named.setdefault(name, self._skills[skill_id])
        names = list(named)
        key = hashlib.sha256("\n".join([self._meaning.version, *names]).encode()).hexdigest()[:16]
        file = cache / f"{key}.npy"
        if file.exists():
            vectors = np.load(file)
        else:
            vectors = self._meaning.vectors(names)
            cache.mkdir(exist_ok=True)
            # Two copies of the service may start at once, so the file appears only when complete
            part = cache / f"{key}.{os.getpid()}.npy"
            np.save(part, vectors)
            part.replace(file)
        return [named[name] for name in names], vectors

    @staticmethod
    def _is_plain_word(doc, start, end):
        """ "Go through the list" starts a sentence, so its capital says nothing."""
        opens = start == 0 or doc[start - 1].is_space or doc[start - 1].text in ".!?•-*:"
        follows = doc[end] if end < len(doc) else None
        return bool(
            opens
            and follows is not None
            and follows.is_alpha
            and follows.is_lower
            and follows.text not in _AFTER_A_SKILL
        )

    @staticmethod
    def _is_denied(text, start, end):
        before = _BUT.split(text[max(0, start - 120):start])[-1]
        if _DENIED_BEFORE.search(before):
            return True
        return bool(_NO.search(before) and _EXPERIENCE.match(text, end))


def _longest_first(matches):
    """The matches that stay when, of any that overlap, only the longest one counts."""
    taken = set()
    for match in sorted(matches, key=lambda match: (match[0] - match[1], match[0])):
        places = range(match[0], match[1])
        if taken.isdisjoint(places):
            taken.update(places)
            yield match


def _touches(start, end, places):
    return any(start < stop and begin < end for begin, stop in places)


def _line(text, position):
    start = text.rfind("\n", 0, position) + 1
    end = text.find("\n", position)
    return text[start : end if end >= 0 else len(text)].strip(" \t\r-•*")

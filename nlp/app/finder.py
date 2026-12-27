"""Finds skills named in a CV or a job offer."""
import csv
import json
import re
from dataclasses import dataclass, field
from functools import lru_cache
from pathlib import Path

import snowballstemmer
import spacy
from spacy.matcher import PhraseMatcher
from spacy.tokens import Doc
from spacy.util import filter_spans

DATA = Path(__file__).resolve().parent.parent / "data"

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


class SkillFinder:
    def __init__(self, data=DATA):
        self._nlp = spacy.blank("en")
        self._skills = {}
        # One word: only plurals may differ, because "accountant" is not "accounting".
        # Several words: endings may differ, so "managing staff" finds "manage staff".
        self._words = PhraseMatcher(self._nlp.vocab, attr="NORM")
        self._phrases = PhraseMatcher(self._nlp.vocab, attr="NORM")
        # Names that are also everyday words, such as Go and Excel: capitals must match
        self._exact = PhraseMatcher(self._nlp.vocab, attr="ORTH")
        self._load(data)

    def __len__(self):
        return len(self._skills)

    def names(self):
        return sorted({skill.name for skill in self._skills.values()}, key=str.lower)

    def _load(self, data):
        ignored = {
            line.strip().lower()
            for line in (data / "ignored_names.txt").read_text(encoding="utf-8").splitlines()
            if line.strip() and not line.startswith("#")
        }
        extra = json.loads((data / "extra_skills.json").read_text(encoding="utf-8"))
        exact = {name.lower() for row in extra for name in row.get("exact", [])}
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
                self._exact.add(skill_id, [self._nlp.make_doc(name)])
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
                self._exact.add(skill_id, [self._nlp.make_doc(spelling)])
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
        words, phrases = {}, {}
        for name, skill_id in filter(None, claimed.values()):
            doc = self._nlp.make_doc(_flatten(name))
            group, change = (words, _singular) if len(doc) == 1 else (phrases, _stem)
            group.setdefault(skill_id, []).append(self._normalised(doc, change))
            if skill_id in actions and 2 <= len(doc) <= 4 and not _SMALL_WORDS & {t.lower_ for t in doc}:
                # ESCO says "plan menus" where people write "menu planning"
                turned = Doc(self._nlp.vocab, words=[t.text for t in doc[1:]] + [doc[0].text])
                group[skill_id].append(self._normalised(turned, change))
        for skill_id, docs in words.items():
            self._words.add(skill_id, docs)
        for skill_id, docs in phrases.items():
            self._phrases.add(skill_id, docs)

    def _normalised(self, doc, change):
        """A copy of the doc whose tokens compare by their changed form."""
        copy = Doc(self._nlp.vocab, words=[t.text for t in doc], spaces=[bool(t.whitespace_) for t in doc])
        for token in copy:
            token.norm_ = change(token.lower_)
        return copy

    def find(self, text):
        flat = _flatten(text)
        doc = self._nlp.make_doc(flat)
        spans = []
        for matcher, view in (
            (self._exact, doc),
            (self._words, self._normalised(doc, _singular)),
            (self._phrases, self._normalised(doc, _stem)),
        ):
            for match, start, end in matcher(view):
                span = doc[start:end]
                if matcher is self._exact and self._is_plain_word(doc, start, end):
                    continue
                spans.append((span, self._nlp.vocab.strings[match]))

        skill_ids = {}
        for span, skill_id in spans:
            skill_ids.setdefault((span.start, span.end), skill_id)
        found = {}
        # Of overlapping names the longest wins: "React Native" is not also "React"
        for span in filter_spans([span for span, _ in spans]):
            if self._is_denied(flat, span.start_char, span.end_char):
                continue
            skill = self._skills[skill_ids[(span.start, span.end)]]
            entry = found.setdefault(skill.id, Found(skill))
            entry.mentions.append((span.start_char, span.end_char, _line(text, span.start_char)))
        return list(found.values())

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


def _line(text, position):
    start = text.rfind("\n", 0, position) + 1
    end = text.find("\n", position)
    return text[start : end if end >= 0 else len(text)].strip(" \t\r-•*")

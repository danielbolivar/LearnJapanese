"""Dictionary entries for the bundle, built from JMdict (jmdict-simplified JSON).

Files come from https://github.com/scriptin/jmdict-simplified/releases: one English file
(jmdict-eng-*.json) and, optionally, one Spanish file (jmdict-spa-*.json, only entries that have
Spanish glosses). Both share JMdict sequence numbers as ids.
"""

from __future__ import annotations

import json
from collections.abc import Callable
from dataclasses import dataclass, replace
from pathlib import Path
from typing import Any

from .bundle import BundleEntry, BundleSentence, BundleWord, Credit
from .verifier import is_punctuation

JMDICT_CREDIT = Credit(
    subject="Dictionary: JMdict (EDRDG) via jmdict-simplified",
    credit="Electronic Dictionary Research and Development Group, "
           "https://www.edrdg.org/wiki/index.php/JMdict-EDICT_Dictionary_Project",
    license="CC BY-SA 4.0",
)

MAX_SENSES = 3

AiSpanish = Callable[[str, str, str], str]
"""Translates (headword, reading, gloss_en) into a Spanish gloss at build time."""


def to_hiragana(text: str) -> str:
    """Katakana to hiragana; everything else (including ー) is kept."""
    return "".join(chr(ord(c) - 0x60) if "ァ" <= c <= "ヶ" else c for c in text)


@dataclass(frozen=True)
class Candidate:
    """A JMdict word that may be the one meant by a token, best first in `Jmdict.lookup`."""

    id: str
    kanji: str | None  # the kanji form that matched, None when matched by kana
    kana: str          # the kana form that matched, in hiragana
    common: bool
    exact: bool        # kanji and reading both matched


def _glosses(word: dict[str, Any], lang: str) -> str:
    senses = []
    for sense in word["sense"]:
        texts = [g["text"] for g in sense["gloss"] if g.get("lang", lang) == lang]
        if texts:
            senses.append(", ".join(texts))
        if len(senses) == MAX_SENSES:
            break
    return "; ".join(senses)


class Jmdict:
    """JMdict words indexed by kanji form and by kana form (in hiragana)."""

    def __init__(self, english: Path, spanish: Path | None = None) -> None:
        self._words: dict[str, dict[str, Any]] = {}
        self._by_kanji: dict[str, list[str]] = {}
        self._by_kana: dict[str, list[str]] = {}
        for word in _load(english):
            self._words[word["id"]] = word
            for k in word["kanji"]:
                self._by_kanji.setdefault(k["text"], []).append(word["id"])
            for k in word["kana"]:
                self._by_kana.setdefault(to_hiragana(k["text"]), []).append(word["id"])
        self._spanish: dict[str, str] = {}
        if spanish is not None:
            for word in _load(spanish):
                if gloss := _glosses(word, "spa"):
                    self._spanish[word["id"]] = gloss

    def lookup(self, lemma: str, reading: str) -> list[Candidate]:
        """Candidates for a token's lemma and reading, best first.

        Order: kanji form and reading both match; then words whose kana form is the lemma (kana-only
        words like これ, and particles like は whose tokenizer reading is わ); then words whose
        kanji form matches with another reading. Within each group, common forms come first;
        among kana matches, words usually written in kana come before kanji words that share the kana.
        """
        reading = to_hiragana(reading)
        exact: list[Candidate] = []
        loose: list[Candidate] = []
        for wid in self._by_kanji.get(lemma, []):
            word = self._words[wid]
            kanji = next(k for k in word["kanji"] if k["text"] == lemma)
            kanas = [k for k in word["kana"] if _applies(k, lemma)]
            match = next((k for k in kanas if to_hiragana(k["text"]) == reading), None)
            if match is not None:
                exact.append(Candidate(wid, lemma, reading, kanji["common"] and match["common"], True))
            elif kanas:
                loose.append(Candidate(wid, lemma, to_hiragana(kanas[0]["text"]), kanji["common"], False))
        by_kana = []
        for wid in self._by_kana.get(to_hiragana(lemma), []):
            kana = next(k for k in self._words[wid]["kana"] if to_hiragana(k["text"]) == to_hiragana(lemma))
            by_kana.append(Candidate(wid, None, kana["text"], kana["common"], False))
        # A lemma written in kana most likely means a word written the same way: the particle は, not 歯,
        # and the ending たい, not the loanword タイ (tie).
        by_kana.sort(key=lambda c: (c.kana != lemma, not self._written_in_kana(c.id), not c.common))
        by_kana = [replace(c, kana=to_hiragana(c.kana)) for c in by_kana]
        return _common_first(exact) + by_kana + _common_first(loose)

    def _written_in_kana(self, wid: str) -> bool:
        word = self._words[wid]
        return not word["kanji"] or any("uk" in sense.get("misc", []) for sense in word["sense"])

    def entry_for(self, lemma: str, reading: str, ai_spanish: AiSpanish | None = None) -> BundleEntry | None:
        """The bundle entry for the best candidate, or None when JMdict has no such word.

        Spanish comes from JMdict when it has it, else from `ai_spanish`; raises ValueError when neither.
        """
        candidates = self.lookup(lemma, reading)
        if not candidates:
            return None
        return self.entry_by_id(candidates[0].id, lemma, reading, ai_spanish)

    def entry_by_id(self, wid: str, headword: str, reading: str, ai_spanish: AiSpanish | None = None) -> BundleEntry:
        """The bundle entry for JMdict word `wid`, shown as `headword` and read as `reading`."""
        if wid not in self._words:
            raise ValueError(f"JMdict has no word {wid} ({headword})")
        kana = to_hiragana(reading)
        gloss_en = _glosses(self._words[wid], "eng")
        if wid in self._spanish:
            gloss_es, source = self._spanish[wid], "jmdict"
        elif ai_spanish is not None:
            gloss_es, source = ai_spanish(headword, kana, gloss_en), "ai"
        else:
            raise ValueError(f"JMdict {wid} ({headword}, {kana}) has no Spanish gloss and no ai_spanish was given")
        return BundleEntry(id=wid, headword=headword, reading=kana, gloss_en=gloss_en,
                           gloss_es=gloss_es, gloss_es_source=source)


def _common_first(candidates: list[Candidate]) -> list[Candidate]:
    return sorted(candidates, key=lambda c: not c.common)  # stable: otherwise keeps JMdict order


def _applies(kana: dict[str, Any], kanji: str) -> bool:
    applies = kana.get("appliesToKanji", ["*"])
    return "*" in applies or kanji in applies


def _load(path: Path) -> list[dict[str, Any]]:
    with open(path, encoding="utf-8") as f:
        return json.load(f)["words"]


def course_entries(
    jmdict: Jmdict, words: list[BundleWord], sentences: list[BundleSentence], pins: dict[str, str] | None = None,
) -> tuple[list[BundleEntry], list[BundleSentence]]:
    """Dictionary entries for a course, and its sentences with every token linked to one.

    Course words look up JMdict by their UniDic lemma (居る) and then by how they are shown (いる);
    Spanish comes from JMdict, else from the course's own reviewed meaning. A word JMdict lacks gets
    an entry made from the course meanings. Tokens outside the course (people's names) get a name entry.
    Entries have no audio yet: the caller voices them.

    `pins` maps a word id to the JMdict id it means, for words the lookup gets wrong (the ending ます is
    not "mass"), or to "none" when no JMdict sense fits and the course meanings are better.
    """
    pins = pins or {}
    entries: dict[str, BundleEntry] = {}
    by_word: dict[str, str] = {}
    for w in words:
        spanish = lambda _h, _r, _en, w=w: w.meaning_es  # noqa: E731
        pin = pins.get(w.id)
        if pin == "none":
            entry = None
        elif pin:
            entry = jmdict.entry_by_id(pin, w.display, w.reading, spanish)
        else:
            entry = jmdict.entry_for(w.id, w.reading, spanish) or jmdict.entry_for(w.display, w.reading, spanish)
        if entry is None:
            entry = BundleEntry(id=f"course:{w.id}", headword=w.display, reading=to_hiragana(w.reading),
                                gloss_en=w.meaning_en, gloss_es=w.meaning_es, gloss_es_source="ai")
        else:
            entry = replace(entry, headword=w.display, reading=to_hiragana(w.reading))
        entries.setdefault(entry.id, entry)
        by_word[w.id] = entry.id

    linked = []
    for s in sentences:
        tokens = []
        for t in s.tokens:
            if t.word_id is not None:
                entry_id = by_word[t.word_id]
            elif is_punctuation(t.surface):
                entry_id = None
            else:
                entry_id = f"name:{t.surface}"
                entries.setdefault(entry_id, BundleEntry(
                    id=entry_id, headword=t.surface, reading=to_hiragana(t.reading),
                    gloss_en="(a name)", gloss_es="(un nombre)", gloss_es_source="hand"))
            tokens.append(replace(t, entry_id=entry_id))
        linked.append(replace(s, tokens=tokens))
    return list(entries.values()), linked

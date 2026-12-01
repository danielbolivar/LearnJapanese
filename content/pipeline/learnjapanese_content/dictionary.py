"""Dictionary entries for the bundle, built from JMdict (jmdict-simplified JSON).

Files come from https://github.com/scriptin/jmdict-simplified/releases: one English file
(jmdict-eng-*.json) and, optionally, one Spanish file (jmdict-spa-*.json, only entries that have
Spanish glosses). Both share JMdict sequence numbers as ids.
"""

from __future__ import annotations

import json
from collections.abc import Callable
from dataclasses import dataclass
from pathlib import Path
from typing import Any

from .bundle import BundleEntry, Credit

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
        kanji form matches with another reading. Within each group, common forms come first.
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
            by_kana.append(Candidate(wid, None, to_hiragana(kana["text"]), kana["common"], False))
        return _common_first(exact) + _common_first(by_kana) + _common_first(loose)

    def entry_for(self, lemma: str, reading: str, ai_spanish: AiSpanish | None = None) -> BundleEntry | None:
        """The bundle entry for the best candidate, or None when JMdict has no such word.

        Spanish comes from JMdict when it has it, else from `ai_spanish`; raises ValueError when neither.
        """
        candidates = self.lookup(lemma, reading)
        if not candidates:
            return None
        wid = candidates[0].id
        headword, kana = lemma, to_hiragana(reading)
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

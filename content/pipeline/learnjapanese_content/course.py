"""Turns the hand-written course source (content/course/*.yaml) into bundle words and sentences.

The source lists course words in path order, each with the sentences that teach it. Sentences are
written as plain Japanese; fugashi + unidic-lite splits them into tokens and gives each token its
UniDic lemma, which is the word id (the same lemma form the TUBELEX-JA frequency list uses).
"""

from __future__ import annotations

import unicodedata
from dataclasses import dataclass, field
from pathlib import Path

import fugashi
import yaml

from .bundle import BundleSentence, BundleToken, BundleWord
from .frequency import Entry
from .readings import voice_readings


@dataclass(frozen=True)
class Morpheme:
    surface: str
    reading: str   # hiragana
    lemma: str
    pos: str       # e.g. 名詞-固有名詞-人名-姓


def to_hiragana(text: str) -> str:
    return "".join(chr(ord(c) - 0x60) if "ァ" <= c <= "ヶ" else c for c in text)


_tagger: fugashi.Tagger | None = None
_canonical: dict[str, str] | None = None


def _key(lemma: str) -> str:
    return unicodedata.normalize("NFKC", lemma).lower()


def canonical_lemma(lemma: str) -> str:
    """The frequency list's spelling of a lemma. unidic-lite and TUBELEX-JA sometimes differ in case or
    in full-width brackets (ラーメン-Rahmen / ラーメン-rahmen, ロック-rock（音楽） / ロック-rock(音楽))."""
    global _canonical
    if _canonical is None:
        source = Path(__file__).resolve().parents[2] / "course" / "tubelex-ja-top5000.tsv"
        _canonical = {}
        if source.is_file():
            for line in source.read_text(encoding="utf-8").splitlines():
                parts = line.split("\t")
                if len(parts) == 4 and parts[0].isdigit():
                    _canonical.setdefault(_key(parts[1]), parts[1])
    return _canonical.get(_key(lemma), lemma)


def tokenize(japanese: str) -> list[Morpheme]:
    global _tagger
    if _tagger is None:
        _tagger = fugashi.Tagger()
    out = []
    for m in _tagger(japanese):
        f = m.feature
        pos = "-".join(p for p in (f.pos1, f.pos2, f.pos3, f.pos4) if p and p != "*")
        kana = f.kana if f.kana and f.kana != "*" else m.surface
        out.append(Morpheme(m.surface, to_hiragana(kana), canonical_lemma(f.lemma or m.surface), pos))
    return out


def is_unteachable(m: Morpheme) -> bool:
    """Tokens that never carry a word: punctuation, and people's names (they need no teaching)."""
    return m.pos.startswith(("補助記号", "空白", "名詞-固有名詞-人名"))


@dataclass
class Course:
    words: list[BundleWord]
    sentences: list[BundleSentence]
    problems: list[str]
    speech: dict[str, str] = field(default_factory=dict)  # sentence id -> text given to the TTS


def course_files(course_dir: Path) -> list[Path]:
    """The course source files in path order: the first 100 words, then each batch of later words."""
    return [course_dir / "first-100.yaml", *sorted(course_dir.glob("batch-*.yaml"))]


def path_order(words: list[dict], problems: list[str]) -> list[dict]:
    """The words in path order: file order, except that a word with `after: X` comes right after X (and
    after any word placed after X before it)."""
    ordered = [w for w in words if "after" not in w]
    for w in words:
        if "after" not in w:
            continue
        anchor = next((i for i, o in enumerate(ordered) if o["id"] == w["after"]), None)
        if anchor is None:
            problems.append(f"word {w['id']}: after {w['after']}, which is not a course word placed before it")
            ordered.append(w)
            continue
        end = anchor + 1
        while end < len(ordered) and ordered[end].get("after") == w["after"]:
            end += 1
        ordered.insert(end, w)
    return ordered


def load_course(source: Path | list[Path], frequency: list[Entry]) -> Course:
    """Reads the course source: one file, or several whose words follow each other on the path.
    Problems found while reading (a token that is no course word, a word missing from the frequency
    list) are returned with the course instead of raising."""
    sources = source if isinstance(source, list) else [source]
    data: dict = {"words": [], "readings": {}}
    for path in sources:
        part = yaml.safe_load(path.read_text(encoding="utf-8")) or {}
        data["words"] += part.get("words") or []
        for surface, reading in (part.get("readings") or {}).items():
            data["readings"].setdefault(surface, reading)
    by_lemma = {e.lemma: e for e in frequency}
    readings: dict[str, str] = data["readings"]
    problems: list[str] = []

    # A sentence's id comes from its word's place in the files (`serial`), which never changes once
    # published, since learners' answers point to it. A word added later can still take its place early on
    # the path with `after: <word id>`, so the path order (`path_index`) may differ from the file order.
    serial = {w["id"]: i for i, w in enumerate(data["words"], start=1)}
    data["words"] = path_order(data["words"], problems)

    words: list[BundleWord] = []
    for i, w in enumerate(data["words"], start=1):
        entry = by_lemma.get(w["id"])
        if entry is None:
            problems.append(f"word {w['id']}: not in the frequency list")
        words.append(BundleWord(
            id=w["id"], path_index=i, display=w["display"], reading=w["reading"],
            meaning_en=w["en"], meaning_es=w["es"],
            freq_rank=entry.rank if entry else 0, freq_share=entry.share if entry else 0.0,
            pos=entry.pos if entry else "",
        ))
    ids = {w.id for w in words}

    sentences: list[BundleSentence] = []
    speech: dict[str, str] = {}
    for word, w in zip(words, data["words"]):
        for n, s in enumerate(w.get("sentences", []), start=1):
            sid = f"w{serial[word.id]:03d}-{n}"
            morphemes = tokenize(s["ja"])
            fallback = [readings.get(m.surface, m.reading) for m in morphemes]
            if "tts" in s:
                # `tts` spells a sentence for the voice by hand; the furigana then come from UniDic.
                speech[sid], said = s["tts"], fallback
            else:
                speech[sid], said, _ = voice_readings(morphemes, fallback)
            tokens = []
            for m, reading in zip(morphemes, said):
                if is_unteachable(m):
                    word_id = None
                elif m.lemma in ids:
                    word_id = m.lemma
                else:
                    word_id = None
                    problems.append(f"{sid}: {m.surface} ({m.lemma}, {m.pos}) is not a course word")
                tokens.append(BundleToken(m.surface, reading, word_id))
            sentences.append(BundleSentence(
                id=sid, slot=word.path_index, japanese=s["ja"],
                translation_en=s.get("en", ""), translation_es=s.get("es", ""), tokens=tokens,
                audio=f"{sid}.opus", audio_slow=f"{sid}.slow.opus",
            ))
    return Course(words, sentences, problems, speech)

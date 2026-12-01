"""The content verifier: the last step of the pipeline. A bundle ships only if this finds no problems."""

from __future__ import annotations

import unicodedata
from collections import Counter
from pathlib import Path

from .bundle import Bundle, BundleSentence, BundleWord, read_bundle

GLOSS_ES_SOURCES = {"jmdict", "ai", "hand"}


def is_punctuation(surface: str) -> bool:
    """True when `surface` is only punctuation, symbols or whitespace (。、？！「」…), so it needs no entry."""
    return all(unicodedata.category(c)[0] in "PSZ" for c in surface)


def verify(bundle_dir: Path, min_sentences_per_word: int = 3, require_entries: bool = True) -> list[str]:
    """Returns every problem found in the bundle at `bundle_dir`; an empty list means it can ship.

    Checks everything `check_sentences` checks, plus that both audio files of every sentence exist.
    Episodes: every line has translations and its audio, and every word token is a course word.

    Dictionary checks: every token that is not punctuation points to an existing entry; every
    entry has English and Spanish glosses and a known Spanish source ('jmdict', 'ai', or 'hand' for the course's reviewed meanings and names); every
    entry used by a token has its audio file; and JMdict entries (numeric ids) require the
    JMdict credit under CC BY-SA 4.0. `require_entries=False` skips the first rule, for bundles
    built before the pipeline makes dictionary entries.
    """
    bundle = read_bundle(bundle_dir)
    problems = check_sentences(bundle.words, bundle.sentences, min_sentences_per_word)
    entries = {e.id: e for e in bundle.entries}
    used_entries: set[str] = set()

    for s in bundle.sentences:
        for name in (s.audio, s.audio_slow):
            if not (bundle_dir / "audio" / name).is_file():
                problems.append(f"{s.id}: missing audio {name}")
        for t in s.tokens:
            if is_punctuation(t.surface):
                continue
            if t.entry_id is None:
                if require_entries:
                    problems.append(f"{s.id}: token {t.surface} has no dictionary entry")
            elif t.entry_id not in entries:
                problems.append(f"{s.id}: token {t.surface} points to missing entry {t.entry_id}")
            else:
                used_entries.add(t.entry_id)

    words = {w.id for w in bundle.words}
    for ep in bundle.episodes:
        if not ep.title_en.strip() or not ep.title_es.strip():
            problems.append(f"episode {ep.id}: missing title")
        if not ep.lines:
            problems.append(f"episode {ep.id}: no lines")
        for line in ep.lines:
            if not line.translation_en.strip() or not line.translation_es.strip():
                problems.append(f"{line.id}: missing translation")
            if not (bundle_dir / "audio" / line.audio).is_file():
                problems.append(f"{line.id}: missing audio {line.audio}")
            for t in line.tokens:
                if t.word_id is not None and t.word_id not in words:
                    problems.append(f"{line.id}: token {t.word_id} is not a course word")
                if is_punctuation(t.surface):
                    continue
                if t.entry_id is None:
                    if require_entries:
                        problems.append(f"{line.id}: token {t.surface} has no dictionary entry")
                elif t.entry_id not in entries:
                    problems.append(f"{line.id}: token {t.surface} points to missing entry {t.entry_id}")
                else:
                    used_entries.add(t.entry_id)

    for e in bundle.entries:
        if not e.gloss_en.strip():
            problems.append(f"entry {e.id}: missing English gloss")
        if not e.gloss_es.strip():
            problems.append(f"entry {e.id}: missing Spanish gloss")
        if e.gloss_es_source not in GLOSS_ES_SOURCES:
            problems.append(f"entry {e.id}: unknown Spanish gloss source {e.gloss_es_source!r}")
        if e.id in used_entries:
            if not e.audio:
                problems.append(f"entry {e.id}: missing audio")
            elif not (bundle_dir / "audio" / e.audio).is_file():
                problems.append(f"entry {e.id}: missing audio {e.audio}")

    if any(e.id.isdigit() for e in bundle.entries) and not _has_jmdict_credit(bundle):
        problems.append("credits: JMdict entries need a JMdict credit under CC BY-SA 4.0")
    return problems


def check_sentences(words: list[BundleWord], sentences: list[BundleSentence], min_sentences_per_word: int = 3) -> list[str]:
    """Checks the text of a course: each sentence teaches exactly one word new at its slot (i+1),
    every token's word is a course word, Spanish and English translations exist, and every word is
    heard in at least `min_sentences_per_word` sentences.
    """
    path_index = {w.id: w.path_index for w in words}
    problems: list[str] = []
    heard_in: Counter[str] = Counter()

    for s in sentences:
        stray = [t.word_id for t in s.tokens if t.word_id is not None and t.word_id not in path_index]
        problems += [f"{s.id}: token {w} is not a course word" for w in stray]

        word_ids = list(dict.fromkeys(t.word_id for t in s.tokens if t.word_id in path_index))
        heard_in.update(word_ids)
        future = [w for w in word_ids if path_index[w] > s.slot]
        new = [w for w in word_ids if path_index[w] == s.slot]
        unknown = future + new
        if len(unknown) != 1 or not new:
            listed = f" ({', '.join(sorted(unknown, key=path_index.get))})" if unknown else ""
            problems.append(f"{s.id}: {len(unknown)} unknown words at slot {s.slot}{listed}, expected exactly 1")

        if not s.translation_es.strip():
            problems.append(f"{s.id}: missing Spanish translation")
        if not s.translation_en.strip():
            problems.append(f"{s.id}: missing English translation")

    for w in words:
        if heard_in[w.id] < min_sentences_per_word:
            problems.append(f"word {w.id}: in {heard_in[w.id]} sentences, needs at least {min_sentences_per_word}")
    return problems


def _has_jmdict_credit(bundle: Bundle) -> bool:
    return any("JMdict" in c.subject and c.license == "CC BY-SA 4.0" for c in bundle.credits)

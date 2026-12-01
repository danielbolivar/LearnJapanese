"""The content verifier: the last step of the pipeline. A bundle ships only if this finds no problems."""

from __future__ import annotations

from collections import Counter
from pathlib import Path

from .bundle import BundleSentence, BundleWord, read_bundle


def verify(bundle_dir: Path, min_sentences_per_word: int = 3) -> list[str]:
    """Returns every problem found in the bundle at `bundle_dir`; an empty list means it can ship.

    Checks everything `check_sentences` checks, plus that both audio files of every sentence exist.
    """
    bundle = read_bundle(bundle_dir)
    problems = check_sentences(bundle.words, bundle.sentences, min_sentences_per_word)
    for s in bundle.sentences:
        for name in (s.audio, s.audio_slow):
            if not (bundle_dir / "audio" / name).is_file():
                problems.append(f"{s.id}: missing audio {name}")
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

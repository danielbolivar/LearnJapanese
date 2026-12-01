"""The content verifier, tested on tiny hand-made bundles (seam 2 in the v1 spec)."""

from pathlib import Path

import pytest

from learnjapanese_content.bundle import (Bundle, BundleEntry, BundleSentence, BundleToken, BundleWord, Credit,
                                         write_bundle)
from learnjapanese_content.verifier import is_punctuation, verify


def word(path_index: int, word_id: str) -> BundleWord:
    return BundleWord(id=word_id, path_index=path_index, display=word_id, reading=word_id,
                      meaning_en=word_id, meaning_es=word_id, freq_rank=path_index, freq_share=0.01)


def sentence(sentence_id: str, slot: int, *word_ids: str | None, en="x", es="x") -> BundleSentence:
    tokens = [BundleToken(surface=w or "。", reading=w or "", word_id=w, entry_id=w) for w in word_ids]
    return BundleSentence(id=sentence_id, slot=slot, japanese="".join(t.surface for t in tokens),
                          translation_en=en, translation_es=es, tokens=tokens,
                          audio=f"{sentence_id}.opus", audio_slow=f"{sentence_id}.slow.opus")


WORDS = [word(1, "はい"), word(2, "これ"), word(3, "は")]
GOOD = [
    sentence("hai", 1, "はい", None),
    sentence("hai-2", 1, "はい", "はい", None),
    sentence("kore", 2, "これ", None),
    sentence("kore-hai", 2, "はい", "これ", None),
    sentence("kore-wa", 3, "これ", "は", None),
    sentence("kore-wa-2", 3, "これ", "は", "はい", None),
]


def entry(entry_id: str, **changes) -> BundleEntry:
    fields = dict(id=entry_id, headword=entry_id, reading=entry_id, gloss_en=entry_id, gloss_es=entry_id,
                  gloss_es_source="jmdict", audio=f"entry-{entry_id}.opus")
    return BundleEntry(**(fields | changes))


def entries_for(sentences) -> list[BundleEntry]:
    ids = dict.fromkeys(t.entry_id for s in sentences for t in s.tokens if t.entry_id is not None)
    return [entry(i) for i in ids]


def build(tmp_path: Path, words=WORDS, sentences=GOOD, missing_audio=(), entries=None, credits=()) -> Path:
    out = tmp_path / "bundle"
    entries = entries_for(sentences) if entries is None else entries
    write_bundle(Bundle(words=words, sentences=sentences, credits=list(credits), entries=entries), out)
    for s in sentences:
        for name in (s.audio, s.audio_slow):
            if s.id not in missing_audio:
                (out / "audio" / name).write_bytes(b"opus")
    for e in entries:
        if e.audio and e.id not in missing_audio:
            (out / "audio" / e.audio).write_bytes(b"opus")
    return out


def test_a_valid_bundle_passes(tmp_path):
    assert verify(build(tmp_path), min_sentences_per_word=2) == []


def test_a_sentence_with_two_unknown_words_for_its_slot_is_rejected(tmp_path):
    bad = GOOD + [sentence("too-hard", 2, "これ", "は", None)]

    problems = verify(build(tmp_path, sentences=bad), min_sentences_per_word=2)

    assert problems == ["too-hard: 2 unknown words at slot 2 (これ, は), expected exactly 1"]


def test_a_sentence_with_no_unknown_word_for_its_slot_is_rejected(tmp_path):
    bad = GOOD + [sentence("nothing-new", 3, "はい", None)]

    problems = verify(build(tmp_path, sentences=bad), min_sentences_per_word=2)

    assert problems == ["nothing-new: 0 unknown words at slot 3, expected exactly 1"]


def test_missing_translations_are_rejected(tmp_path):
    bad = GOOD + [sentence("no-es", 1, "はい", None, es=""), sentence("no-en", 1, "はい", None, en=" ")]

    problems = verify(build(tmp_path, sentences=bad), min_sentences_per_word=2)

    assert problems == ["no-es: missing Spanish translation", "no-en: missing English translation"]


def test_missing_audio_is_rejected(tmp_path):
    problems = verify(build(tmp_path, missing_audio={"kore"}), min_sentences_per_word=2)

    assert problems == ["kore: missing audio kore.opus", "kore: missing audio kore.slow.opus"]


def test_words_without_enough_sentences_are_rejected(tmp_path):
    problems = verify(build(tmp_path), min_sentences_per_word=3)

    assert problems == ["word は: in 2 sentences, needs at least 3"]


def test_a_token_pointing_to_an_unknown_word_is_rejected(tmp_path):
    bad = GOOD + [sentence("stray", 3, "これ", "は", "猫", None)]

    problems = verify(build(tmp_path, sentences=bad), min_sentences_per_word=2)

    assert problems == ["stray: token 猫 is not a course word"]


def test_a_token_without_an_entry_is_rejected(tmp_path):
    bad = GOOD + [BundleSentence(id="no-entry", slot=1, japanese="はい。", translation_en="x", translation_es="x",
                                 tokens=[BundleToken("はい", "はい", "はい"), BundleToken("。", "", None)],
                                 audio="no-entry.opus", audio_slow="no-entry.slow.opus")]

    problems = verify(build(tmp_path, sentences=bad), min_sentences_per_word=2)

    assert problems == ["no-entry: token はい has no dictionary entry"]


def test_a_token_pointing_to_a_missing_entry_is_rejected(tmp_path):
    entries = [e for e in entries_for(GOOD) if e.id != "これ"]

    problems = verify(build(tmp_path, entries=entries), min_sentences_per_word=2)

    assert problems == [f"{s}: token これ points to missing entry これ" for s in ("kore", "kore-hai", "kore-wa", "kore-wa-2")]


@pytest.mark.parametrize("surface", ["。", "、", "？", "！", "「」", "…", " "])
def test_punctuation_needs_no_entry(surface):
    assert is_punctuation(surface)
    assert not is_punctuation("は")


def test_entries_need_both_glosses_and_a_known_spanish_source(tmp_path):
    entries = [entry("はい", gloss_en=" "), entry("これ", gloss_es=""), entry("は", gloss_es_source="guess")]

    problems = verify(build(tmp_path, entries=entries), min_sentences_per_word=2)

    assert problems == ["entry はい: missing English gloss", "entry これ: missing Spanish gloss",
                        "entry は: unknown Spanish gloss source 'guess'"]


def test_an_entry_used_by_a_token_needs_audio(tmp_path):
    entries = [entry("はい", audio=None), entry("これ"), entry("は"), entry("unused", audio=None)]

    problems = verify(build(tmp_path, entries=entries, missing_audio={"これ"}), min_sentences_per_word=2)

    assert problems == ["entry はい: missing audio", "entry これ: missing audio entry-これ.opus"]


def test_jmdict_entries_need_the_jmdict_credit(tmp_path):
    entries = entries_for(GOOD) + [entry("1358280")]

    assert verify(build(tmp_path, entries=entries), min_sentences_per_word=2) == [
        "credits: JMdict entries need a JMdict credit under CC BY-SA 4.0"]

    credit = Credit("Dictionary: JMdict (EDRDG) via jmdict-simplified", "EDRDG", "CC BY-SA 4.0")
    assert verify(build(tmp_path, entries=entries, credits=[credit]), min_sentences_per_word=2) == []

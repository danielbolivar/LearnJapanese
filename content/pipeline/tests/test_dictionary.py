"""Dictionary entries from tiny inline jmdict-simplified files (no network)."""

import json
from pathlib import Path

import pytest

from learnjapanese_content.bundle import BundleEntry
from learnjapanese_content.dictionary import Jmdict, to_hiragana


def kanji(text: str, common: bool = True) -> dict:
    return {"text": text, "common": common, "tags": []}


def kana(text: str, common: bool = True, applies=("*",)) -> dict:
    return {"text": text, "common": common, "tags": [], "appliesToKanji": list(applies)}


def sense(*glosses: str, lang: str = "eng") -> dict:
    return {"partOfSpeech": [], "gloss": [{"lang": lang, "text": g} for g in glosses]}


ENGLISH = [
    {"id": "1358280", "kanji": [kanji("食べる")], "kana": [kana("たべる")],
     "sense": [sense("to eat"), sense("to live on (e.g. a salary)", "to subsist on")]},
    {"id": "1628500", "kanji": [kanji("此れ", common=False)], "kana": [kana("これ")],
     "sense": [sense("this", "this one"), sense("this person"), sense("now"), sense("here")]},
    {"id": "2028920", "kanji": [], "kana": [kana("は")], "sense": [sense("indicates sentence topic")]},
    {"id": "9000001", "kanji": [], "kana": [kana("は", common=False)], "sense": [sense("a rare は")]},
    {"id": "1080510", "kanji": [], "kana": [kana("テレビ")], "sense": [sense("television", "TV")]},
    {"id": "1207590", "kanji": [kanji("家")], "kana": [kana("いえ"), kana("うち")],
     "sense": [sense("house")]},
    {"id": "9000002", "kanji": [kanji("家", common=False)], "kana": [kana("け", common=False)],
     "sense": [sense("family name suffix")]},
]
SPANISH = [
    {"id": "1358280", "kanji": [kanji("食べる")], "kana": [kana("たべる")],
     "sense": [sense("comer", lang="spa")]},
]


@pytest.fixture
def jmdict(tmp_path: Path) -> Jmdict:
    return Jmdict(write(tmp_path / "eng.json", ENGLISH), write(tmp_path / "spa.json", SPANISH))


def write(path: Path, words: list[dict]) -> Path:
    path.write_text(json.dumps({"version": "test", "words": words}, ensure_ascii=False), encoding="utf-8")
    return path


def no_ai(*_: str) -> str:
    raise AssertionError("AI should not be asked")


def test_kanji_and_reading_match_takes_spanish_from_jmdict(jmdict):
    assert jmdict.entry_for("食べる", "タベル", no_ai) == BundleEntry(
        id="1358280", headword="食べる", reading="たべる",
        gloss_en="to eat; to live on (e.g. a salary), to subsist on", gloss_es="comer", gloss_es_source="jmdict")


def test_the_reading_picks_among_words_sharing_a_kanji(jmdict):
    assert [c.id for c in jmdict.lookup("家", "いえ")] == ["1207590", "9000002"]
    assert jmdict.lookup("家", "け")[0].id == "9000002"


def test_a_kana_only_word_keeps_at_most_three_senses(jmdict):
    entry = jmdict.entry_for("これ", "コレ", lambda h, r, en: f"es:{h}:{r}:{en}")

    assert entry is not None
    assert entry.id == "1628500"
    assert entry.gloss_en == "this, this one; this person; now"
    assert entry.gloss_es == "es:これ:これ:this, this one; this person; now"
    assert entry.gloss_es_source == "ai"


def test_a_particle_read_differently_falls_back_to_the_lemma_as_kana(jmdict):
    candidates = jmdict.lookup("は", "ワ")

    assert [c.id for c in candidates] == ["2028920", "9000001"]  # common first
    entry = jmdict.entry_for("は", "ワ", lambda *_: "marca el tema")
    assert entry is not None
    assert (entry.id, entry.headword, entry.reading) == ("2028920", "は", "わ")


def test_katakana_readings_are_normalized(jmdict):
    assert to_hiragana("テレビー") == "てれびー"
    assert jmdict.lookup("テレビ", "テレビ")[0].id == "1080510"


def test_an_unknown_word_has_no_entry(jmdict):
    assert jmdict.lookup("猫", "ねこ") == []
    assert jmdict.entry_for("猫", "ねこ") is None


def test_missing_spanish_without_ai_is_an_error(jmdict):
    with pytest.raises(ValueError, match="1628500.*no Spanish gloss"):
        jmdict.entry_for("これ", "これ")


def test_without_a_spanish_file_everything_goes_to_ai(tmp_path):
    jmdict = Jmdict(write(tmp_path / "eng.json", ENGLISH))

    entry = jmdict.entry_for("食べる", "たべる", lambda *_: "comer")

    assert entry is not None and entry.gloss_es_source == "ai"

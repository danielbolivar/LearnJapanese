"""Dictionary entries from tiny inline jmdict-simplified files (no network)."""

import json
from pathlib import Path

import pytest

from learnjapanese_content.bundle import BundleEntry, BundleSentence, BundleToken, BundleWord
from learnjapanese_content.dictionary import Jmdict, course_entries, to_hiragana


def kanji(text: str, common: bool = True) -> dict:
    return {"text": text, "common": common, "tags": []}


def kana(text: str, common: bool = True, applies=("*",)) -> dict:
    return {"text": text, "common": common, "tags": [], "appliesToKanji": list(applies)}


def sense(*glosses: str, lang: str = "eng") -> dict:
    return {"partOfSpeech": [], "gloss": [{"lang": lang, "text": g} for g in glosses]}


ENGLISH = [
    # Listed first on purpose: a common kanji word sharing the particle は's kana.
    {"id": "1501290", "kanji": [kanji("歯")], "kana": [kana("は")], "sense": [sense("tooth")]},
    {"id": "1358280", "kanji": [kanji("食べる")], "kana": [kana("たべる")],
     "sense": [sense("to eat"), sense("to live on (e.g. a salary)", "to subsist on")]},
    {"id": "1628500", "kanji": [kanji("此れ", common=False)], "kana": [kana("これ")],
     "sense": [sense("this", "this one"), sense("this person"), sense("now"), sense("here")]},
    {"id": "2028920", "kanji": [], "kana": [kana("は")], "sense": [sense("indicates sentence topic")]},
    {"id": "9000001", "kanji": [], "kana": [kana("は", common=False)], "sense": [sense("a rare は")]},
    {"id": "1080510", "kanji": [], "kana": [kana("テレビ")], "sense": [sense("television", "TV")]},
    {"id": "1075830", "kanji": [], "kana": [kana("タイ")], "sense": [sense("tie, necktie")]},
    {"id": "2017560", "kanji": [], "kana": [kana("たい", common=False)], "sense": [sense("want to ... do something")]},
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

    assert [c.id for c in candidates] == ["2028920", "9000001", "1501290"]  # written in kana, then common first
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


def course_word(path_index: int, wid: str, display: str, reading: str, en: str, es: str) -> BundleWord:
    return BundleWord(wid, path_index, display, reading, en, es, path_index, 0.01)


def test_a_course_links_every_token_to_an_entry(jmdict):
    words = [
        course_word(1, "此れ", "これ", "これ", "this", "esto"),
        course_word(2, "は", "は", "わ", "(marks the topic)", "(marca el tema)"),
        course_word(3, "食べる", "食べる", "たべる", "to eat", "comer"),
        course_word(4, "です", "です", "です", "is (polite)", "es (cortés)"),
    ]
    tokens = [BundleToken("田中", "たなか", None), BundleToken("は", "わ", "は"), BundleToken("此れ", "これ", "此れ"),
              BundleToken("です", "です", "です"), BundleToken("。", "", None)]
    sentence = BundleSentence("s1", 4, "田中はこれです。", "", "", tokens, "s1.opus", "s1.slow.opus")

    entries, [linked] = course_entries(jmdict, words, [sentence])
    by_id = {e.id: e for e in entries}

    assert [t.entry_id for t in linked.tokens] == ["name:田中", "2028920", "1628500", "course:です", None]
    # Shown the way the course shows the word, read the way it is said.
    assert (by_id["1628500"].headword, by_id["1628500"].gloss_es, by_id["1628500"].gloss_es_source) == ("これ", "esto", "ai")
    assert (by_id["2028920"].headword, by_id["2028920"].reading) == ("は", "わ")
    assert (by_id["1358280"].gloss_es, by_id["1358280"].gloss_es_source) == ("comer", "jmdict")
    assert by_id["course:です"].gloss_en == "is (polite)"
    assert by_id["name:田中"].gloss_es == "(un nombre)"


def test_a_hiragana_lemma_prefers_a_hiragana_word_over_a_katakana_loanword(jmdict):
    assert jmdict.lookup("たい", "たい")[0].id == "2017560"


def test_pins_override_the_lookup_or_fall_back_to_the_course(jmdict):
    words = [course_word(1, "此れ", "これ", "これ", "this", "esto"), course_word(2, "は", "は", "わ", "(topic)", "(tema)")]
    sentence = BundleSentence("s1", 2, "これは", "", "", [BundleToken("此れ", "これ", "此れ"), BundleToken("は", "わ", "は")],
                              "s1.opus", "s1.slow.opus")

    entries, [linked] = course_entries(jmdict, words, [sentence], pins={"此れ": "1080510", "は": "none"})

    assert [t.entry_id for t in linked.tokens] == ["1080510", "course:は"]
    assert entries[0].headword == "これ"

"""The course source: hand-written sentences turned into bundle words and tokens."""

from pathlib import Path

import yaml

from learnjapanese_content.course import load_course
from learnjapanese_content.frequency import Entry, load_frequency, next_words
from learnjapanese_content.verifier import check_sentences

COURSE = Path(__file__).resolve().parents[2] / "course"
FREQ = [Entry(1, "此れ", "代名詞", 0.02), Entry(2, "は", "助詞-係助詞", 0.03), Entry(3, "何", "代名詞", 0.01),
        Entry(4, "です", "助動詞", 0.02), Entry(5, "か", "助詞-副助詞", 0.01), Entry(6, "私-代名詞", "代名詞", 0.01)]


def write_course(tmp_path: Path, words: list[dict], readings: dict | None = None) -> Path:
    path = tmp_path / "course.yaml"
    path.write_text(yaml.safe_dump({"words": words, "readings": readings or {}}, allow_unicode=True), encoding="utf-8")
    return path


def word(word_id: str, *sentences: str) -> dict:
    return {"id": word_id, "display": word_id, "reading": word_id, "en": "x", "es": "x",
            "sentences": [{"ja": s, "en": "x", "es": "x"} for s in sentences]}


def test_tokens_point_to_course_words_by_unidic_lemma(tmp_path):
    course = load_course(write_course(tmp_path, [word("此れ", "これ？"), word("は", "これは？")]), FREQ)

    assert course.problems == []
    assert [(t.surface, t.word_id) for t in course.sentences[1].tokens] == [("これ", "此れ"), ("は", "は"), ("？", None)]
    assert [s.id for s in course.sentences] == ["w001-1", "w002-1"]
    assert course.sentences[1].slot == 2
    assert course.words[0].freq_rank == 1 and course.words[0].freq_share == 0.02


def test_names_need_no_teaching_but_other_words_do(tmp_path):
    course = load_course(write_course(tmp_path, [word("此れ", "田中さん？", "水？")]), FREQ)

    assert "w001-1: さん (さん, 接尾辞-名詞的-一般) is not a course word" in course.problems
    assert not any("田中" in p for p in course.problems)
    assert any(p.startswith("w001-2: 水") for p in course.problems)


def test_readings_can_be_corrected(tmp_path):
    course = load_course(write_course(tmp_path, [word("私-代名詞", "私？")], readings={"私": "わたし"}), FREQ)

    assert course.sentences[0].tokens[0].reading == "わたし"


def test_a_word_missing_from_the_frequency_list_is_a_problem(tmp_path):
    course = load_course(write_course(tmp_path, [word("水")]), FREQ)

    assert course.problems == ["word 水: not in the frequency list"]


def test_next_words_skips_taught_skipped_and_never_taught_words():
    entries = [Entry(1, "の", "助詞-格助詞", 0.1), Entry(2, "<num>", "NUM", 0.1), Entry(3, "あの", "感動詞-フィラー", 0.1),
               Entry(4, "れる", "助動詞", 0.1), Entry(5, "言う", "動詞-一般", 0.1), Entry(6, "居る", "動詞-非自立可能", 0.1)]

    assert [e.lemma for e in next_words(entries, taught={"の"}, skipped={"れる"}, count=1)] == ["言う"]


def test_the_first_100_words_are_the_most_frequent_ones_and_every_sentence_is_i_plus_1():
    source = COURSE / "first-100.yaml"
    frequency = load_frequency(COURSE / "tubelex-ja-top5000.tsv")
    course = load_course(source, frequency)
    skipped = set(yaml.safe_load(source.read_text(encoding="utf-8"))["skipped"])

    assert course.problems == []
    assert check_sentences(course.words, course.sentences) == []
    assert {w.id for w in course.words} == {e.lemma for e in next_words(frequency, set(), skipped, 100)}


def test_a_word_added_later_takes_its_place_on_the_path_but_keeps_its_sentence_ids():
    from learnjapanese_content.course import path_order

    words = [{"id": "a"}, {"id": "b"}, {"id": "c"}, {"id": "x", "after": "a"}, {"id": "y", "after": "a"}, {"id": "z", "after": "q"}]
    problems: list[str] = []

    ordered = [w["id"] for w in path_order(words, problems)]

    assert ordered == ["a", "x", "y", "b", "c", "z"]
    assert problems == ["word z: after q, which is not a course word placed before it"]

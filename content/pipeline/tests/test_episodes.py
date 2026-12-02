"""Podcast episodes: loading the sources, the bundle round trip and the verifier's episode checks."""

from pathlib import Path

from learnjapanese_content.bundle import BundleSentence, BundleToken, read_bundle, write_bundle
from learnjapanese_content.episodes import BundleEpisode, EpisodeQuestion, load_episodes
from learnjapanese_content.verifier import verify

from test_verifier import build, word


def test_episodes_load_easiest_first_and_report_strange_words(tmp_path):
    words = [word(1, "此れ"), word(2, "は"), word(3, "何"), word(4, "車")]
    hard = tmp_path / "hard.yaml"
    hard.write_text('id: hard\ntitle: {en: "Hard", es: "Difícil"}\nlines:\n'
                    '  - {speaker: A, ja: 車は何？, en: "A car?", es: "¿Un carro?"}\n', encoding="utf-8")
    easy = tmp_path / "easy.yaml"
    easy.write_text('id: easy\ntitle: {en: "Easy", es: "Fácil"}\nlines:\n'
                    '  - {speaker: N, ja: これは何？, en: "What is this?", es: "¿Qué es esto?"}\n'
                    '  - {speaker: X, ja: これは本。, en: "A book.", es: "Un libro."}\n', encoding="utf-8")

    episodes, problems, speech = load_episodes([hard, easy], words)

    assert [e.id for e in episodes] == ["easy", "hard"]
    assert episodes[0].lines[0].audio == "easy-01.opus"
    assert [t.word_id for t in episodes[0].lines[0].tokens] == ["此れ", "は", "何", None]
    assert speech["easy-01"] == "これは何？"
    assert any("easy-02: speaker" in p for p in problems)
    assert any("easy-02: 本" in p for p in problems)


def line(line_id: str, *word_ids: str | None) -> BundleSentence:
    tokens = [BundleToken(surface=w or "。", reading=w or "", word_id=w, entry_id=w) for w in word_ids]
    return BundleSentence(id=line_id, slot=0, japanese="".join(t.surface for t in tokens), translation_en="x",
                          translation_es="x", tokens=tokens, audio=f"{line_id}.opus", audio_slow="")


EPISODE = BundleEpisode("ep01", "Test", "Prueba", [line("ep01-01", "これ", "は", None), line("ep01-02", "はい", None)],
                        ["A", "B"])


def build_with_episode(tmp_path: Path, episode=EPISODE, missing=()) -> Path:
    out = build(tmp_path)
    bundle = read_bundle(out)
    bundle.episodes = [episode]
    write_bundle(bundle, out)
    for ln in episode.lines:
        if ln.id not in missing:
            (out / "audio" / ln.audio).write_bytes(b"opus")
    return out


def test_episodes_survive_the_bundle_round_trip(tmp_path):
    out = build_with_episode(tmp_path)

    episode = read_bundle(out).episodes[0]

    assert episode == EPISODE


def test_a_bundle_with_a_good_episode_passes(tmp_path):
    assert verify(build_with_episode(tmp_path), min_sentences_per_word=2) == []


def test_the_verifier_flags_missing_line_audio_and_strange_words(tmp_path):
    bad = BundleEpisode("ep01", "Test", "", [line("ep01-01", "これ", "猫")], ["A"])

    problems = verify(build_with_episode(tmp_path, bad, missing=("ep01-01",)), min_sentences_per_word=2)

    assert "episode ep01: missing title" in problems
    assert "ep01-01: missing audio ep01-01.opus" in problems
    assert "ep01-01: token 猫 is not a course word" in problems


def test_listening_questions_survive_the_bundle_round_trip(tmp_path):
    question = EpisodeQuestion("Who?", "¿Quién?", [("Yamada", "Yamada"), ("Tanaka", "Tanaka"), ("Sato", "Sato")])
    episode = BundleEpisode("ep01", "Test", "Prueba", EPISODE.lines, EPISODE.speakers, [question, question])
    out = build_with_episode(tmp_path, episode)

    assert read_bundle(out).episodes[0].questions == [question, question]


def test_a_mini_dialogue_survives_the_bundle_round_trip(tmp_path):
    dialogue = BundleEpisode("d01", "Hi", "Hola", [line("d01-01", "これ", None), line("d01-02", "はい", None)], ["A", "B"],
                             dialogue=True)
    out = build_with_episode(tmp_path, dialogue)

    assert read_bundle(out).episodes[0] == dialogue


def test_mini_dialogues_need_learner_lines_and_no_questions(tmp_path):
    words = [word(1, "此れ"), word(2, "は"), word(3, "何")]
    good = tmp_path / "good.yaml"
    good.write_text('id: good\ntitle: {en: "Good", es: "Bien"}\nlines:\n'
                    '  - {speaker: A, ja: これは何？, en: "What is this?", es: "¿Qué es esto?"}\n'
                    '  - {speaker: B, ja: これは何？, en: "What is this?", es: "¿Qué es esto?"}\n', encoding="utf-8")
    bad = tmp_path / "bad.yaml"
    bad.write_text('id: bad\ntitle: {en: "Bad", es: "Mal"}\nlines:\n'
                   '  - {speaker: N, ja: これは何？, en: "What is this?", es: "¿Qué es esto?"}\n', encoding="utf-8")

    dialogues, problems, _ = load_episodes([good, bad], words, dialogue=True)

    assert all(d.dialogue for d in dialogues)
    assert not any(p.startswith("good") for p in problems)
    assert any("bad-01: speaker" in p for p in problems)
    assert any("bad: a mini dialogue needs B lines" in p for p in problems)

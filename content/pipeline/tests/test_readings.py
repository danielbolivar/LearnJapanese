from learnjapanese_content.course import tokenize
from learnjapanese_content.readings import voice_readings


def readings(text: str) -> tuple[str, dict[str, str]]:
    morphemes = tokenize(text)
    speech, said, _ = voice_readings(morphemes)
    return speech, {m.surface: r for m, r in zip(morphemes, said)}


def test_furigana_follow_what_the_voice_says_in_context():
    assert readings("外国人向けの情報はある？")[1]["人"] == "じん"
    assert readings("何時にオープンしますか。")[1]["時"] == "じ"
    assert readings("見た時、分かりました。")[1]["時"] == "とき"


def test_words_the_voice_misreads_are_given_to_it_in_kana():
    speech, said = readings("この人、いい人ですね。")
    assert speech == "このひと、いいひとですね。"
    assert said["人"] == "ひと"
    speech, said = readings("彼は日本人です。")
    assert speech.startswith("彼はにほん")
    assert (said["日本"], said["人"]) == ("にほん", "じん")


def test_nani_is_nan_before_desu():
    assert readings("何ですか。") == ("なんですか。", {"何": "なん", "です": "です", "か": "か", "。": "。"})
    assert readings("何を見ますか。")[1]["何"] == "なに"

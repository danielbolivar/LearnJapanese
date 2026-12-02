"""Pitch lines: accent phrases and high/low morae as the voice says them."""

from learnjapanese_content.pitch import high, morae, pitch_marks


def node(string, pron, acc, mora_size, chain_flag, pos="名詞"):
    return {"string": string, "pron": pron, "acc": acc, "mora_size": mora_size, "chain_flag": chain_flag, "pos": pos}


def test_tokyo_pattern_from_the_nucleus():
    assert [high(i, 0) for i in range(1, 5)] == [False, True, True, True]    # heiban
    assert [high(i, 1) for i in range(1, 5)] == [True, False, False, False]  # atamadaka
    assert [high(i, 3) for i in range(1, 5)] == [False, True, True, False]   # nakadaka


def test_small_kana_join_the_mora_before():
    assert morae("きょーと") == ["きょ", "ー", "と"]


def test_words_chain_into_accent_phrases_and_punctuation_ends_one():
    nodes = [node("先生", "センセー", 3, 4, -1), node("です", "デス’", 1, 2, 1, "助動詞"), node("。", "、", 0, 0, 0, "記号"),
             node("はい", "ハイ", 1, 2, 0, "感動詞")]

    assert pitch_marks("先生です。はい", frontend=lambda _: nodes) == "せLんHせHーLでLすL はHいL"


def test_the_real_analyzer_gives_marks_for_every_mora():
    marks = pitch_marks("東京に行きます。")

    assert marks.replace("H", "").replace("L", "").replace(" ", "") == "とーきょーにいきます"

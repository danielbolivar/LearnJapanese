from learnjapanese_content.bundle import BundleFormMeaning, BundleToken, BundleWord
from learnjapanese_content.forms import conjugated_forms, missing_forms

POS = {"見る": "動詞-非自立可能", "ます": "助動詞", "た": "助動詞", "勉強": "名詞-普通名詞-サ変可能",
       "為る": "動詞-非自立可能", "を": "助詞-格助詞"}


def t(surface: str, word: str | None) -> BundleToken:
    return BundleToken(surface, surface, word)


def test_a_verb_and_its_endings_make_one_form():
    tokens = [t("見", "見る"), t("まし", "ます"), t("た", "た")]
    assert conjugated_forms(tokens, POS) == [("見ました", "見る")]


def test_a_suru_noun_joins_its_verb_and_plain_forms_are_left_out():
    tokens = [t("勉強", "勉強"), t("し", "為る"), t("ます", "ます"), t("を", "を"), t("見る", "見る")]
    assert conjugated_forms(tokens, POS) == [("勉強します", "為る")]


def test_forms_without_a_meaning_are_reported():
    words = [BundleWord(w, i, w, w, w, w, 1, 0.0, p) for i, (w, p) in enumerate(POS.items(), start=1)]
    tokens = [t("見", "見る"), t("まし", "ます"), t("た", "た")]
    assert missing_forms([tokens], words, []) != []
    assert missing_forms([tokens], words, [BundleFormMeaning("見ました", "見る", "saw", "vi")]) == []

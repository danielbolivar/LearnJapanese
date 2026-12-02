"""Readings that match the voice.

The furigana shown over a sentence must be what the voice says. VOICEVOX reads text with OpenJTalk, so the
reading of each token is taken from OpenJTalk's analysis of the very text the voice is given (pyopenjtalk
uses the same analyzer and dictionary). Where OpenJTalk misreads a word (この人 as この「じん」, 日本 as
にっぽん, 何です as なにです), the voice is given that word in kana instead, so voice and furigana agree on
the right reading. UniDic (fugashi) still splits the sentence into words; it only decides the reading where
it is listed in SPEAK_AS below.
"""

from __future__ import annotations


# Words OpenJTalk misreads, as (surface, reading UniDic gives in that sentence): the voice says UniDic's
# reading. Found by comparing both analyzers over the whole course (see docs/research/conjugated-forms-and-readings.md).
SPEAK_AS: set[tuple[str, str]] = {
    ("人", "ひと"), ("金", "かね"), ("他", "ほか"), ("辺", "へん"), ("角", "かど"),
    ("黄色", "きいろ"), ("行", "ぎょう"), ("柄", "がら"), ("風", "ふう"), ("民", "たみ"), ("泊", "ぱく"),
    ("良し", "よし"), ("種", "しゅ"), ("店", "みせ"), ("降り", "ふり"), ("日間", "かかん"), ("我", "われ"),
    ("一杯", "いっぱい"), ("色", "いろ"), ("章", "しょう"), ("都", "みやこ"), ("分", "ぶん"), ("山", "やま"),
    ("辛かっ", "つらかっ"), ("奴", "やつ"), ("勝っ", "かっ"), ("台", "だい"), ("皆", "みな"), ("下り", "おり"),
    ("被っ", "かぶっ"), ("話し", "はなし"), ("杯", "ばい"), ("杯", "ぱい"), ("間", "あいだ"), ("向い", "むい"), ("行か", "いか"), ("埋めよう", "うめよう"),
}

# Words the voice always says this way, whatever UniDic reads (OpenJTalk says にっぽん).
SPEAK_ALWAYS: dict[str, str] = {"日本": "にほん", "民": "たみ", "弦": "げん", "主": "ぬし", "描い": "かい", "描く": "かく",
                                 "可愛い": "かわいい"}

# Counters after 何 that change their first sound (何泊: なんぱく), which both analyzers miss.
AFTER_NAN: dict[str, str] = {"泊": "ぱく", "杯": "ばい", "本": "ぼん", "匹": "びき", "軒": "げん"}

# 何 is なん before these, なに elsewhere (OpenJTalk says なに before です, の, て, だ).
NAN_BEFORE = tuple("でのてだと")


def _hiragana(text: str) -> str:
    return "".join(chr(ord(c) - 0x60) if "ァ" <= c <= "ヶ" else c for c in text)


def _has_kanji(text: str) -> bool:
    return any("一" <= c <= "鿿" or c == "々" for c in text)


def forced_reading(morphemes: list, i: int) -> str | None:
    """The reading the voice must be given in kana for morpheme `i`, or None to let OpenJTalk read it."""
    m = morphemes[i]
    if m.surface in SPEAK_ALWAYS:
        return SPEAK_ALWAYS[m.surface]
    if m.surface in AFTER_NAN and i > 0 and morphemes[i - 1].surface == "何":
        return AFTER_NAN[m.surface]
    if m.surface == "何":
        following = morphemes[i + 1].surface if i + 1 < len(morphemes) else ""
        return "なん" if following.startswith(NAN_BEFORE) else None
    return m.reading if (m.surface, m.reading) in SPEAK_AS else None


def voice_readings(morphemes: list, fallback: list[str] | None = None,
                   frontend=None) -> tuple[str, list[str], bool]:
    """The text to give the voice, the reading of each morpheme as the voice says it, and whether every
    reading came from the voice's own analysis (False: some kept their `fallback`, UniDic's by default).
    Morphemes are course.Morpheme (surface, reading)."""
    if frontend is None:
        import pyopenjtalk
        frontend = pyopenjtalk.run_frontend
    forced = [forced_reading(morphemes, i) for i in range(len(morphemes))]
    pieces = [f if f is not None else m.surface for m, f in zip(morphemes, forced)]
    speech = "".join(pieces)
    starts, offset = [], 0
    for p in pieces:
        starts.append(offset)
        offset += len(p)
    ends = [s + len(p) for s, p in zip(starts, pieces)]

    # OpenJTalk's words with their place in the speech text.
    nodes, pos = [], 0
    for n in frontend(speech):
        at = speech.find(n["string"], pos)
        if at < 0:
            return speech, list(fallback or [m.reading for m in morphemes]), False
        nodes.append((at, at + len(n["string"]), _hiragana(n["read"]).replace("’", "")))
        pos = at + len(n["string"])

    readings = list(fallback or [m.reading for m in morphemes])
    exact = True
    i = 0
    while i < len(morphemes):
        # The smallest run of morphemes whose edges are also edges of OpenJTalk words.
        j = i
        while True:
            covering = [n for n in nodes if n[0] < ends[j] and n[1] > starts[i]]
            if not covering or (covering[0][0] == starts[i] and covering[-1][1] == ends[j]):
                break
            if j + 1 >= len(morphemes) or covering[-1][1] <= ends[j]:
                covering = None
                break
            j += 1
        if not covering:
            exact = exact and not any(_has_kanji(m.surface) for m in morphemes[i:j + 1])
            i = j + 1
            continue
        said = "".join(n[2] for n in covering)
        run = range(i, j + 1)
        split = _split(said, [forced[k] or morphemes[k].reading for k in run])
        if split is None:
            exact = exact and not any(_has_kanji(morphemes[k].surface) for k in run)
        else:
            for k, r in zip(run, split):
                # OpenJTalk sometimes reads a verb's ending twice (育て + て said as そだて + て for 育て).
                doubled = r != readings[k] and r.startswith(readings[k])
                if forced[k] is None and _has_kanji(morphemes[k].surface) and not doubled:
                    readings[k] = r
        i = j + 1
    for k, f in enumerate(forced):
        if f is not None:
            readings[k] = f
    return speech, readings, exact


def _split(said: str, guesses: list[str]) -> list[str] | None:
    """Splits what OpenJTalk says for a run of morphemes among them: each takes its UniDic reading while that
    is how the rest begins, and the last takes what is left (日本人: にほん + じん)."""
    out, rest = [], said
    for g in guesses[:-1]:
        if not rest.startswith(g):
            return None
        out.append(g)
        rest = rest[len(g):]
    if not rest:
        return None
    return out + [rest]

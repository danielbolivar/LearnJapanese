"""Pitch accent of each sentence as the voice says it, for the thin pitch line drawn after the reveal.

VOICEVOX reads text with OpenJTalk, and pyopenjtalk uses the same analyzer, so the accent phrases and accent
nuclei here are the ones in the audio. Stored per sentence as accent phrases separated by spaces, each mora
followed by H (high) or L (low): "わLたHしHのH ほHんLでLすL". Long vowels keep ー as said (せんせー).

Tokyo pattern inside an accent phrase with N morae and its nucleus a (0: none): the first mora is low unless
a is 1; from the second mora it stays high until the nucleus, and low after it (Hirata 2004b uses the same lines).
"""

from __future__ import annotations

SMALL = set("ゃゅょぁぃぅぇぉゎ")


def _hiragana(text: str) -> str:
    return "".join(chr(ord(c) - 0x60) if "ァ" <= c <= "ヶ" else c for c in text)


def morae(kana: str) -> list[str]:
    out: list[str] = []
    for c in kana:
        if c in SMALL and out:
            out[-1] += c
        else:
            out.append(c)
    return out


def high(position: int, nucleus: int) -> bool:
    """Whether mora `position` (from 1) of an accent phrase whose nucleus is `nucleus` is high."""
    if nucleus == 1:
        return position == 1
    if position == 1:
        return False
    return nucleus == 0 or position <= nucleus


def pitch_marks(speech: str, frontend=None) -> str:
    if frontend is None:
        import pyopenjtalk
        frontend = pyopenjtalk.run_frontend
    phrases: list[tuple[list[str], int]] = []
    for node in frontend(speech):
        said = _hiragana(str(node["pron"]).replace("’", ""))
        if node["mora_size"] == 0 or node["pos"] == "記号" or not said:
            # Punctuation ends an accent phrase.
            if phrases and phrases[-1][0]:
                phrases.append(([], 0))
            continue
        if node["chain_flag"] == 1 and phrases and phrases[-1][0]:
            phrases[-1][0].extend(morae(said))
        else:
            # The first word of an accent phrase carries the phrase's nucleus.
            phrases.append((morae(said), int(node["acc"])))
    return " ".join(
        "".join(m + ("H" if high(i, nucleus) else "L") for i, m in enumerate(ms, start=1))
        for ms, nucleus in phrases if ms
    )

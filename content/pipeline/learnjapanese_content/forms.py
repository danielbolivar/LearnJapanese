"""Meanings of conjugated forms (content/course/conjugated-forms.tsv).

The dictionary sheet shows a tapped verb or adjective as it appears in the sentence (見ました), its dictionary
form (見る), and what the whole form means there ("vi, miré"). The app groups the pieces itself (see
engine/Conjugation.kt); this module groups them the same way to check that every conjugated form in the course
and episodes has a meaning, and loads the meanings into the bundle.

Each row of the TSV: surface, word id of the verb or adjective (為る for 勉強しました), Spanish, English.
"""

from __future__ import annotations

from pathlib import Path

from .bundle import BundleFormMeaning, BundleToken, BundleWord

FORMS_FILE = Path(__file__).resolve().parents[2] / "course" / "conjugated-forms.tsv"

COPULAS = {"です", "だ", "じゃ"}
ENDINGS = {"て", "ば", "ながら", "たり"}
AFTER_TE = {"居る", "有る", "仕舞う", "置く", "見る", "行く", "来る", "下さる", "呉れる", "貰う", "上げる"}


def conjugated_forms(tokens: list[BundleToken], pos: dict[str, str],
                     display: dict[str, str] | None = None) -> list[tuple[str, str]]:
    """(surface, head word id) of each conjugated verb or adjective in a sentence. A word alone in its
    dictionary form (its id or its display spelling) is left out; a noun + する is kept."""
    display = display or {}
    def cls(t: BundleToken) -> str:
        return pos.get(t.word_id or "", "")

    def is_head(t: BundleToken) -> bool:
        return cls(t).startswith(("動詞", "形容詞"))

    def attaches(previous: BundleToken, t: BundleToken) -> bool:
        w = t.word_id
        if w is None:
            return False
        if w in COPULAS:
            return w == "です"
        return cls(t).startswith("助動詞") or w in ENDINGS or (previous.word_id == "て" and w in AFTER_TE) or w == "無い"

    out = []
    i = 0
    while i < len(tokens):
        if not is_head(tokens[i]):
            i += 1
            continue
        start = i - 1 if tokens[i].word_id == "為る" and i > 0 and "サ変" in cls(tokens[i - 1]) else i
        end = i
        while end + 1 < len(tokens) and attaches(tokens[end], tokens[end + 1]):
            end += 1
        surface = "".join(t.surface for t in tokens[start:end + 1])
        plain = surface in (tokens[i].word_id, display.get(tokens[i].word_id or ""), tokens[i].reading)
        if end > start or start < i or not plain:
            out.append((surface, tokens[i].word_id))
        i = end + 1
    return out


def load_forms(path: Path = FORMS_FILE) -> tuple[list[BundleFormMeaning], list[str]]:
    forms, problems, seen = [], [], set()
    if not path.is_file():
        return forms, problems
    for n, line in enumerate(path.read_text(encoding="utf-8").splitlines(), start=1):
        if not line.strip() or line.startswith("#"):
            continue
        parts = line.split("\t")
        if len(parts) != 4 or not all(p.strip() for p in parts):
            problems.append(f"{path.name}:{n}: needs 4 tab-separated columns (surface, word id, es, en)")
            continue
        surface, word_id, es, en = (p.strip() for p in parts)
        if (surface, word_id) in seen:
            problems.append(f"{path.name}:{n}: {surface} ({word_id}) is listed twice")
            continue
        seen.add((surface, word_id))
        forms.append(BundleFormMeaning(surface, word_id, meaning_en=en, meaning_es=es))
    return forms, problems


def missing_forms(token_lists: list[list[BundleToken]], words: list[BundleWord],
                  forms: list[BundleFormMeaning]) -> list[str]:
    """Conjugated forms used in sentences or episodes that the TSV gives no meaning for."""
    pos = {w.id: w.pos for w in words}
    display = {w.id: w.display for w in words}
    known = {(f.surface, f.word_id) for f in forms}
    missing = sorted({key for tokens in token_lists for key in conjugated_forms(tokens, pos, display)} - known)
    return [f"conjugated form without a meaning in {FORMS_FILE.name}: {s}\t{w}" for s, w in missing]

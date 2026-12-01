"""The spoken frequency list (TUBELEX-JA, lemma variant), as committed in content/course/."""

from __future__ import annotations

from dataclasses import dataclass
from pathlib import Path


@dataclass(frozen=True)
class Entry:
    rank: int
    lemma: str        # UniDic lemma, the same form fugashi + unidic-lite gives (e.g. 為る, 此れ)
    pos: str
    share: float      # share of all spoken tokens this lemma covers


def load_frequency(path: Path) -> list[Entry]:
    total = None
    entries: list[Entry] = []
    for line in path.read_text(encoding="utf-8").splitlines():
        if line.startswith("# total_tokens"):
            total = int(line.split("\t")[1])
            continue
        if line.startswith("#") or line.startswith("rank\t"):
            continue
        rank, lemma, pos, count = line.split("\t")
        entries.append(Entry(int(rank), lemma, pos, int(count)))  # count, turned into a share below
    if total is None:
        raise ValueError(f"{path}: missing '# total_tokens' line")
    return [Entry(e.rank, e.lemma, e.pos, e.share / total) for e in entries]


# Parts of speech that are never course words: numbers, sound captions, symbols and fillers.
NEVER_TAUGHT_POS = ("NUM", "CCDESC", "補助記号", "感動詞-フィラー", "名詞-数詞", "接尾辞-名詞的-助数詞")


def next_words(entries: list[Entry], taught: set[str], skipped: set[str], count: int) -> list[Entry]:
    """The `count` most frequent words that are neither taught yet, explicitly skipped, nor never taught."""
    out = []
    for e in entries:
        if e.lemma in taught or e.lemma in skipped or e.pos.startswith(NEVER_TAUGHT_POS):
            continue
        out.append(e)
        if len(out) == count:
            break
    return out

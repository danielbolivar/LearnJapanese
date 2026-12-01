"""Splits the bundle's audio into packs that the app downloads once, so the APK stays small (ADR 0006).

    python3 content/pipeline/learnjapanese_content/packs.py --content app/src/main/assets/content --out DIR

The audio of the first words on the path (sentences, their dictionary words, the first episodes) stays in
the APK, so a new learner starts offline. The rest goes into packs of about PACK_WORDS path words each: a
sentence goes with the word it teaches, a dictionary word with the first sentence or episode that uses it,
an episode with the last path word it needs. A pack's name is the hash of its files, so an update only
downloads the packs whose audio changed.

Writes the zips into --out, writes `audio-packs.json` next to content.db and deletes the packed files
from the content's audio directory (run it on a release checkout only). Standard library only, so the
release workflow needs no setup.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import sqlite3
import sys
import zipfile
from pathlib import Path

PACK_WORDS = 300
RELEASE_TAG = "audio-packs"


def assign(db: sqlite3.Connection) -> dict[str, int]:
    """Audio file -> pack number; pack 0 stays in the APK."""
    packs: dict[str, int] = {}

    def put(name: str | None, pack: int) -> None:
        if name and pack < packs.get(name, 1 << 30):
            packs[name] = pack

    first_use: dict[str, int] = {}
    for audio, slow, slot, entry in db.execute(
            "SELECT s.audio, s.audio_slow, s.slot, t.entry_id FROM sentence s LEFT JOIN token t ON t.sentence_id = s.id"):
        put(audio, slot // PACK_WORDS)
        put(slow, slot // PACK_WORDS)
        if entry:
            first_use[entry] = min(first_use.get(entry, slot), slot)
    if has_table(db, "episode"):
        rank = dict(db.execute("SELECT id, rank FROM word"))
        for (episode,) in db.execute("SELECT id FROM episode ORDER BY position"):
            tokens = db.execute("SELECT word_id, entry_id FROM episode_token WHERE episode_id = ?", (episode,)).fetchall()
            needs = max((rank[w] for w, _ in tokens if w in rank), default=0)
            for (audio,) in db.execute("SELECT audio FROM episode_line WHERE episode_id = ?", (episode,)):
                put(audio, needs // PACK_WORDS)
            for _, entry in tokens:
                if entry:
                    first_use[entry] = min(first_use.get(entry, needs), needs)
    last = max(packs.values(), default=0)
    if has_table(db, "entry"):
        for entry, audio in db.execute("SELECT id, audio FROM entry WHERE audio IS NOT NULL"):
            put(audio, first_use.get(entry, last * PACK_WORDS) // PACK_WORDS)
    return packs


def has_table(db: sqlite3.Connection, name: str) -> bool:
    return db.execute("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", (name,)).fetchone() is not None


def split(content: Path, out: Path) -> dict:
    """Writes the packs and the manifest, deletes the packed audio; returns the manifest."""
    audio = content / "audio"
    db = sqlite3.connect(content / "content.db")
    try:
        packs = assign(db)
    finally:
        db.close()
    groups: dict[int, list[str]] = {}
    for name, pack in packs.items():
        if pack > 0 and (audio / name).is_file():
            groups.setdefault(pack, []).append(name)
    out.mkdir(parents=True, exist_ok=True)
    manifest = {"release": RELEASE_TAG, "packs": []}
    for pack in sorted(groups):
        files = sorted(groups[pack])
        digest = hashlib.sha256()
        for name in files:
            digest.update(name.encode() + b"\0" + hashlib.sha256((audio / name).read_bytes()).digest())
        zip_name = f"audio-{digest.hexdigest()[:16]}.zip"
        path = out / zip_name
        with zipfile.ZipFile(path, "w", zipfile.ZIP_STORED) as z:  # Opus is already compressed.
            for name in files:
                info = zipfile.ZipInfo(name, date_time=(2020, 1, 1, 0, 0, 0))  # Same files, same zip.
                z.writestr(info, (audio / name).read_bytes())
        manifest["packs"].append({
            "name": zip_name,
            "size": path.stat().st_size,
            "sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
            "files": files,
        })
    (content / "audio-packs.json").write_text(json.dumps(manifest, ensure_ascii=False), encoding="utf-8")
    for p in manifest["packs"]:
        for name in p["files"]:
            (audio / name).unlink()
    return manifest


def main(argv: list[str] | None = None) -> int:
    args = argparse.ArgumentParser()
    args.add_argument("--content", type=Path, required=True, help="the app's assets/content directory")
    args.add_argument("--out", type=Path, required=True, help="where the pack zips are written")
    opts = args.parse_args(argv)
    manifest = split(opts.content, opts.out)
    kept = sum(1 for _ in (opts.content / "audio").iterdir())
    total = sum(p["size"] for p in manifest["packs"])
    print(f"{len(manifest['packs'])} packs, {total / 1e6:.1f} MB; {kept} files stay in the APK")
    return 0


if __name__ == "__main__":
    sys.exit(main())

"""Build the hand-made fixture content bundle used by the walking skeleton.

Writes app/src/main/assets/content/content.db (read-only SQLite) and one mono
Opus file per sentence under app/src/main/assets/content/audio/.

Requires: pyopenjtalk (pip install pyopenjtalk), numpy and ffmpeg with libopus.
Run from the repo root:  python content/fixture/build_fixture.py

The real content pipeline (Tatoeba + AI + Sudachi + VOICEVOX) replaces this
script; the bundle schema below is the contract the app reads.
"""

import json
import sqlite3
import subprocess
import tempfile
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SOURCE = Path(__file__).with_name("fixture.json")
OUT = ROOT / "app" / "src" / "main" / "assets" / "content"

SCHEMA = """
CREATE TABLE bundle (key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE word (
    id TEXT PRIMARY KEY,
    rank INTEGER NOT NULL UNIQUE,
    lemma TEXT NOT NULL,
    reading TEXT NOT NULL,
    meaning_en TEXT NOT NULL,
    meaning_es TEXT NOT NULL
);
CREATE TABLE sentence (
    id TEXT PRIMARY KEY,
    position INTEGER NOT NULL UNIQUE,
    japanese TEXT NOT NULL,
    translation_en TEXT NOT NULL,
    translation_es TEXT NOT NULL,
    audio TEXT NOT NULL
);
CREATE TABLE token (
    sentence_id TEXT NOT NULL REFERENCES sentence(id),
    position INTEGER NOT NULL,
    surface TEXT NOT NULL,
    reading TEXT NOT NULL,
    word_id TEXT REFERENCES word(id),
    PRIMARY KEY (sentence_id, position)
);
CREATE TABLE credit (subject TEXT NOT NULL, credit TEXT NOT NULL, license TEXT NOT NULL);
"""


def synthesize(text: str, target: Path) -> None:
    import numpy as np
    import pyopenjtalk

    samples, rate = pyopenjtalk.tts(text)
    with tempfile.NamedTemporaryFile(suffix=".wav") as tmp:
        with wave.open(tmp.name, "wb") as wav:
            wav.setnchannels(1)
            wav.setsampwidth(2)
            wav.setframerate(rate)
            wav.writeframes(samples.astype(np.int16).tobytes())
        subprocess.run(
            ["ffmpeg", "-loglevel", "error", "-y", "-i", tmp.name,
             "-ac", "1", "-c:a", "libopus", "-b:a", "32k", str(target)],
            check=True,
        )


def main() -> None:
    data = json.loads(SOURCE.read_text(encoding="utf-8"))
    (OUT / "audio").mkdir(parents=True, exist_ok=True)
    db_path = OUT / "content.db"
    db_path.unlink(missing_ok=True)

    db = sqlite3.connect(db_path)
    db.executescript(SCHEMA)
    db.execute("INSERT INTO bundle VALUES ('version', ?)", ("fixture-1",))
    for w in data["words"]:
        db.execute("INSERT INTO word VALUES (?, ?, ?, ?, ?, ?)",
                   (w["id"], w["rank"], w["lemma"], w["reading"], w["en"], w["es"]))
    for position, s in enumerate(data["sentences"]):
        japanese = "".join(t[0] for t in s["tokens"])
        audio = f"{s['id']}.opus"
        db.execute("INSERT INTO sentence VALUES (?, ?, ?, ?, ?, ?)",
                   (s["id"], position, japanese, s["en"], s["es"], audio))
        for i, (surface, reading, word_id) in enumerate(s["tokens"]):
            db.execute("INSERT INTO token VALUES (?, ?, ?, ?, ?)",
                       (s["id"], i, surface, reading, word_id))
        synthesize(japanese, OUT / "audio" / audio)
    for c in data["credits"]:
        db.execute("INSERT INTO credit VALUES (?, ?, ?)", (c["subject"], c["credit"], c["license"]))
    db.commit()
    db.execute("VACUUM")
    db.close()
    print(f"Wrote {db_path} and {len(data['sentences'])} audio files")


if __name__ == "__main__":
    main()

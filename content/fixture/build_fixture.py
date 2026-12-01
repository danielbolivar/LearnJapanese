"""Build the hand-made fixture content bundle used by the walking skeleton.

Writes app/src/main/assets/content/content.db (read-only SQLite) and two mono
Opus files per sentence under app/src/main/assets/content/audio/: the sentence at
learner pace, and a slow version that says it word group by word group with
pauses in between. See "Audio rules" in docs/plan.md.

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
    audio TEXT NOT NULL,
    audio_slow TEXT NOT NULL
);
CREATE TABLE token (
    sentence_id TEXT NOT NULL REFERENCES sentence(id),
    position INTEGER NOT NULL,
    surface TEXT NOT NULL,
    reading TEXT NOT NULL,
    word_id TEXT REFERENCES word(id),
    entry_id TEXT REFERENCES entry(id),
    PRIMARY KEY (sentence_id, position)
);
CREATE TABLE entry (
    id TEXT PRIMARY KEY,
    headword TEXT NOT NULL,
    reading TEXT NOT NULL,
    gloss_en TEXT NOT NULL,
    gloss_es TEXT NOT NULL,
    gloss_es_source TEXT NOT NULL,
    audio TEXT
);
CREATE TABLE credit (subject TEXT NOT NULL, credit TEXT NOT NULL, license TEXT NOT NULL);
"""


# Audio rules (docs/plan.md): learner pace, silence around every sentence, and a
# slow version made of word groups separated by pauses.
PACE = 0.8
SLOW_PACE = 0.7
EDGE_SILENCE_S = 0.3
GROUP_SILENCE_S = 0.4

# Words that attach to the word before them when grouping (particles, copula).
# The real pipeline takes this from Sudachi's parts of speech.
BOUND_WORDS = {"は", "の", "か", "です"}


def word_groups(tokens: list) -> list[str]:
    """Split a sentence into word groups: a word plus the bound words and punctuation after it."""
    groups: list[str] = []
    for surface, _reading, word_id in tokens:
        attaches = word_id is None or word_id in BOUND_WORDS
        if groups and attaches:
            groups[-1] += surface
        else:
            groups.append(surface)
    return groups


def silence(seconds: float, rate: int):
    import numpy as np

    return np.zeros(int(seconds * rate))


def speak(parts: list[str], speed: float, gap_s: float):
    """Synthesize each part and join them with silence, padded at both ends."""
    import numpy as np
    import pyopenjtalk

    chunks, rate = [], 48000
    for i, part in enumerate(parts):
        samples, rate = pyopenjtalk.tts(part, speed=speed)
        if i:
            chunks.append(silence(gap_s, rate))
        chunks.append(samples)
    edge = silence(EDGE_SILENCE_S, rate)
    return np.concatenate([edge, *chunks, edge]), rate


def write_opus(samples, rate: int, target: Path) -> None:
    import numpy as np

    with tempfile.NamedTemporaryFile(suffix=".wav") as tmp:
        with wave.open(tmp.name, "wb") as wav:
            wav.setnchannels(1)
            wav.setsampwidth(2)
            wav.setframerate(rate)
            wav.writeframes(np.clip(samples, -32768, 32767).astype(np.int16).tobytes())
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
    db.execute("INSERT INTO bundle VALUES ('version', ?)", ("fixture-3",))
    for w in data["words"]:
        db.execute("INSERT INTO word VALUES (?, ?, ?, ?, ?, ?)",
                   (w["id"], w["rank"], w["lemma"], w["reading"], w["en"], w["es"]))
    # Dictionary: one hand-made entry per word, voiced on its own (the real pipeline uses JMdict).
    for w in data["words"]:
        entry_id, audio = f"fixture:{w['id']}", f"word-{w['rank']:02d}.opus"
        db.execute("INSERT INTO entry VALUES (?, ?, ?, ?, ?, ?, ?)",
                   (entry_id, w["lemma"], w["reading"], w["en"], w["es"], "hand", audio))
        write_opus(*speak([w["reading"]], PACE, 0), OUT / "audio" / audio)
    for position, s in enumerate(data["sentences"]):
        japanese = "".join(t[0] for t in s["tokens"])
        audio, audio_slow = f"{s['id']}.opus", f"{s['id']}.slow.opus"
        db.execute("INSERT INTO sentence VALUES (?, ?, ?, ?, ?, ?, ?)",
                   (s["id"], position, japanese, s["en"], s["es"], audio, audio_slow))
        for i, (surface, reading, word_id) in enumerate(s["tokens"]):
            entry_id = f"fixture:{word_id}" if word_id else None
            db.execute("INSERT INTO token VALUES (?, ?, ?, ?, ?, ?)",
                       (s["id"], i, surface, reading, word_id, entry_id))
        write_opus(*speak([japanese], PACE, 0), OUT / "audio" / audio)
        write_opus(*speak(word_groups(s["tokens"]), SLOW_PACE, GROUP_SILENCE_S), OUT / "audio" / audio_slow)
    for c in data["credits"]:
        db.execute("INSERT INTO credit VALUES (?, ?, ?)", (c["subject"], c["credit"], c["license"]))
    db.commit()
    db.execute("VACUUM")
    db.close()
    print(f"Wrote {db_path} and {2 * len(data['sentences']) + len(data['words'])} audio files")


if __name__ == "__main__":
    main()

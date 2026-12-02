"""The content bundle: the read-only SQLite database plus audio files that ship inside the app.

This schema is the contract with the app (app/.../data/ContentBundle.kt).
"""

from __future__ import annotations

import sqlite3
from dataclasses import dataclass, field
from pathlib import Path

SCHEMA = """
CREATE TABLE bundle (key TEXT PRIMARY KEY, value TEXT NOT NULL);
CREATE TABLE word (
    id TEXT PRIMARY KEY,
    rank INTEGER NOT NULL UNIQUE,      -- position on the path: the order words are taught in
    lemma TEXT NOT NULL,               -- how the word is shown
    reading TEXT NOT NULL,
    meaning_en TEXT NOT NULL,
    meaning_es TEXT NOT NULL,
    freq_rank INTEGER NOT NULL,        -- rank in the spoken frequency list
    freq_share REAL NOT NULL,          -- share of spoken tokens this word covers (for coverage)
    pos TEXT NOT NULL DEFAULT ''       -- UniDic part of speech (e.g. 名詞-普通名詞-一般), for plausible exercise options
);
CREATE TABLE sentence (
    id TEXT PRIMARY KEY,
    position INTEGER NOT NULL UNIQUE,
    slot INTEGER NOT NULL,             -- path position of the one word this sentence teaches
    japanese TEXT NOT NULL,
    translation_en TEXT NOT NULL,
    translation_es TEXT NOT NULL,
    audio TEXT NOT NULL,
    audio_slow TEXT NOT NULL,
    voice TEXT NOT NULL DEFAULT '',    -- who says it (VOICEVOX character), so reviews can change voice
    pitch TEXT NOT NULL DEFAULT ''     -- accent phrases, each mora followed by H or L (pitch.py)
);
CREATE TABLE entry (
    id TEXT PRIMARY KEY,               -- JMdict sequence number, or a pipeline id for hand-made entries
    headword TEXT NOT NULL,            -- spelling shown to the learner
    reading TEXT NOT NULL,             -- kana
    gloss_en TEXT NOT NULL,            -- up to ~3 senses joined with "; "
    gloss_es TEXT NOT NULL,
    gloss_es_source TEXT NOT NULL,     -- 'jmdict', 'ai' or 'hand'
    audio TEXT                         -- the word said alone, file in audio/; NULL until voiced
);
CREATE TABLE token (
    sentence_id TEXT NOT NULL REFERENCES sentence(id),
    position INTEGER NOT NULL,
    surface TEXT NOT NULL,
    reading TEXT NOT NULL,
    word_id TEXT,
    entry_id TEXT REFERENCES entry(id), -- dictionary entry; NULL only for punctuation
    PRIMARY KEY (sentence_id, position)
);
CREATE TABLE conjugated_form (
    surface TEXT NOT NULL,             -- a conjugated verb or adjective as written in sentences (見ました)
    word_id TEXT NOT NULL,             -- the word it conjugates (見る; 為る for 勉強しました)
    meaning_en TEXT NOT NULL,          -- what the whole form means ("saw")
    meaning_es TEXT NOT NULL,
    PRIMARY KEY (surface, word_id)
);
CREATE TABLE speech (
    id TEXT PRIMARY KEY,               -- sentence id, or episode line id
    text TEXT NOT NULL                 -- what the voice was given (kana where it misreads the kanji)
);
CREATE TABLE credit (subject TEXT NOT NULL, credit TEXT NOT NULL, license TEXT NOT NULL);
CREATE TABLE episode (
    id TEXT PRIMARY KEY,
    position INTEGER NOT NULL UNIQUE,  -- easiest first
    title_en TEXT NOT NULL,
    title_es TEXT NOT NULL,
    dialogue INTEGER NOT NULL DEFAULT 0 -- 1: a mini dialogue whose B lines the learner says
);
CREATE TABLE episode_line (
    episode_id TEXT NOT NULL REFERENCES episode(id),
    position INTEGER NOT NULL,
    speaker TEXT NOT NULL,             -- A, B (dialogue voices) or N (narrator)
    japanese TEXT NOT NULL,
    translation_en TEXT NOT NULL,
    translation_es TEXT NOT NULL,
    audio TEXT NOT NULL,
    PRIMARY KEY (episode_id, position)
);
CREATE TABLE episode_token (
    episode_id TEXT NOT NULL,
    line INTEGER NOT NULL,
    position INTEGER NOT NULL,
    surface TEXT NOT NULL,
    reading TEXT NOT NULL,
    word_id TEXT,
    entry_id TEXT REFERENCES entry(id),
    PRIMARY KEY (episode_id, line, position)
);
CREATE TABLE episode_question (        -- shown before an episode, answered after it
    episode_id TEXT NOT NULL REFERENCES episode(id),
    question INTEGER NOT NULL,
    option INTEGER NOT NULL,           -- -1 is the question itself; 0 is the right answer, then the wrong ones
    text_en TEXT NOT NULL,
    text_es TEXT NOT NULL,
    PRIMARY KEY (episode_id, question, option)
);
"""


@dataclass(frozen=True)
class BundleWord:
    id: str
    path_index: int
    display: str
    reading: str
    meaning_en: str
    meaning_es: str
    freq_rank: int
    freq_share: float
    pos: str = ""


@dataclass(frozen=True)
class BundleToken:
    surface: str
    reading: str
    word_id: str | None
    entry_id: str | None = None


@dataclass(frozen=True)
class BundleEntry:
    """A dictionary entry: what the learner sees when tapping a word in a sentence."""

    id: str
    headword: str
    reading: str
    gloss_en: str
    gloss_es: str
    gloss_es_source: str  # 'jmdict', 'ai' or 'hand'
    audio: str | None = None


@dataclass(frozen=True)
class BundleSentence:
    id: str
    slot: int
    japanese: str
    translation_en: str
    translation_es: str
    tokens: list[BundleToken]
    audio: str
    audio_slow: str
    voice: str = ""    # who says it; empty for episode lines (their voice comes from the speaker)
    # Pitch accent as the voice says it (see pitch.py); empty when unknown.
    pitch: str = ""


@dataclass(frozen=True)
class BundleFormMeaning:
    surface: str
    word_id: str
    meaning_en: str
    meaning_es: str


@dataclass(frozen=True)
class Credit:
    subject: str
    credit: str
    license: str


@dataclass
class Bundle:
    words: list[BundleWord]
    sentences: list[BundleSentence]
    credits: list[Credit] = field(default_factory=list)
    version: str = "dev"
    entries: list[BundleEntry] = field(default_factory=list)
    episodes: list = field(default_factory=list)  # list[episodes.BundleEpisode]
    forms: list[BundleFormMeaning] = field(default_factory=list)
    speech: dict[str, str] = field(default_factory=dict)  # sentence or line id -> text given to the voice


def write_bundle(bundle: Bundle, out: Path) -> None:
    """Writes content.db into `out` and creates `out/audio/` (audio files are written separately)."""
    (out / "audio").mkdir(parents=True, exist_ok=True)
    db_path = out / "content.db"
    db_path.unlink(missing_ok=True)
    db = sqlite3.connect(db_path)
    db.executescript(SCHEMA)
    db.execute("INSERT INTO bundle VALUES ('version', ?)", (bundle.version,))
    for e in bundle.entries:
        db.execute("INSERT INTO entry VALUES (?, ?, ?, ?, ?, ?, ?)",
                   (e.id, e.headword, e.reading, e.gloss_en, e.gloss_es, e.gloss_es_source, e.audio))
    for w in bundle.words:
        db.execute("INSERT INTO word VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                   (w.id, w.path_index, w.display, w.reading, w.meaning_en, w.meaning_es, w.freq_rank, w.freq_share, w.pos))
    for position, s in enumerate(bundle.sentences):
        db.execute("INSERT INTO sentence VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                   (s.id, position, s.slot, s.japanese, s.translation_en, s.translation_es, s.audio, s.audio_slow,
                    s.voice, s.pitch))
        for i, t in enumerate(s.tokens):
            db.execute("INSERT INTO token VALUES (?, ?, ?, ?, ?, ?)",
                       (s.id, i, t.surface, t.reading, t.word_id, t.entry_id))
    for sid, text in bundle.speech.items():
        db.execute("INSERT INTO speech VALUES (?, ?)", (sid, text))
    for f in bundle.forms:
        db.execute("INSERT INTO conjugated_form VALUES (?, ?, ?, ?)", (f.surface, f.word_id, f.meaning_en, f.meaning_es))
    for c in bundle.credits:
        db.execute("INSERT INTO credit VALUES (?, ?, ?)", (c.subject, c.credit, c.license))
    for position, e in enumerate(bundle.episodes):
        db.execute("INSERT INTO episode VALUES (?, ?, ?, ?, ?)",
                   (e.id, position, e.title_en, e.title_es, int(e.dialogue)))
        for n, (line, speaker) in enumerate(zip(e.lines, e.speakers)):
            db.execute("INSERT INTO episode_line VALUES (?, ?, ?, ?, ?, ?, ?)",
                       (e.id, n, speaker, line.japanese, line.translation_en, line.translation_es, line.audio))
            for i, t in enumerate(line.tokens):
                db.execute("INSERT INTO episode_token VALUES (?, ?, ?, ?, ?, ?, ?)",
                           (e.id, n, i, t.surface, t.reading, t.word_id, t.entry_id))
        for q, question in enumerate(e.questions):
            for o, (en, es) in enumerate([(question.en, question.es)] + list(question.options), start=-1):
                db.execute("INSERT INTO episode_question VALUES (?, ?, ?, ?, ?)", (e.id, q, o, en, es))
    db.commit()
    db.execute("VACUUM")
    db.close()


def read_bundle(path: Path) -> Bundle:
    db = sqlite3.connect(path / "content.db")
    try:
        words = [BundleWord(*row) for row in db.execute(
            "SELECT id, rank, lemma, reading, meaning_en, meaning_es, freq_rank, freq_share, pos FROM word ORDER BY rank")]
        tokens: dict[str, list[BundleToken]] = {}
        for sid, surface, reading, word_id, entry_id in db.execute(
                "SELECT sentence_id, surface, reading, word_id, entry_id FROM token ORDER BY sentence_id, position"):
            tokens.setdefault(sid, []).append(BundleToken(surface, reading, word_id, entry_id))
        pitch = ", pitch" if any(c[1] == "pitch" for c in db.execute("PRAGMA table_info(sentence)")) else ", ''"
        sentences = [
            BundleSentence(id=sid, slot=slot, japanese=ja, translation_en=en, translation_es=es,
                           tokens=tokens.get(sid, []), audio=audio, audio_slow=slow, voice=voice, pitch=marks)
            for sid, slot, ja, en, es, audio, slow, voice, marks in db.execute(
                "SELECT id, slot, japanese, translation_en, translation_es, audio, audio_slow, voice" + pitch
                + " FROM sentence ORDER BY position")
        ]
        entries = [BundleEntry(*row) for row in db.execute(
            "SELECT id, headword, reading, gloss_en, gloss_es, gloss_es_source, audio FROM entry ORDER BY rowid")]
        credits = [Credit(*row) for row in db.execute("SELECT subject, credit, license FROM credit")]
        episodes = _read_episodes(db)
        version = db.execute("SELECT value FROM bundle WHERE key = 'version'").fetchone()[0]
    finally:
        db.close()
    return Bundle(words=words, sentences=sentences, credits=credits, version=version, entries=entries, episodes=episodes)


def _read_episodes(db: sqlite3.Connection) -> list:
    from .episodes import BundleEpisode, EpisodeQuestion

    if not db.execute("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'episode'").fetchone():
        return []
    tokens: dict[tuple[str, int], list[BundleToken]] = {}
    for eid, line, surface, reading, word_id, entry_id in db.execute(
            "SELECT episode_id, line, surface, reading, word_id, entry_id FROM episode_token ORDER BY episode_id, line, position"):
        tokens.setdefault((eid, line), []).append(BundleToken(surface, reading, word_id, entry_id))
    episodes = []
    has_dialogue = any(c[1] == "dialogue" for c in db.execute("PRAGMA table_info(episode)"))
    select = "SELECT id, title_en, title_es" + (", dialogue" if has_dialogue else ", 0") + " FROM episode ORDER BY position"
    for eid, en, es, dialogue in db.execute(select).fetchall():
        rows = db.execute("SELECT position, speaker, japanese, translation_en, translation_es, audio FROM episode_line "
                          "WHERE episode_id = ? ORDER BY position", (eid,)).fetchall()
        lines = [BundleSentence(id=f"{eid}-{n + 1:02d}", slot=0, japanese=ja, translation_en=l_en, translation_es=l_es,
                                tokens=tokens.get((eid, n), []), audio=audio, audio_slow="")
                 for n, _, ja, l_en, l_es, audio in rows]
        questions = []
        if db.execute("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'episode_question'").fetchone():
            texts: dict[int, list[tuple[str, str]]] = {}
            for q, q_en, q_es in db.execute("SELECT question, text_en, text_es FROM episode_question "
                                            "WHERE episode_id = ? ORDER BY question, option", (eid,)):
                texts.setdefault(q, []).append((q_en, q_es))
            questions = [EpisodeQuestion(t[0][0], t[0][1], t[1:]) for _, t in sorted(texts.items())]
        episodes.append(BundleEpisode(eid, en, es, lines, [r[1] for r in rows], questions, bool(dialogue)))
    return episodes

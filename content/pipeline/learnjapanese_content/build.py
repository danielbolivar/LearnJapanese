"""Builds the content bundle from the course source: text, dictionary, VOICEVOX audio, credits, then the verifier.

    python -m learnjapanese_content.build --out build/content --no-audio          # text checks only
    python -m learnjapanese_content.build --out build/content                     # all audio, then verify
    python -m learnjapanese_content.build --out build/audio --shard 2/8           # audio of one shard only
    python -m learnjapanese_content.build --out build/content --audio-from DIR    # assemble shards, verify

Dictionary entries need the latest jmdict-simplified files (--jmdict-eng, --jmdict-spa; see
content/README.md). Without them the bundle has no entries and the dictionary checks are skipped.

`--reuse DIR` copies the audio of sentences and entries whose text is unchanged from an earlier bundle
(the one in the app) instead of synthesizing them again. Exits non-zero if the verifier finds any problem,
so a bad bundle never ships.
"""

from __future__ import annotations

import argparse
import hashlib
import shutil
import sqlite3
import sys
from dataclasses import replace
from datetime import date
from pathlib import Path

import yaml

from .bundle import Bundle, BundleEntry, BundleSentence, Credit, write_bundle
from .course import course_files, load_course
from .dictionary import JMDICT_CREDIT, Jmdict, course_entries
from .episodes import BundleEpisode, episode_files, load_episodes
from .forms import load_forms, missing_forms
from .frequency import load_frequency
from .pitch import pitch_marks
from .verifier import check_sentences, verify

COURSE = Path(__file__).resolve().parents[2] / "course"
EPISODES = Path(__file__).resolve().parents[2] / "episodes"
DIALOGUES = Path(__file__).resolve().parents[2] / "dialogues"
# Episode voices by speaker, as indexes into voicevox.VOICES: A and B talk, N narrates.
SPEAKER_VOICE = {"A": 0, "B": 1, "N": 2}

TEXT_CREDITS = [
    Credit("Word frequencies", "TUBELEX-JA, Adam Nohejl (https://github.com/naist-nlp/tubelex)", "BSD-3-Clause"),
    Credit("Sentences and translations", "LearnJapanese contributors, written with AI help", "MIT"),
]
AUDIO_TERMS = "VOICEVOX terms and the character's terms (not MIT)"


def voice_index(sentence_id: str, voices: int) -> int:
    """A sentence keeps its voice however the course grows; every word is heard in more than one voice."""
    return int(hashlib.sha1(sentence_id.encode()).hexdigest(), 16) % voices


def with_voices(sentences: list[BundleSentence]) -> list[BundleSentence]:
    """Names who says each sentence, so the app can bring a word back in a different voice."""
    from .voicevox import VOICES
    return [replace(s, voice=VOICES[voice_index(s.id, len(VOICES))][0]) for s in sentences]


def entry_audio(entry: BundleEntry) -> str:
    """The file of an entry said on its own, named by its id so it stays put as the course grows."""
    return f"entry-{hashlib.sha1(entry.id.encode()).hexdigest()[:12]}.opus"


def reusable(previous: Path | None) -> tuple[dict[str, tuple[str, str]], dict[str, tuple[str, str]]]:
    """An earlier bundle's sentence and episode line ids -> (text the voice was given, voice), and entry id ->
    (reading, audio file). The text is the Japanese for bundles made before the speech table; episode lines have
    no voice name (their speaker names it)."""
    if previous is None or not (previous / "content.db").is_file():
        return {}, {}
    db = sqlite3.connect(previous / "content.db")
    try:
        def has(table: str) -> bool:
            return db.execute("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", (table,)).fetchone() is not None
        said = dict(db.execute("SELECT id, text FROM speech")) if has("speech") else {}
        columns = {row[1] for row in db.execute("PRAGMA table_info(sentence)")}
        if "voice" in columns:
            sentences = {i: (said.get(i, ja), v) for i, ja, v in db.execute("SELECT id, japanese, voice FROM sentence")}
        else:
            # Made before sentences named their voice: they used the first three voices.
            from .voicevox import LEGACY_VOICES
            sentences = {i: (said.get(i, ja), LEGACY_VOICES[voice_index(i, len(LEGACY_VOICES))][0])
                         for i, ja in db.execute("SELECT id, japanese FROM sentence")}
        if has("episode_line"):
            # A line's audio file is named by its id, and its voice by its speaker.
            sentences |= {audio[:-5] + "/" + speaker: (said.get(audio[:-5], ja), "") for audio, speaker, ja in
                          db.execute("SELECT audio, speaker, japanese FROM episode_line")}
        entries = {}
        if has("entry"):
            entries = {i: (r, a) for i, r, a in db.execute("SELECT id, reading, audio FROM entry") if a}
        return sentences, entries
    finally:
        db.close()


def episode_lines(episodes: list[BundleEpisode]) -> list[tuple[BundleSentence, str]]:
    return [(line, speaker) for e in episodes for line, speaker in zip(e.lines, e.speakers)]


def synthesize(sentences: list[BundleSentence], entries: list[BundleEntry], speech: dict[str, str], audio: Path,
               url: str, previous: Path | None, lines: list[tuple[BundleSentence, str]] = ()) -> int:
    """Writes both audio files of every sentence, the audio of every entry and of every episode line into
    `audio`; returns how many were synthesized anew."""
    from .voicevox import VOICES, Engine, write_opus

    old_sentences, old_entries = reusable(previous)
    engine = None
    voices = []

    def voice(index: int):
        nonlocal engine, voices
        if engine is None:
            engine = Engine(url)
            voices = engine.voices()
        return engine, voices[index]

    made = 0
    for i, s in enumerate(sentences):
        names = [s.audio, s.audio_slow]
        if previous and old_sentences.get(s.id) == (speech[s.id], s.voice) and all((previous / "audio" / n).is_file() for n in names):
            for n in names:
                shutil.copyfile(previous / "audio" / n, audio / n)
            continue
        eng, v = voice([name for name, _ in VOICES].index(s.voice))
        write_opus(eng.wav(speech[s.id], v, slow=False), audio / s.audio)
        write_opus(eng.wav(speech[s.id], v, slow=True), audio / s.audio_slow)
        made += 1
        if made % 50 == 1:
            print(f"audio {i + 1}/{len(sentences)}", flush=True)
    for line, speaker in lines:
        old = previous / "audio" / line.audio if previous else None
        if old and old_sentences.get(f"{line.id}/{speaker}") == (speech[line.id], "") and old.is_file():
            shutil.copyfile(old, audio / line.audio)
            continue
        eng, v = voice(SPEAKER_VOICE[speaker])
        write_opus(eng.wav(speech[line.id], v, slow=False), audio / line.audio)
        made += 1
    # Each dictionary entry said on its own, by one voice, from its reading (so は is said わ).
    for e in entries:
        name = entry_audio(e)
        reading, old = old_entries.get(e.id, (None, None))
        if previous and reading == e.reading and (previous / "audio" / old).is_file():
            shutil.copyfile(previous / "audio" / old, audio / name)
            continue
        eng, v = voice(0)
        write_opus(eng.wav(e.reading, v, slow=False), audio / name)
        made += 1
    return made


def dictionary(opts, course, episodes: list[BundleEpisode]) -> tuple[list[BundleEntry], list[BundleSentence], list[BundleEpisode]]:
    """Entries for the course, and its sentences and episodes linked to them; no entries without JMdict files."""
    if not opts.jmdict_eng:
        return [], course.sentences, episodes
    pins = {}
    for path in opts.course or course_files(COURSE):
        source = yaml.safe_load(path.read_text(encoding="utf-8")) or {}
        pins |= {w["id"]: str(w["jmdict"]) for w in source.get("words", []) if "jmdict" in w}
    lines = [line for e in episodes for line in e.lines]
    entries, linked = course_entries(Jmdict(opts.jmdict_eng, opts.jmdict_spa), course.words, course.sentences + lines, pins)
    sentences, by_id = linked[:len(course.sentences)], {s.id: s for s in linked[len(course.sentences):]}
    episodes = [replace(e, lines=[by_id[line.id] for line in e.lines]) for e in episodes]
    sources = {e.gloss_es_source for e in entries}
    print(f"{len(entries)} dictionary entries; Spanish from: " +
          ", ".join(f"{src} {sum(e.gloss_es_source == src for e in entries)}" for src in sorted(sources)))
    return entries, sentences, episodes


def main(argv: list[str] | None = None) -> int:
    args = argparse.ArgumentParser()
    args.add_argument("--course", type=Path, nargs="*", default=None, help="course files (default: all in content/course)")
    args.add_argument("--out", type=Path, required=True)
    args.add_argument("--voicevox", default="http://127.0.0.1:50021")
    args.add_argument("--no-audio", action="store_true")
    args.add_argument("--shard", default=None, help="k/n: only the audio of every n-th sentence and entry from k")
    args.add_argument("--audio-from", type=Path, default=None, help="directory that already has every audio file")
    args.add_argument("--reuse", type=Path, default=None, help="earlier bundle whose unchanged audio is copied")
    args.add_argument("--jmdict-eng", type=Path, help="jmdict-simplified English JSON")
    args.add_argument("--jmdict-spa", type=Path, help="jmdict-simplified Spanish JSON")
    args.add_argument("--episodes", type=Path, nargs="*", default=None, help="episode files (default: all in content/episodes)")
    args.add_argument("--dialogues", type=Path, nargs="*", default=None,
                      help="mini dialogue files (default: all in content/dialogues)")
    opts = args.parse_args(argv)

    sources = opts.course or course_files(COURSE)
    course = load_course(sources, load_frequency(COURSE / "tubelex-ja-top5000.tsv"))
    episodes, episode_problems, episode_speech = load_episodes(
        opts.episodes if opts.episodes is not None else episode_files(EPISODES), course.words)
    dialogues, dialogue_problems, dialogue_speech = load_episodes(
        opts.dialogues if opts.dialogues is not None else episode_files(DIALOGUES), course.words, dialogue=True)
    episodes += dialogues
    forms, form_problems = load_forms()
    token_lists = [s.tokens for s in course.sentences] + [line.tokens for e in episodes for line in e.lines]
    problems = (course.problems + check_sentences(course.words, course.sentences) + episode_problems + form_problems
                + dialogue_problems + missing_forms(token_lists, course.words, forms))
    if problems:
        print("\n".join(problems[:200]), file=sys.stderr)
        return 1
    speech = course.speech | episode_speech | dialogue_speech
    entries, sentences, episodes = dictionary(opts, course, episodes)
    sentences = with_voices(sentences)

    if opts.shard:
        k, n = (int(x) for x in opts.shard.split("/"))
        opts.out.mkdir(parents=True, exist_ok=True)
        lines = episode_lines(episodes)[k::n]
        made = synthesize(sentences[k::n], entries[k::n], speech, opts.out, opts.voicevox, opts.reuse, lines)
        print(f"shard {k}/{n}: {len(sentences[k::n])} sentences, {len(entries[k::n])} entries, "
              f"{len(lines)} episode lines, {made} synthesized")
        return 0

    from .voicevox import VOICES

    sentences = [replace(s, pitch=pitch_marks(speech.get(s.id, s.japanese))) for s in sentences]
    credits = list(TEXT_CREDITS) + ([JMDICT_CREDIT] if entries else [])
    version = f"{len(course.words)}-words-{date.today().isoformat()}"
    write_bundle(Bundle(words=course.words, sentences=sentences, entries=entries, credits=credits, version=version,
                        episodes=episodes, forms=forms, speech=speech), opts.out)
    if opts.no_audio:
        print(f"{len(course.words)} words, {len(sentences)} sentences, {len(entries)} entries, "
              f"{len(episodes)} episodes; text checks passed")
        return 0

    audio = opts.out / "audio"
    if opts.audio_from:
        names = [n for s in sentences for n in (s.audio, s.audio_slow)] + [entry_audio(e) for e in entries]
        names += [line.audio for line, _ in episode_lines(episodes)]
        for name in names:
            if (opts.audio_from / name).is_file():
                shutil.copyfile(opts.audio_from / name, audio / name)
    else:
        synthesize(sentences, entries, speech, audio, opts.voicevox, opts.reuse, episode_lines(episodes))
    voiced = [replace(e, audio=entry_audio(e)) for e in entries]

    used = sorted({s.voice for s in sentences}
                  | {VOICES[SPEAKER_VOICE[sp]][0] for _, sp in episode_lines(episodes)})
    credits += [Credit("Audio", "Generated with VOICEVOX (https://voicevox.hiroshiba.jp/)", AUDIO_TERMS)]
    credits += [Credit("Voice", f"VOICEVOX:{name}", AUDIO_TERMS) for name in used]
    write_bundle(Bundle(words=course.words, sentences=sentences, entries=voiced, credits=credits, version=version,
                        episodes=episodes, forms=forms, speech=speech), opts.out)

    problems = verify(opts.out, require_entries=bool(entries))
    if problems:
        print("\n".join(problems[:200]), file=sys.stderr)
        return 1
    print(f"{len(course.words)} words, {len(sentences)} sentences, {len(entries)} entries, {len(episodes)} episodes, "
          f"voices: {', '.join(used)}; verified")
    return 0


if __name__ == "__main__":
    sys.exit(main())

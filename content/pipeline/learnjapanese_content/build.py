"""Builds the content bundle from the course source: text, VOICEVOX audio, credits, then the verifier.

    python -m learnjapanese_content.build --out build/content --no-audio          # text checks only
    python -m learnjapanese_content.build --out build/content                     # all audio, then verify
    python -m learnjapanese_content.build --out build/audio --shard 2/8           # audio of one shard only
    python -m learnjapanese_content.build --out build/content --audio-from DIR    # assemble shards, verify

`--reuse DIR` copies the audio of sentences whose text is unchanged from an earlier bundle (the one in the
app) instead of synthesizing them again. Exits non-zero if the verifier finds any problem.
"""

from __future__ import annotations

import argparse
import hashlib
import shutil
import sqlite3
import sys
from datetime import date
from pathlib import Path

from .bundle import Bundle, BundleSentence, Credit, write_bundle
from .course import course_files, load_course
from .frequency import load_frequency
from .verifier import check_sentences, verify

COURSE = Path(__file__).resolve().parents[2] / "course"

TEXT_CREDITS = [
    Credit("Word frequencies", "TUBELEX-JA, Adam Nohejl (https://github.com/naist-nlp/tubelex)", "BSD-3-Clause"),
    Credit("Sentences and translations", "LearnJapanese contributors, written with AI help", "MIT"),
]
AUDIO_TERMS = "VOICEVOX terms and the character's terms (not MIT)"


def voice_index(sentence_id: str, voices: int) -> int:
    """A sentence keeps its voice however the course grows; every word is heard in more than one voice."""
    return int(hashlib.sha1(sentence_id.encode()).hexdigest(), 16) % voices


def reusable(previous: Path | None) -> dict[str, str]:
    """Sentence id -> Japanese text of an earlier bundle, whose audio can be copied when the text is unchanged."""
    if previous is None or not (previous / "content.db").is_file():
        return {}
    db = sqlite3.connect(previous / "content.db")
    try:
        return dict(db.execute("SELECT id, japanese FROM sentence"))
    finally:
        db.close()


def synthesize(sentences: list[BundleSentence], speech: dict[str, str], audio: Path, url: str, previous: Path | None) -> int:
    """Writes both audio files of every sentence into `audio`; returns how many were synthesized anew."""
    from .voicevox import VOICES, Engine, write_opus

    old = reusable(previous)
    engine = None
    voices = []
    made = 0
    for i, s in enumerate(sentences):
        names = [s.audio, s.audio_slow]
        if previous and old.get(s.id) == s.japanese and all((previous / "audio" / n).is_file() for n in names):
            for n in names:
                shutil.copyfile(previous / "audio" / n, audio / n)
            continue
        if engine is None:
            engine = Engine(url)
            voices = engine.voices()
        voice = voices[voice_index(s.id, len(VOICES))]
        write_opus(engine.wav(speech[s.id], voice, slow=False), audio / s.audio)
        write_opus(engine.wav(speech[s.id], voice, slow=True), audio / s.audio_slow)
        made += 1
        if made % 50 == 1:
            print(f"audio {i + 1}/{len(sentences)}", flush=True)
    return made


def main(argv: list[str] | None = None) -> int:
    args = argparse.ArgumentParser()
    args.add_argument("--course", type=Path, nargs="*", default=None, help="course files (default: all in content/course)")
    args.add_argument("--out", type=Path, required=True)
    args.add_argument("--voicevox", default="http://127.0.0.1:50021")
    args.add_argument("--no-audio", action="store_true")
    args.add_argument("--shard", default=None, help="k/n: only the audio of every n-th sentence from k")
    args.add_argument("--audio-from", type=Path, default=None, help="directory that already has every audio file")
    args.add_argument("--reuse", type=Path, default=None, help="earlier bundle whose unchanged audio is copied")
    opts = args.parse_args(argv)

    sources = opts.course or course_files(COURSE)
    course = load_course(sources, load_frequency(COURSE / "tubelex-ja-top5000.tsv"))
    problems = course.problems + check_sentences(course.words, course.sentences)
    if problems:
        print("\n".join(problems[:200]), file=sys.stderr)
        return 1

    if opts.shard:
        k, n = (int(x) for x in opts.shard.split("/"))
        opts.out.mkdir(parents=True, exist_ok=True)
        made = synthesize(course.sentences[k::n], course.speech, opts.out, opts.voicevox, opts.reuse)
        print(f"shard {k}/{n}: {len(course.sentences[k::n])} sentences, {made} synthesized")
        return 0

    from .voicevox import VOICES

    version = f"{len(course.words)}-words-{date.today().isoformat()}"
    write_bundle(Bundle(words=course.words, sentences=course.sentences, credits=list(TEXT_CREDITS), version=version), opts.out)
    if opts.no_audio:
        print(f"{len(course.words)} words, {len(course.sentences)} sentences; text checks passed")
        return 0

    audio = opts.out / "audio"
    if opts.audio_from:
        for s in course.sentences:
            for name in (s.audio, s.audio_slow):
                if (opts.audio_from / name).is_file():
                    shutil.copyfile(opts.audio_from / name, audio / name)
    else:
        synthesize(course.sentences, course.speech, audio, opts.voicevox, opts.reuse)

    used = sorted({VOICES[voice_index(s.id, len(VOICES))][0] for s in course.sentences})
    credits = list(TEXT_CREDITS)
    credits += [Credit("Audio", "Generated with VOICEVOX (https://voicevox.hiroshiba.jp/)", AUDIO_TERMS)]
    credits += [Credit("Voice", f"VOICEVOX:{name}", AUDIO_TERMS) for name in used]
    write_bundle(Bundle(words=course.words, sentences=course.sentences, credits=credits, version=version), opts.out)

    # Dictionary entries come in the next step of the pipeline (#10); until then tokens have none.
    problems = verify(opts.out, require_entries=False)
    if problems:
        print("\n".join(problems[:200]), file=sys.stderr)
        return 1
    print(f"{len(course.words)} words, {len(course.sentences)} sentences, voices: {', '.join(used)}; verified")
    return 0


if __name__ == "__main__":
    sys.exit(main())

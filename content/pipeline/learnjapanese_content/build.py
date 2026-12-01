"""Builds the content bundle from the course source: text, VOICEVOX audio, credits, then the verifier.

    python -m learnjapanese_content.build --out build/content            # needs a VOICEVOX engine
    python -m learnjapanese_content.build --out build/content --no-audio # text only, for checks

Dictionary entries need the latest jmdict-simplified files (--jmdict-eng, --jmdict-spa; see
content/README.md). Without them the bundle has no entries and the dictionary checks are skipped.

Exits non-zero if the verifier finds any problem, so a bad bundle never ships.
"""

from __future__ import annotations

import argparse
import sys
from dataclasses import replace
from datetime import date
from pathlib import Path

import yaml

from .bundle import Bundle, Credit, write_bundle
from .course import load_course
from .dictionary import JMDICT_CREDIT, Jmdict, course_entries
from .frequency import load_frequency
from .verifier import check_sentences, verify

COURSE = Path(__file__).resolve().parents[2] / "course"

TEXT_CREDITS = [
    Credit("Word frequencies", "TUBELEX-JA, Adam Nohejl (https://github.com/naist-nlp/tubelex)", "BSD-3-Clause"),
    Credit("Sentences and translations", "LearnJapanese contributors, written with AI help", "MIT"),
]


def main(argv: list[str] | None = None) -> int:
    args = argparse.ArgumentParser()
    args.add_argument("--course", type=Path, default=COURSE / "first-100.yaml")
    args.add_argument("--out", type=Path, required=True)
    args.add_argument("--voicevox", default="http://127.0.0.1:50021")
    args.add_argument("--no-audio", action="store_true")
    args.add_argument("--jmdict-eng", type=Path, help="jmdict-simplified English JSON")
    args.add_argument("--jmdict-spa", type=Path, help="jmdict-simplified Spanish JSON")
    opts = args.parse_args(argv)

    course = load_course(opts.course, load_frequency(COURSE / "tubelex-ja-top5000.tsv"))
    problems = course.problems + check_sentences(course.words, course.sentences)
    if problems:
        print("\n".join(problems), file=sys.stderr)
        return 1

    credits = list(TEXT_CREDITS)
    sentences, entries = course.sentences, []
    if opts.jmdict_eng:
        source = yaml.safe_load(opts.course.read_text(encoding="utf-8"))
        pins = {w["id"]: str(w["jmdict"]) for w in source["words"] if "jmdict" in w}
        entries, sentences = course_entries(Jmdict(opts.jmdict_eng, opts.jmdict_spa), course.words, course.sentences, pins)
        credits.append(JMDICT_CREDIT)
        sources = {e.gloss_es_source for e in entries}
        print(f"{len(entries)} dictionary entries; Spanish from: " +
              ", ".join(f"{src} {sum(e.gloss_es_source == src for e in entries)}" for src in sorted(sources)))
    bundle = Bundle(words=course.words, sentences=sentences, entries=entries, credits=credits,
                    version=f"{opts.course.stem}-{date.today().isoformat()}")
    write_bundle(bundle, opts.out)  # creates out/audio
    if opts.no_audio:
        print(f"{len(course.words)} words, {len(course.sentences)} sentences; text checks passed")
        return 0

    from .voicevox import Engine, write_opus

    engine = Engine(opts.voicevox)
    voices = engine.voices()
    used = set()
    for i, s in enumerate(course.sentences):
        voice = voices[i % len(voices)]  # every word is heard in more than one voice
        used.add(voice.name)
        text = course.speech[s.id]
        write_opus(engine.wav(text, voice, slow=False), opts.out / "audio" / s.audio)
        write_opus(engine.wav(text, voice, slow=True), opts.out / "audio" / s.audio_slow)
        if i % 25 == 0:
            print(f"audio {i + 1}/{len(course.sentences)}", flush=True)
    # Each dictionary entry said on its own, by one voice, from its reading (so は is said わ).
    voiced = []
    for n, e in enumerate(bundle.entries, start=1):
        audio = f"entry-{n:04d}.opus"
        write_opus(engine.wav(e.reading, voices[0], slow=False), opts.out / "audio" / audio)
        voiced.append(replace(e, audio=audio))

    audio_terms = "VOICEVOX terms and the character's terms (not MIT)"
    credits += [Credit("Audio", "Generated with VOICEVOX (https://voicevox.hiroshiba.jp/)", audio_terms)]
    credits += [Credit("Voice", f"VOICEVOX:{name}", audio_terms) for name in sorted(used)]
    write_bundle(Bundle(words=bundle.words, sentences=bundle.sentences, entries=voiced, credits=credits,
                        version=bundle.version), opts.out)

    problems = verify(opts.out, require_entries=bool(entries))
    if problems:
        print("\n".join(problems), file=sys.stderr)
        return 1
    print(f"{len(course.words)} words, {len(course.sentences)} sentences, voices: {', '.join(sorted(used))}; verified")
    return 0


if __name__ == "__main__":
    sys.exit(main())

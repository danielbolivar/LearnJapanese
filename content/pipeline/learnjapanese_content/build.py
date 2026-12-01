"""Builds the content bundle from the course source: text, VOICEVOX audio, credits, then the verifier.

    python -m learnjapanese_content.build --out build/content            # needs a VOICEVOX engine
    python -m learnjapanese_content.build --out build/content --no-audio # text only, for checks

Exits non-zero if the verifier finds any problem, so a bad bundle never ships.
"""

from __future__ import annotations

import argparse
import sys
from datetime import date
from pathlib import Path

from .bundle import Bundle, Credit, write_bundle
from .course import load_course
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
    opts = args.parse_args(argv)

    course = load_course(opts.course, load_frequency(COURSE / "tubelex-ja-top5000.tsv"))
    problems = course.problems + check_sentences(course.words, course.sentences)
    if problems:
        print("\n".join(problems), file=sys.stderr)
        return 1

    credits = list(TEXT_CREDITS)
    bundle = Bundle(words=course.words, sentences=course.sentences, credits=credits,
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

    audio_terms = "VOICEVOX terms and the character's terms (not MIT)"
    credits += [Credit("Audio", "Generated with VOICEVOX (https://voicevox.hiroshiba.jp/)", audio_terms)]
    credits += [Credit("Voice", f"VOICEVOX:{name}", audio_terms) for name in sorted(used)]
    write_bundle(Bundle(words=bundle.words, sentences=bundle.sentences, credits=credits, version=bundle.version), opts.out)

    # Dictionary entries come in the next step of the pipeline (#10); until then tokens have none.
    problems = verify(opts.out, require_entries=False)
    if problems:
        print("\n".join(problems), file=sys.stderr)
        return 1
    print(f"{len(course.words)} words, {len(course.sentences)} sentences, voices: {', '.join(sorted(used))}; verified")
    return 0


if __name__ == "__main__":
    sys.exit(main())

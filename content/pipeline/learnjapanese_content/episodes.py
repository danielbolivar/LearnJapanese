"""Podcast episodes: short stories and dialogues made only of course words, one audio clip per line.

Sources live in content/episodes/*.yaml:

    id: ep01
    title: {en: "Coffee in the morning", es: "Café por la mañana"}
    lines:
      - {speaker: A, ja: おはよう。, en: "Good morning.", es: "Buenos días."}

Speakers are A and B (the two voices of a dialogue) and N (a narrator).

Each episode also has listening questions, shown before it plays and answered after it, each with three options,
the right one first:

    questions:
      - en: "Who is the present for?"
        es: "¿Para quién es el regalo?"
        options:
          - {en: "Yamada", es: "Yamada"}
          - {en: "Tanaka", es: "Tanaka"}
          - {en: "The shop clerk", es: "El dependiente"}

Mini dialogues live in content/dialogues/*.yaml in the same shape, with speakers A and B only and no questions: the
learner says the B lines out loud (everyday phrases to speak, not only hear).
"""

from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path

import yaml

from .bundle import BundleSentence, BundleToken, BundleWord
from .course import is_unteachable, tokenize
from .readings import voice_readings

SPEAKERS = ("A", "B", "N")
DIALOGUE_SPEAKERS = ("A", "B")
QUESTIONS_PER_EPISODE = 2
OPTIONS_PER_QUESTION = 3


@dataclass(frozen=True)
class EpisodeQuestion:
    en: str
    es: str
    # (en, es) pairs; the first is the right answer.
    options: list[tuple[str, str]]


@dataclass(frozen=True)
class BundleEpisode:
    id: str
    title_en: str
    title_es: str
    # Each line is stored like a sentence (tokens, translations, audio); it has no slow version.
    lines: list[BundleSentence]
    speakers: list[str]
    questions: list[EpisodeQuestion] = field(default_factory=list)
    # A mini dialogue: the learner says the B lines.
    dialogue: bool = False


def episode_files(episodes_dir: Path) -> list[Path]:
    return sorted(episodes_dir.glob("*.yaml"))


def load_episodes(paths: list[Path], words: list[BundleWord], dialogue: bool = False
                  ) -> tuple[list[BundleEpisode], list[str], dict[str, str]]:
    """Episodes (or mini dialogues) ordered easiest first (by the path position where 95% of their words are
    taught), the problems found, and line id -> text for the voice."""
    index = {w.id: w.path_index for w in words}
    episodes: list[tuple[int, BundleEpisode]] = []
    problems: list[str] = []
    speech: dict[str, str] = {}
    for path in paths:
        data = yaml.safe_load(path.read_text(encoding="utf-8")) or {}
        eid = str(data.get("id") or path.stem)
        title = data.get("title") or {}
        lines, speakers, positions = [], [], []
        for n, line in enumerate(data.get("lines") or [], start=1):
            lid = f"{eid}-{n:02d}"
            speaker = line.get("speaker")
            allowed = DIALOGUE_SPEAKERS if dialogue else SPEAKERS
            if speaker not in allowed:
                problems.append(f"{lid}: speaker must be one of {', '.join(allowed)}")
            morphemes = tokenize(line["ja"])
            if "tts" in line:
                speech[lid], said = line["tts"], [m.reading for m in morphemes]
            else:
                speech[lid], said, _ = voice_readings(morphemes)
            tokens = []
            for m, reading in zip(morphemes, said):
                word_id = None
                if not is_unteachable(m):
                    if m.lemma in index:
                        word_id = m.lemma
                        positions.append(index[m.lemma])
                    else:
                        problems.append(f"{lid}: {m.surface} ({m.lemma}, {m.pos}) is not a course word")
                tokens.append(BundleToken(m.surface, reading, word_id))
            lines.append(BundleSentence(
                id=lid, slot=0, japanese=line["ja"], translation_en=str(line.get("en", "")),
                translation_es=str(line.get("es", "")), tokens=tokens, audio=f"{lid}.opus", audio_slow="",
            ))
            speakers.append(speaker or "N")
        questions = []
        for q in data.get("questions") or []:
            options = [(str(o.get("en", "")), str(o.get("es", ""))) for o in q.get("options") or []]
            questions.append(EpisodeQuestion(str(q.get("en", "")), str(q.get("es", "")), options))
            if not (q.get("en") and q.get("es")) or len(options) != OPTIONS_PER_QUESTION or not all(a and b for a, b in options):
                problems.append(f"{eid}: each question needs en, es and {OPTIONS_PER_QUESTION} options in both languages")
        if dialogue:
            if questions:
                problems.append(f"{eid}: a mini dialogue has no listening questions")
            if "B" not in speakers:
                problems.append(f"{eid}: a mini dialogue needs B lines for the learner to say")
        elif len(questions) != QUESTIONS_PER_EPISODE:
            problems.append(f"{eid}: needs {QUESTIONS_PER_EPISODE} listening questions, has {len(questions)}")
        positions.sort()
        unlock = positions[max(0, int(len(positions) * 0.95) - 1)] if positions else 0
        episodes.append((unlock, BundleEpisode(eid, str(title.get("en", "")), str(title.get("es", "")), lines, speakers,
                                               questions, dialogue)))
    episodes.sort(key=lambda pair: pair[0])
    return [e for _, e in episodes], problems, speech

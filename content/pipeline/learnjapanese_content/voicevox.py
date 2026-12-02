"""Sentence audio from a VOICEVOX engine running at build time (only in GitHub Actions; ADR 0003).

Follows the audio rules in docs/plan.md: learner pace, silence around every sentence, a slow
version with a pause after every word group, mono Opus 24 kbps 48 kHz.
"""

from __future__ import annotations

import json
import subprocess
import tempfile
import urllib.parse
import urllib.request
from dataclasses import dataclass
from pathlib import Path

PACE = 0.8
SLOW_PACE = 0.7
EDGE_SILENCE_S = 0.3
GROUP_SILENCE_S = 0.4
RATE = 48000
# Speech stays clear at 24 kbps; 2,000 words make about 12,000 files, so size matters.
BITRATE = "16k"

# Natural adult voices whose terms allow a free app with a credit (research, section 3).
VOICES = [("四国めたん", "ノーマル"), ("玄野武宏", "ノーマル"), ("九州そら", "ノーマル"),
          ("冥鳴ひまり", "ノーマル"), ("白上虎太郎", "ふつう")]
# The voices before more were added (#64): bundles without a sentence voice column used these.
LEGACY_VOICES = VOICES[:3]


@dataclass(frozen=True)
class Voice:
    name: str      # the character, as the credit names it: VOICEVOX:<name>
    style_id: int


class Engine:
    def __init__(self, url: str = "http://127.0.0.1:50021"):
        self.url = url.rstrip("/")

    def _request(self, path: str, params: dict, body: dict | None = None) -> bytes:
        url = f"{self.url}{path}?{urllib.parse.urlencode(params)}"
        data = json.dumps(body).encode() if body is not None else b""
        req = urllib.request.Request(url, data=data if path != "/speakers" else None,
                                     headers={"Content-Type": "application/json"},
                                     method="GET" if path == "/speakers" else "POST")
        with urllib.request.urlopen(req, timeout=120) as response:
            return response.read()

    def voices(self, wanted=VOICES) -> list[Voice]:
        speakers = json.loads(self._request("/speakers", {}))
        out = []
        for name, style in wanted:
            match = [s["id"] for sp in speakers if sp["name"] == name for s in sp["styles"] if s["name"] == style]
            if not match:
                raise LookupError(f"VOICEVOX voice {name} ({style}) not found")
            out.append(Voice(name, match[0]))
        return out

    def wav(self, text: str, voice: Voice, slow: bool) -> bytes:
        query = json.loads(self._request("/audio_query", {"text": text, "speaker": voice.style_id}))
        query.update(
            speedScale=SLOW_PACE if slow else PACE,
            prePhonemeLength=EDGE_SILENCE_S,
            postPhonemeLength=EDGE_SILENCE_S,
            outputSamplingRate=RATE,
            outputStereo=False,
        )
        if slow:
            # VOICEVOX accent phrases are word groups: a word plus its particles and endings.
            for phrase in query["accent_phrases"][:-1]:
                phrase["pause_mora"] = {"text": "、", "consonant": None, "consonant_length": None,
                                        "vowel": "pau", "vowel_length": GROUP_SILENCE_S * SLOW_PACE, "pitch": 0.0}
        return self._request("/synthesis", {"speaker": voice.style_id}, query)


def write_opus(wav: bytes, target: Path) -> None:
    with tempfile.NamedTemporaryFile(suffix=".wav") as tmp:
        tmp.write(wav)
        tmp.flush()
        subprocess.run(
            ["ffmpeg", "-loglevel", "error", "-y", "-i", tmp.name,
             "-ac", "1", "-ar", str(RATE), "-c:a", "libopus", "-b:a", BITRATE, str(target)],
            check=True,
        )

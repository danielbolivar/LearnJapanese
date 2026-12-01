# Content

The app reads a read-only **content bundle** from `app/src/main/assets/content/`:
`content.db` (SQLite, schema in `fixture/build_fixture.py`) plus two mono Opus files per sentence in `audio/` (learner pace, and a slow word-by-word version; see "Audio rules" in `docs/plan.md`).

For now the bundle is a tiny hand-made fixture (`fixture/fixture.json`, 10 words). Rebuild it with:

```sh
pip install pyopenjtalk numpy   # needs ffmpeg with libopus
python content/fixture/build_fixture.py
```

The real build-time pipeline (open data + AI, Sudachi, VOICEVOX, verifier) will replace the fixture; see ADR 0003.

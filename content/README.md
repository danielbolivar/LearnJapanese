# Content

The app reads a read-only **content bundle** from `app/src/main/assets/content/`:
`content.db` (SQLite, schema in `fixture/build_fixture.py`) plus two mono Opus files per sentence in `audio/` (learner pace, and a slow word-by-word version; see "Audio rules" in `docs/plan.md`).

For now the bundle is a tiny hand-made fixture (`fixture/fixture.json`, 10 words). Rebuild it with:

```sh
pip install pyopenjtalk numpy   # needs ffmpeg with libopus
python content/fixture/build_fixture.py
```

The real build-time pipeline (open data + AI, Sudachi, VOICEVOX, verifier) will replace the fixture; see ADR 0003.

## Dictionary

Every token that is not punctuation points to a dictionary `entry` in the bundle (headword, reading, English and Spanish glosses, and the word said alone). `content/pipeline/learnjapanese_content/dictionary.py` builds entries from JMdict in the [jmdict-simplified](https://github.com/scriptin/jmdict-simplified/releases) JSON format: `jmdict-eng-*.json` for English and `jmdict-spa-*.json` for Spanish. Where JMdict has no Spanish gloss, the pipeline translates the English gloss with AI at build time and marks the entry `gloss_es_source = 'ai'`.

- **Refresh on every build.** jmdict-simplified releases weekly. The EDRDG license requires regular updating from the latest data, so every content build downloads the latest release first. Never reuse an old copy.
- **Attribution.** JMdict is CC BY-SA 4.0 (EDRDG). Bundles with JMdict entries must carry `dictionary.JMDICT_CREDIT`, and the verifier rejects them otherwise. The app must show this credit, with the license and a link to https://www.edrdg.org/wiki/index.php/JMdict-EDICT_Dictionary_Project, on a Sources screen reached from Settings. A launch screen does not count.
- The dictionary part of the bundle, including AI-filled Spanish glosses, is released under CC BY-SA 4.0 (share-alike). See section 5 of `docs/research/v1-content-and-speech-sources.md`.

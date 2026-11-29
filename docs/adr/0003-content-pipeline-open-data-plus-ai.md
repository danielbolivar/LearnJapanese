# Content pipeline: open data first, AI to fill the gaps

Content comes from a build-time pipeline that combines open data with AI generation, aiming for the best quality possible:

- **Sentences**: human-written sentences from open corpora (e.g. Tatoeba) first; AI-generated sentences only where a word lacks good i+1 examples.
- **Podcast stories and dialogues**: AI-generated, constrained to known words plus a few new ones.
- **Verification**: every sentence passes a local Japanese morphological analyzer (e.g. Sudachi) that confirms its unknown-word count against the frequency list; AI review for naturalness and translation quality; the owner spot-checks a random sample.
- **Audio**: real recordings by native speakers when an openly licensed one exists; otherwise a high-quality local TTS (e.g. VOICEVOX) with several voices, credited as its licenses require.

We considered AI-only generation (natural-sounding but error-prone and repetitive) and open-data-only (natural but with gaps for many words and no stories). Combining them costs a more complex pipeline, which runs only at build time.

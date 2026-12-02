# LearnJapanese

Open source (MIT) Android app for understanding spoken Japanese: audio first, frequency-ordered vocabulary, i+1 sentences, invisible spaced repetition and a podcast mode. See `README.md`.

## How we work

- Everything in the repo is in English: code, docs, ADRs, glossary, commits. The app itself ships in Spanish and English.
- The project owner chats in Spanish; answer him in Spanish.
- Fully local at runtime: no server, no accounts, no external AI models or APIs. AI is fine at build time to produce content (ADR 0002, 0003).
- APKs are built and published by GitHub Actions (free for this public repo); never require the owner's computer for builds.
- The UI must be dead simple and predictable (Material 3 Expressive). When in doubt, remove rather than add.
- Every learning rule (lesson size, reviews, exercises, mistakes, known words) must be backed by the literature: check it against, and update, the table "Every lesson rule against the literature" in `docs/research/practice-and-repetition.md`. Say honestly where a number is a design choice.
- Use the vocabulary in `GLOSSARY.md` and respect the decisions in `docs/adr/`.
- Before a big change, align with `/grill-with-docs`.

## Agent skills

### Issue tracker

Issues live in GitHub Issues for `danielbolivar/LearnJapanese`. See `docs/agents/issue-tracker.md`.

### Triage labels

Default labels: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.

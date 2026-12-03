# LearnJapanese v1 plan

This is the long plan for getting from today's walking skeleton to v1.0. It says **what** we build, in **what order**, and **why**, so every change has a clear place in the whole. The spec is [`docs/spec/v1.md`](spec/v1.md) (issue #1); the tickets are its sub-issues (#2 to #17). Decisions live in [`docs/adr/`](adr) and words in [`GLOSSARY.md`](../GLOSSARY.md).

## Where we are going

v1.0 is the app described in the spec: I open it, tap **Continue**, and listen to short i+1 sentences that teach the ~2,000 most frequent words of spoken Japanese. Reviews come back invisibly, my streak survives a few bad days, I can see how much everyday Japanese I already understand, I can repeat sentences out loud, and when I'm ready I listen to short podcast episodes. Everything is local, free and in Spanish or English.

The one test that matters for every milestone: **does listening to it make me understand more Japanese, and do I want to open it again tomorrow?**

## How we work

- **Milestones, not a ticket list.** Each milestone below has one goal the owner can feel on his phone. We finish a milestone before starting the next, except for work that runs in the background (research, content generation).
- **Every milestone ends with an APK the owner installs and tries.** Feedback from that try is the input to the next milestone, and can reorder the plan.
- **One pull request per ticket**, small enough to review. Each PR builds an APK on GitHub Actions; nothing runs on the owner's computer. Each merge to `main` becomes a release that reaches the owner's phone by itself (ADR 0005).
- **Engine first, test-first.** Learning rules are written in the pure-Kotlin engine with tests (`/tdd`); screens stay thin.
- **Design before code** for every new screen: run it through the design skills (critique, accessibility, UX copy) first.
- **This file is kept up to date.** When a ticket merges, its row in the status table changes, and when feedback changes priorities, the plan changes here first.

## Milestones

### M0. Foundations (done)

**Goal:** prove the whole path works end to end.
**Built:** learning engine module with tests, hand-made 10-word content bundle with audio, Compose app (Home, Lesson, Lesson done), on-device answer log, APK built by GitHub Actions (#4). Research on frequency list, audio, VOICEVOX, speech recognition and dictionary (#2, [`docs/research/v1-content-and-speech-sources.md`](research/v1-content-and-speech-sources.md)).
**What we learned from trying it:** the sentences sound glued together and too fast to understand. A listening app lives or dies by its audio, so audio clarity moves to the front.

### M1. Listening that feels good

**Goal:** a sentence I hear is clear enough that a beginner can catch each word, and I can always slow it down.
**Why first:** every later feature is built on hearing sentences. If listening is unpleasant, nothing else matters.
**Build:**
1. **Clear audio** (part of #13, brought forward): natural sentences at a learner pace (slower than native speed), short silence before and after each sentence, and a **Slow** button that plays the sentence word group by word group with pauses in between. Audio rules are written down below so the real pipeline follows them too.
2. **Automatic updates** (#5, extended by the owner's request; ADR 0005): every merge to `main` publishes a signed APK on GitHub Releases, and the installed app downloads and installs new versions by itself when the learner leaves it. No more installing APKs by hand. Needs the owner to add the signing key to the repository secrets once, and to install the first signed release by hand.
3. **Home and Lesson design pass** (#3): a quick prototype of both screens reviewed with the design skills, then applied to the real screens: what the screen shows while listening, how reveal feels, big touch targets, progress through the lesson.

**Done when:** the owner listens to a lesson and says he can follow it, and new versions reach his phone without him installing anything.

### M2. Real content for the first 100 words

**Goal:** lessons use real, natural sentences for the 100 most frequent spoken words, with good voices.
**Why now:** the fixture only has 10 words. Real content shows whether i+1 sentences work in practice, before we build features on top.
**Build:**
1. **Content pipeline and verifier** (#6): TUBELEX-JA frequency list, Tatoeba sentences plus AI-written ones where a word lacks good examples, Sudachi tokenization, path slots, and the verifier that rejects anything that isn't i+1 or lacks translation or audio. Word groups for the Slow button come from Sudachi's parts of speech.
2. **Voices** (#13): VOICEVOX with 2 to 3 of the voices cleared by the research, male and female, at the learner pace from M1; openly licensed native recordings when they exist.
3. A random sample of sentences exported for the owner to spot-check.

**Done when:** the first 100 words can be learned entirely in the app, and the spot-check finds no bad sentences.

### M3. The app remembers me

**Goal:** coming back each day feels like progress, not repetition.
**Build:**
1. **Invisible spaced repetition and known words** (#7): FSRS per word, reviews mixed into lessons as normal sentences, failed words come back sooner, the known-word rule, and a real end-of-lesson screen.
2. **Streaks with automatic freezes** (#8): streak on Home and at the end of a lesson, up to 3 frozen days.
3. **Coverage, progress and path** (#9): "you understand X% of everyday Japanese" on Home, tap for progress and the path, nothing locked.

**Done when:** after a week of daily use, Home shows a streak, known words and coverage that match what the owner feels he knows.

### M4. Understand every word

**Goal:** no word in a sentence is a mystery, and nobody starts from a level that's too easy.
**Build:**
1. **Dictionary** (#10): tap any word after reveal for reading, meaning, whether I know it, and its audio. JMdict with Spanish glosses where they exist.
2. **Placement test** (#12): about 2 minutes of audio that picks where I start on the path.

### M5. Speak

**Goal:** repeating sentences out loud is part of every lesson, never a gate.
**Build:**
1. A small **diagnostic build** first, to check that the owner's Poco F7 Ultra recognizes Japanese offline (the main risk found by the research). If it doesn't, pick the fallback (Vosk small-ja or ML Kit) before building the feature.
2. **Repeat out loud** (#11): mic button, on-device recognition, a close/not-close verdict, 2 to 3 sentences to repeat at the end of each lesson, and "I can't speak now".

### M6. The full course

**Goal:** the whole frequency list, and longer listening.
**Build:**
1. **Full content: 2,000 words** (#14): every word with sentences, translations, audio, credits and licenses screen.
2. **Podcast mode** (#15): short episodes that unlock with coverage, play with the screen off, controls on the lock screen, transcript, and count for the streak.

### M7. Daily habit and safety, then v1.0

**Build:**
1. **Daily reminder** (#16): one gentle notification at a chosen time, only if today isn't done.
2. **Backup, export/import and settings** (#17): Android auto backup, export and import, app language.
3. Release **v1.0** on GitHub Releases (after M8).

### M8. Practice that makes words stick

**Goal:** a word I learn comes back often enough, and in enough ways, that I can understand it *and* recall it, not only recognize it once.
**Why now:** the owner's feedback after M3-M5: one self-graded hearing per day doesn't feel like enough repetition to learn a word. The research ([`docs/research/practice-and-repetition.md`](research/practice-and-repetition.md)) agrees: retrieval beats re-listening, self-grades are overconfident, a word needs ~10 spaced encounters, and production needs its own practice.
**When:** right after the open M4-M5 work and before podcast mode (#15). It runs alongside the 2,000-word content of M6 (#14, #38): exercises are built from the same sentences, so they need no new content.
**Build** (parent #40):
1. **Exercises in the engine** (#41): exercise kinds with an objectively right answer and one target word, results logged with answers and fed to FSRS, distractors, known-word rule also needs one productive recall.
2. **Meaning check replaces "Understood"** (#48): after hearing a sentence the learner picks its meaning from 3 translations before the reveal; the self-grade buttons go away (the owner's decision: the app takes full control of learning).
3. **Lesson mix** (#42): due reviews become exercises picked by memory strength, each new word comes back once in the same lesson, kinds and words interleaved, aiming at ~85% right.
4. **Design pass** (#43) for all exercise screens and the right/wrong feedback, in Línea Clásica.
5. **Meaning pick and Fill the gap by ear** (#44): recognition by ear.
6. **Build it** (#45): translate into Japanese with word tiles.
7. **Say it** (#46): say the Japanese sentence from its meaning, scored on-device.

**Done when:** after a week of daily use, the owner says words feel learned, and about 85% of exercises are answered right.

### M9. Next features from the literature (picked by the owner; built)

**Goal:** pick the next features by how much they help the learner understand and speak, and how much more comfortable they make daily use, each backed by papers.
**Why now:** M8 is done and the owner asked for a wider literature review and new feature ideas. The review ([`docs/research/features-from-the-literature.md`](research/features-from-the-literature.md)) covers listening and speech perception, speaking, reading and kanji, motivation and habit, learning-app design and studies of real language apps (~75 new sources).
**The owner's pick (2026-12-02):** build everything on the list except "Hear the difference" (length drills), in this order. The native-speed ladder stops at natural speed: it must never get so fast that sentences stop being understandable.
1. **Many voices** (#64): each re-encounter of a word prefers a sentence in a different voice than last time; two more voices (冥鳴ひまり, 白上虎太郎), so sentences rotate among five.
2. **Native-speed ladder**: sentences of strong words play closer to natural speed, capped at natural speed.
3. **Welcome back**: after missed days, a short lesson and a capped review pile.
4. **Habit plan**: the reminder asks "when and after what?" and uses that anchor.
5. **Auto-tune to ~85%** (from M8).
6. **Pitch lines** over the revealed sentence.
7. **Podcast with a purpose**: questions before, a check after, a second listen, unknown words taught first.
8. **Evening mini-review**.
9. **Listening check-in** every 2 weeks.
10. ~~**Hands-free mode**~~: built, then removed at the owner's ask (2026-12-02): it would not be used.
11. **Phrases and mini-dialogues**.
12. **Kana, then kanji** reading track.

Not building: "Hear the difference" (the owner's decision).

## Audio rules

These apply to the fixture now and to the real content pipeline later.

- **Pace:** sentences are synthesized slower than native speed (about 0.8x for TTS). Native recordings are kept as they are; the Slow button covers them.
- **Silence:** about 0.3 s of silence before and after every sentence, so playback never clips the first sound and sentences don't run into each other.
- **Slow version:** every sentence also ships a slow version: word groups (a content word plus the particles and endings attached to it) at about 0.7x, separated by about 0.4 s of silence. It helps hear where one word ends and the next begins.
- **Format:** mono Opus, 16 kbps, 48 kHz (32 kbps for the first 100 words, made before the course grew). About 10 KB per sentence with its slow version, so 2000 words stay near 60 MB. If the APK grows past that, move audio to a separate download.
- **Voices:** 2 to 3 voices, male and female, only with licenses cleared by the research (M2).

## Status

| Ticket | What | Milestone | State |
|---|---|---|---|
| #2 | Research | M0 | Done |
| #4 | Walking skeleton | M0 | Done |
| #13 | Clear audio and Slow button (first part) | M1 | Done (Slow also plays at 0.75x) |
| #5 | Signed releases on every merge and automatic in-app updates | M1 | Done (first signed release v0.1.3; checks on every return to the app) |
| #3 | Home and Lesson design pass | M1 | In review: Línea Clásica layout, 5 palettes with light and dark |
| #6 | Content pipeline and verifier (100 words) | M2 | Done: 100 words, 299 sentences (content/course/first-100.yaml) |
| #13 | Voices (rest) | M2 | Done: VOICEVOX 四国めたん, 玄野武宏, 九州そら, built in Actions |
| #7 | Spaced repetition and known words | M3 | Done: FSRS-5 per word, reviews first in lessons, known-word rule, end-of-lesson screen with Keep going |
| #8 | Streaks | M3 | Done |
| #9 | Coverage, progress and path | M3 | Done: coverage on Home, Progress screen with known words, streak history and the path (any stop can be started) |
| #10 | Dictionary | M4 | Done: tap a revealed word for reading, meaning, known status and its own audio; JMdict entries (latest release on every content build) for the first 100 words |
| #12 | Placement test | M4 | Done: binary search over the path on first launch, placed words come back as reviews |
| #11 | Repeat out loud | M5 | Done: on-device ja-JP recognition confirmed on the owner's Poco F7 Ultra (after a one-time download); Repeat ends every lesson. Waiting on the owner's first try of the Repeat screen |
| #14 | Full content: 2,000 words | M6 | Done: 1956 words (44 skipped with reasons), 5867 sentences with voices, sharded audio build, Sources and licenses page. APK ~75 MB: move audio to a separate download if it grows |
| #15 | Podcast mode | M6 | Done (v0.1.27): 12 episodes (unlock from ~170 to ~1900 path words), Media3 background playback, transcript with furigana and translation, finishing one counts for the streak. Unlock counts words the learner has met (heard or placed), not the strict known-word rule, so episodes open while their words are still fresh |
| #54 | Missing frequent words | M6 | Done: numbers, counters, weekdays, everyday and grammar words placed early on the path with `after:`, plus frequency ranks to ~2660: 2570 words, 7715 sentences. Audio packs follow in #56 |
| #56 | Audio packs | M6 | Done (v0.1.31, APK 21 MB): the first 300 path words' audio stays in the APK, the rest (8 packs, ~92 MB) downloads once from the `audio-packs` prerelease; updates only fetch changed packs (ADR 0006) |
| #16 | Daily reminder | M7 | Done: off by default, set in Settings; "today done" = any answer today until #8 lands |
| #17 | Backup, export/import and settings | M7 | Done: settings page, app language, auto backup rules, export/import file (credits screen comes with #14) |
| #40 | Practice that makes words stick (parent) | M8 | Done (PRs #47, #49, #50); waiting on the owner's week of use. Next: tune toward ~85% right from real answers |
| #41 | Exercises in the engine | M8 | Done: kinds, distractors, results feed FSRS, learner.db v3, progress file v3 |
| #48 | Meaning check replaces "Understood" | M8 | Done: pick the meaning from 3 translations (or "I don't know") before the reveal |
| #42 | Lesson mix with exercises and in-lesson checks | M8 | Done: reviews become exercises by memory strength, each new word checked 3 items later; ~85% tuning still to do |
| #43 | Exercise screens design pass | M8 | Done: canvas round 7, approved by the owner (asked for plausible options, now an engine rule) |
| #44 | Meaning pick and Fill the gap by ear | M8 | Done |
| #45 | Build it | M8 | Done: tiles with plausible extra tiles; the sentence plays only after answering |
| #60 | Mistakes review | M8 | Done: Home offers "Review your mistakes" when words went wrong in the last 14 days; each is relived in its sentence, then retrieved again in another one, with the answer shown after each (Butler & Roediger 2008, Pashler et al. 2005, Nakata 2017 in the research doc) |
| #61 | Mistakes inside lessons, shorter lessons | M8 | Done: the owner's feedback after trying #60: no separate button; every lesson opens by reliving up to 2 recent mistakes and ends by retrieving them again in another sentence. Lessons are shorter: at most 4 new words (was 8), 5 reviews (was 10), 10 sentences before checks (was 15) |
| #46 | Say it | M8 | Done: scored on-device like Repeat; "I can't speak now" turns Say it into Build it; known words now need one production |
| — | Conjugated form in the dictionary | M8 | Done: tapping any piece of a conjugated verb or adjective shows the whole word as it appears (見ました), its dictionary form (見る) and what each ending adds (polite, past), worked out on the device from the sentence's tokens |
| — | Meaning of the form, and readings that match the voice | M8 | Done: the sheet says what the whole form means there (見ました: vi, miré; 2400 forms in content/course/conjugated-forms.tsv, the build fails on a missing one) and "Aquí se lee" when a word's reading differs from its entry. Furigana now come from the voice's own analyzer (OpenJTalk); words it misreads are spoken from kana (この人, 日本, 何です). See docs/research/conjugated-forms-and-readings.md |
| — | Features from the literature | M9 | Picked by the owner: all but "Hear the difference"; building in the order above |
| #64 | Many voices | M9 | Done: reviews and checks prefer another voice; 5 voices (audio rebuilt once) |
| — | Grammar notes before new grammar | M9 | Done: the owner's feedback (guessing more than learning): the first sentence that uses a particle, the copula or a verb ending the learner hasn't read about opens with a short note on how it works and what it changes in the sentence (at most 2 per note, 3 notes per lesson, each shown once, rereadable from the dictionary sheet). Backed by explicit-instruction meta-analyses, input processing and pre-training; see docs/research/grammar-notes.md |
| #65 | The rest of M9 | M9 | Done: native-speed ladder (1.1x/1.2x, capped below natural speed at the owner's ask), welcome back, habit plan, auto-tune to ~85%, podcast questions, evening review, listening check-in, 8 mini dialogues, reading practice (kana, then kanji), pitch lines. The Podcast page is now "More practice" |

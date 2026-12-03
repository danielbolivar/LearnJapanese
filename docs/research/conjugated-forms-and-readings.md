# Conjugated forms in the dictionary, and readings that match the voice

Why the dictionary sheet shows a conjugated word the way it does, and why furigana come from the voice's own
reading. Written for the change that added "Aquí significa" (meaning of the whole form) and voice-matched
readings, after the owner found both gaps in daily use (December 2026).

## What the literature says

- **Learners skip grammatical endings when a word already carries the meaning.** VanPatten's Lexical
  Preference Principle: learners process content words before grammatical forms that express the same meaning
  (VanPatten 2004, *Processing Instruction: Theory, Research, and Commentary*, Erlbaum). N. Ellis (2006,
  "Selective attention and transfer phenomena in L2 acquisition", *Applied Linguistics* 27(2)) explains it as
  learned attention: low-salience inflections are overshadowed by more salient cues. So a gloss that only
  names the root (見る "ver") lets the learner keep ignoring まし+た.
- **What helps is a form-meaning connection the learner notices.** Noticing (Schmidt 1990, *Applied
  Linguistics* 11(2)) and Processing Instruction both say the ending has to be tied to the meaning it adds.
  Showing 見ました next to "vi, miré" and the chips *cortés · pasado* makes the ending carry meaning instead of
  leaving it as noise.
- **Glosses at the point of need beat looking words up.** Marginal glosses gave more incidental vocabulary
  learning than dictionary use or no glosses (Hulstijn, Hollander and Greidanus 1996, *Modern Language
  Journal* 80(3)); a meta-analysis of computer glosses found medium-to-large effects on comprehension and
  vocabulary (Abraham 2008, *Computer Assisted Language Learning* 21(3)). A gloss of the word *as used in the
  sentence* also avoids the wrong-sense guesses that dictionary forms invite.

## What the app does

1. Tapping any piece of a conjugated verb or adjective shows the whole form (見ました), what it means there
   ("vi, miré"), its dictionary form (見る) and one chip per ending (cortés, pasado). The entry of the tapped
   piece stays below. Meanings live in `content/course/conjugated-forms.tsv`, written at build time (AI is
   fine at build time, ADR 0002/0003); the content build fails when a form in the course has none.
2. Furigana are what the voice says. VOICEVOX reads text with OpenJTalk, so the pipeline takes each token's
   reading from pyopenjtalk on the exact text the voice gets. Where OpenJTalk misreads (この人 as じん,
   日本 as にっぽん, 何です as なにです, 何泊 as なんはく), the voice is given that word in kana, so audio
   and furigana agree on the right reading (`content/pipeline/learnjapanese_content/readings.py`). The
   dictionary sheet adds "Aquí se lee" when a word's reading in the sentence differs from its entry
   (人 → じん in 日本人). Hearing one reading while reading another would teach the wrong form-sound link, the
   opposite of what audio-first learning needs.

## Follow-up: the lesson card and a short lesson on endings (December 2026)

The owner still saw the root in lessons: the card under a revealed sentence and the Meaning pick named the
dictionary form (見る · ver) when the sentence said 見ました. Now:

3. The lesson card shows the word as heard (見ました: みました · vi, miré). A Meaning pick on a conjugated word
   says "Oíste みました, que viene de みる" before asking what みる means, since FSRS still tracks the word.
4. A "Cómo se forma" card after the reveal teaches the form: one line on how Japanese verbs and adjectives
   work (endings change the meaning; the person doesn't), the dictionary form and its meaning, one line per
   ending on what it changes, and the result. This is brief explicit instruction inside a meaning-focused
   task: explicit instruction beats implicit exposure on average (Norris & Ortega 2000, *Language Learning*
   50(3); Spada & Tomita 2010, *Language Learning* 60(2)), and focus on form keeps it inside communication
   (Long 1991). The rows are in the table in `practice-and-repetition.md`.
5. Tapping an ending (まし) now says what the verb means under "viene de", not what the ending's own entry says.

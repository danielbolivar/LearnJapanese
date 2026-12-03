# Research: practice, repetition and exercise types

**Question.** Lessons today are i+1 sentences the learner hears, reveals and grades as "Understood" or "Didn't understand"; FSRS brings words back invisibly. The owner feels it doesn't repeat enough to really learn a word, and asks for richer practice: filling in missing words, translating from Spanish or English into Japanese, and more. What does the research on memory and second language acquisition (SLA) say about how much repetition a word needs, which kinds of practice work best, and how to combine them with a listening-first app?

**Short answer.** The owner is right. One self-graded hearing per day is too little and too easy to learn a word for good. The evidence points to five changes, in this order of impact:

1. **Make the learner retrieve, not only recognize.** Recalling a word (bringing it back from memory) is what makes it stick; rereading or relistening helps much less. Every review should ask the learner to *do* something with the word.
2. **Check answers objectively.** Self-grading ("I understood") is overconfident and makes the scheduler release words too early. Exercises with a right answer give FSRS honest grades.
3. **More encounters, spaced out.** A word needs on the order of 10 or more meaningful encounters, spread over days, plus one or two retrievals in the same lesson where it is introduced.
4. **Climb a ladder from receptive to productive.** Understanding a word and producing it are different skills, each trained by its own kind of practice. Start with recognizing a word by ear, end with saying a Japanese sentence from its Spanish meaning.
5. **Keep it mixed and just hard enough.** Interleave exercise types and words, target roughly 80 to 90% success, and always show the right answer right after.

Comprehensible listening (the i+1 sentences) stays the backbone: it is how vocabulary turns into understanding of speech. The exercises are the deliberate part around it.

---

## 1. Retrieval practice: testing is how memories are made

- **Roediger & Karpicke (2006)**, *Psychological Science* 17(3), 249-255. Students who took a recall test after reading remembered much more a week later than students who reread the text, even though rereading felt more effective. The "testing effect".
- **Karpicke & Roediger (2008)**, *Science* 319, 966-968. Learning Swahili-English word pairs: once a pair was recalled, *dropping it from further study* didn't hurt, but *dropping it from further testing* cut one-week recall from about 80% to about 35%. Repeated retrieval, not repeated study, produced the learning.
- **Rowland (2014)**, *Psychological Bulletin* 140(6), and **Adesope, Trevisan & Sundararajan (2017)**, *Review of Educational Research* 87(3): meta-analyses of hundreds of studies; retrieval practice beats restudy with medium to large effects, larger with recall formats than with recognition, and larger when feedback is given.
- **Barcroft (2007)**, *Language Learning* 57(1): in L2 vocabulary specifically, giving learners chances to retrieve the word form while learning beat extra exposures of the word-picture pair.
- **Kang, Gollan & Pashler (2013)**, *Psychonomic Bulletin & Review* 20(6): learners of Hebrew words who had to *produce* the word from a picture learned more, and pronounced better, than learners who only listened and *repeated it after the model* (imitation). Directly relevant to our Repeat feature: saying a sentence you just heard is imitation; saying it from its meaning is retrieval.
- **Dunlosky, Rawson, Marsh, Nathan & Willingham (2013)**, *Psychological Science in the Public Interest* 14(1): review of ten study techniques; practice testing and distributed practice are the only two rated "high utility".

**For the app.** The current review is a re-listening with a self-grade. That is closer to restudy than to retrieval. Reviews should become exercises where the learner has to produce or choose the answer before seeing it.

## 2. Self-grading is overconfident

- **Dunlosky & Rawson (2012)**, *Learning and Instruction* 22(4), 271-280: students judging their own recall were overconfident, stopped studying items too early, and retained less. When grading was checked against the right answer, learning improved.
- **Kornell & Bjork (2008)**, *Psychological Science* 19(6): learners believe massed, easy practice works better than it does; feeling of fluency is a poor guide.

**For the app.** "Understood" after reveal is a judgment made while the answer is on screen (hindsight makes it look obvious). It goes away: the owner decided (2026-12-01) that the app takes full control of grading. After hearing a sentence, the learner picks what it meant from 3 translations *before* the reveal, and that objective answer is what FSRS sees.

## 3. How many encounters a word needs

- **Webb (2007)**, *Applied Linguistics* 28(1): with 1, 3, 7 and 10 encounters in context, word knowledge grew with every step, and only at 10 encounters did learners reach reasonable gains across several aspects (form, meaning, use).
- **Uchihara, Webb & Yanagisawa (2019)**, *Language Learning* 69(3): meta-analysis of incidental vocabulary learning; frequency of encounters correlates with learning (r ≈ .34), with diminishing returns but no clear threshold; spaced encounters and listening/reading modality moderate the effect.
- **Nation (2013)**, *Learning Vocabulary in Another Language* (2nd ed., Cambridge): a word has many aspects (spoken form, meaning, collocations, use); each grows with repeated, varied meetings; deliberate retrieval plus meaning-focused input is the most efficient mix ("four strands").
- **Nakata (2017)**, *Studies in Second Language Acquisition* 39(4): within one session, retrieving a word more times (1, 3, 5, 7) improved later recall, with diminishing returns after about 3 to 5; spacing those retrievals within the session helped.

**For the app.** A new word currently gets one hearing on day one, then FSRS reviews. That is too few early encounters. Each new word should be met: once in its i+1 sentence (input), once or twice more in the *same* lesson as a quick retrieval after a few other items, and then on later days in new sentences and harder exercises. Across its first two weeks a word should be met about 8 to 12 times; FSRS takes over after that.

## 4. Spacing

- **Cepeda, Pashler, Vul, Wixted & Rohrer (2006)**, *Psychological Bulletin* 132(3), 354-380: meta-analysis of 254 studies; spaced practice beats massed practice for retention.
- **Cepeda, Vul, Rohrer, Wixted & Pashler (2008)**, *Psychological Science* 19(11), 1095-1102: the best gap grows with how long you want to remember; for long retention, gaps of days to weeks are optimal.
- **Bahrick, Bahrick, Bahrick & Bahrick (1993)**, *Psychological Science* 4(5): foreign-language vocabulary relearned at 56-day intervals was remembered far better years later than with 14-day intervals, despite fewer sessions.
- **Kim & Webb (2022)**, *Language Learning* 72(1): meta-analysis of spacing in L2 learning; spaced practice clearly beats massed practice, with longer gaps better for delayed tests.
- **Nakata (2015)**, *Studies in Second Language Acquisition* 37(4): expanding vs equal spacing of L2 vocabulary made little difference long term; total spacing matters more than its exact shape.
- **Ye, Su & Cao (2022)**, *KDD '22*: the stochastic-shortest-path scheduler behind FSRS, trained on hundreds of millions of reviews; schedules from a fitted memory model beat fixed intervals.

**For the app.** FSRS (already built) is the right tool for spacing across days. What's missing is enough retrievals early and honest grades feeding it, not a different scheduler.

## 5. Receptive vs productive knowledge: practice the direction you want

- **Laufer & Goldstein (2004)**, *Language Learning* 54(3): vocabulary knowledge has a hierarchy of strength, from easiest to hardest: meaning recognition (pick the meaning), form recognition (pick the word), meaning recall (say the meaning), form recall (produce the word). Each level predicts different abilities; form recall is the strongest.
- **Griffin & Harley (1996)**, *Applied Psycholinguistics* 17(4), and **Schneider, Healy & Bourne (2002)**, *Journal of Memory and Language* 46(2): practice in one direction (L2→L1 or L1→L2) transfers best to tests in the same direction; L1→L2 (production) is harder to learn but needed to speak.
- **Webb (2009)**, *RELC Journal* 40(3): receptive learning of word pairs built more receptive knowledge, productive learning built more productive knowledge; each kind of practice trains its own kind of knowledge.
- **Swain (1985, 1995)**, the output hypothesis: producing language makes learners notice the gap between what they want to say and what they can say, which drives learning that input alone doesn't.
- **Krashen (1982)**, *Principles and Practice in Second Language Acquisition*: comprehensible input is the main driver of acquisition. **Shintani, Li & Ellis (2013)**, *Language Learning* 63(2): meta-analysis comparing comprehension-based and production-based instruction; comprehension-based practice was as good for receptive knowledge and also built some productive knowledge, production-based practice was better for production.

**For the app.** The goal is to understand spoken Japanese *and eventually hold conversations*. So: listening input first (receptive), then retrieval that climbs the Laufer & Goldstein ladder up to production (L1→Japanese). A word isn't really known until it can be recalled from its meaning.

## 6. Translation and fill-in-the-blank

- **Laufer & Girsai (2008)**, *Applied Linguistics* 29(4): Hebrew-speaking learners of English who did L1→L2 and L2→L1 translation exercises plus contrastive explanation learned and kept far more vocabulary and collocations than groups with meaning-focused input or non-contrastive exercises.
- **Laufer & Hulstijn (2001)**, *Applied Linguistics* 22(1), the involvement load hypothesis, and **Yanagisawa & Webb (2021)**, *Language Learning* 71(2): tasks where the learner must *search* for a form and *evaluate* whether it fits the context (as in gap-filling and sentence writing) produce more learning than tasks that only present the word.
- **Webb, Yanagisawa & Uchihara (2020)**, *The Modern Language Journal* 104(4): meta-analysis of intentional vocabulary activities (flashcards, gap-fill, writing, word lists): all of them produce substantial learning; flashcards and fill-in-the-blank were among the most effective per minute.
- **Slamecka & Graf (1978)**, *Journal of Experimental Psychology: Human Learning and Memory* 4(6): the generation effect; words the learner generates are remembered better than words they read.

**For the app.** Both of the owner's ideas are well supported: fill-in-the-blank (cloze) in context and Spanish/English→Japanese translation. Cloze also keeps words inside sentences, which preserves context (collocations, particles).

## 7. Interleaving, difficulty and feedback

- **Brunmair & Richter (2019)**, *Psychological Bulletin* 145(11): meta-analysis; interleaving (mixing items or types) helps, especially when items are easy to confuse.
- **Nakata & Suzuki (2019)**, *The Modern Language Journal* 103(3): L2 learners who did mixed grammar exercises retained more a week later than learners who did them blocked.
- **Bjork (1994)**, "Memory and metamemory considerations in the training of human beings", and **Bjork & Bjork (2011)**, "Making things hard on yourself, but in a good way": desirable difficulties (spacing, interleaving, retrieval, variation) slow visible progress but improve long-term learning; difficulties are desirable only if the learner can succeed with effort.
- **Pyc & Rawson (2009)**, *Journal of Memory and Language* 60(4): retrieval that takes more effort (after a longer gap) produces more learning, as long as it succeeds.
- **Wilson, Shenhav, Straccia & Cohen (2019)**, *Nature Communications* 10, 4646: for many learning systems the training error that maximizes learning speed is about 15%, i.e. about 85% success.
- **Kornell, Hays & Bjork (2009)**, *Journal of Experimental Psychology: Learning, Memory, and Cognition* 35(4): an unsuccessful attempt to retrieve, followed by the answer, helps later recall; guessing is not wasted.
- **Butler & Roediger (2008)**, *Memory & Cognition* 36(3), and **Pashler, Cepeda, Wixted & Rohrer (2005)**, *JEP: LMC* 31(1): feedback with the right answer after a test greatly increases its benefit, especially after errors; without feedback, errors persist.
- **Kang, McDermott & Roediger (2007)**, *European Journal of Cognitive Psychology* 19(4-5): with feedback, recall-style tests helped later memory more than multiple choice.

**For the app.** Mix exercise types and words in each lesson rather than blocks of the same exercise. Choose each exercise's difficulty from the word's memory so the learner succeeds about 85% of the time. Always show the right answer (text, audio, meaning) immediately after an answer, and treat mistakes as normal, never punished.

## 8. Contextual diversity and listening

- **Adelman, Brown & Quesada (2006)**, *Psychological Science* 17(9): how many different contexts a word appears in predicts how quickly it is recognized better than raw frequency.
- **Bolger, Balass, Landen & Perfetti (2008)**, *Discourse Processes* 45(2): words met in varied contexts were learned with more decontextualized, flexible meanings.
- **van Zeeland & Schmitt (2013)**, *Applied Linguistics* 34(4): listeners need about 90 to 95% of words known for adequate listening comprehension.
- **Matthews & Cheng (2015)**, *System* 52: recognizing high-frequency words *from speech* predicts L2 listening comprehension better than knowing them in writing.

**For the app.** Keep meeting each word in different sentences and voices (already done for reviews). Keep audio in every exercise: the word must be recognized by ear, not only on the screen.

---

## Conclusions for LearnJapanese

### What a lesson should look like

A lesson keeps the i+1 listening at its heart and wraps short exercises around it:

1. **Warm-up reviews as exercises** (interleaved): words due today come back as exercises picked by how strong each word's memory is, not only as sentences to re-listen to.
2. **New words as i+1 sentences**: hear, replay, slow, then a **meaning check** (pick what the sentence meant from 3 translations, no text on screen), then the reveal with text, furigana, translation and the new word. No self-grade.
3. **Quick check of today's new words**: each new word comes back once in a quick recognition exercise after a few other items (within-lesson retrieval, Nakata 2017).
4. **Repeat or Say it**, at the end: speaking practice, which becomes production from meaning once the word is strong enough (Kang et al. 2013).

Lessons stay short and free; nothing locks. A lesson with few due words is mostly listening; a lesson after a few days away is mostly exercises.

### The exercise ladder

Each exercise has one **target word** and an objectively right answer. The ladder follows Laufer & Goldstein's strength hierarchy, adapted to listening and a phone:

| Step | Exercise | What the learner does | Knowledge trained |
|---|---|---|---|
| 1 | **Listen** (today's i+1 sentence) | Hear, pick the sentence's meaning from 3 translations, then reveal | Input, meaning in context |
| 2 | **Meaning pick** | Hear a sentence (no text), pick what the target word means from 4 options in the app language | Meaning recognition by ear |
| 3 | **Fill the gap by ear** (listening cloze) | Hear the sentence, see it with the target word blanked, pick the missing word from 4 Japanese options (shown with furigana) | Form recognition, segmentation of speech |
| 4 | **Build it** (translation into Japanese) | See the sentence's meaning in the app language, build the Japanese sentence from word tiles (including 1 to 2 distractors), then hear it | Form recall, word order, particles (production) |
| 5 | **Say it** (spoken translation) | See the meaning, say the Japanese sentence out loud; scored on-device like Repeat; then hear it | Spoken production from meaning |

Repeat (saying a heard sentence) stays as a lighter speaking step for sentences whose words are still weak; it is imitation, so it shouldn't replace Say it once words are strong.

No typing on the Japanese keyboard: tiles and voice give production without an input method editor, and work one-handed on a bus. If the learner says "I can't speak now", Say it turns into Build it.

### Picking the exercise for a word

FSRS already gives each word a memory (stability and retrievability). The step to use grows with it:

- Word met today or failed last time: step 2 or 3.
- Stability of a few days: step 3 or 4.
- Stability of 1 to 3 weeks: step 4 or 5.
- Known words: mostly Listen (they appear in other words' sentences), with a step 5 now and then.

If the learner fails an exercise, the word drops one step next time and comes back sooner (FSRS "again"). If the learner gets about 85% of exercises right over the last few lessons, the steps are right; much higher means move words up faster, much lower means slow down. The target is ~85% (Wilson et al. 2019), the floor of the "desirable difficulty" band.

### How answers feed memory

- An exercise answered right counts as **Good** for its target word; wrong counts as **Again**. The other words in the sentence are not graded by an exercise (they weren't the target).
- The listening sentence's meaning check logs "Understood" when right and "Didn't understand" when wrong, so the answer log and its replay stay as they are, but the grade is now objective.
- A word becomes **known** only after it was recalled right in at least one productive exercise (step 4 or 5), on top of today's rule (3 sentences, 3 days, 21-day stability). This matches "known" to "I can understand *and* recall it", which is what the owner asked for. Placement-test words are exempt until they come back.
- The answer log stays the single source of truth: exercise results are logged next to answers, and memory is rebuilt from both.

### Distractors

Wrong options must be plausible, or the exercise is solved by elimination and teaches nothing (the owner noticed this in other apps). The rule, in order:

1. **Same word class** as the right answer: a verb among verbs, a noun among nouns, a particle among particles (UniDic part of speech from the content bundle; guessed from the spelling for older bundles).
2. **Words the learner has already heard**, so every option is familiar and could be confused.
3. **Similar length when said**, so the option's length gives nothing away.
4. **Closest in frequency rank.**

Never one with the same meaning or reading as the right answer. For the meaning check, the wrong translations come from sentences that share the most words with the one heard (they sound alike), then the closest in length. For Build it, the extra tiles follow the same rule. Everything runs in the engine over the bundle; no AI at runtime.

### Reviewing mistakes

Added 2026-12-02 at the owner's request, and changed the same day after he tried it: mistakes don't get their own button or session, they are mixed into every lesson. A **mistake** is a word that went wrong (an exercise, or a sentence not understood) in the last 14 days and hasn't been answered right twice since. Each lesson opens with up to 2 of them, in the very sentence and exercise that went wrong, and ends with each one again in a different sentence. The answer, text, furigana and translation are shown after every try. Results feed FSRS like any exercise.

### Every lesson rule against the literature

The owner asked (2026-12-02) that every learning rule be checked against the literature. This table is that check: what the app does, what supports it, and where the evidence is weaker than the rule. When a rule changes, its row changes here first.

| Rule in the app | Evidence for it | Caveats |
|---|---|---|
| Every review is a retrieval (exercise or meaning check), never re-listening with a self-grade | Retrieval beats restudy (Roediger & Karpicke 2006; Karpicke & Roediger 2008; Rowland 2014; Adesope et al. 2017); self-grades are overconfident (Dunlosky & Rawson 2012) | Multiple choice is the weakest retrieval format (Kang, McDermott & Roediger 2007), so the ladder climbs to Build it and Say it |
| The right answer is shown after every try, right or wrong; mistakes are never punished | Feedback multiplies the testing effect and is what corrects errors (Pashler et al. 2005; Butler & Roediger 2008); a failed retrieval followed by the answer still helps (Kornell, Hays & Bjork 2009) | None found |
| Mistakes are mixed into lessons, not a separate session | Interleaving helps when items are confusable (Brunmair & Richter 2019; Nakata & Suzuki 2019); a separate optional session gets skipped exactly when it is needed (owner's experience) | Interleaving's benefit for unrelated vocabulary is smaller than for confusable categories |
| A mistake is retrieved twice in one lesson: at the start, then at the end in another sentence | Repeated retrieval builds memory (Karpicke & Roediger 2008); retrievals spaced inside a session beat back-to-back ones (Nakata 2017; Karpicke & Bauernschmidt 2011); a new context makes the meaning more flexible (Bolger et al. 2008) | Two retrievals is a practical choice; Nakata (2017) saw gains up to 3 to 5, with diminishing returns |
| At most 2 mistakes per lesson, the most recent first | Keeps lessons short and success near 85% (Wilson et al. 2019; Bjork & Bjork 2011: difficulty helps only if the learner can succeed) | The number 2 is a design choice, not a finding. Older mistakes are also due in FSRS, so they still come back as reviews |
| A mistake stays 14 days or until answered right twice | Spaced repetition (FSRS; Ye, Su & Cao 2022) owns the long-term schedule; the mistakes rule only adds early extra retrievals while the error is fresh | 14 days and "twice" are design choices |
| At most 4 new words per lesson (was 8) | A word needs many spaced encounters (Webb 2007; Uchihara et al. 2019), and each new word costs two retrievals in its lesson; fewer words per lesson means more lessons a day, which spreads encounters out (Cepeda et al. 2006) | Nakata & Webb (2016) found that set size by itself barely matters when spacing is equal, and Kornell (2009) found larger stacks can help because they space items more. So the reason for 4 is mostly load and motivation: the owner felt 8 new words were too many to take in, and a learner who quits learns nothing. Revisit with real accuracy data (~85% target) |
| Each new word is checked again 3 items after it is taught | Within-session retrieval after a short gap (Nakata 2017; Barcroft 2007) | None found |
| Reviews pick the exercise by memory strength (recognition first, production later) | Laufer & Goldstein (2004) strength ladder; each direction trains its own knowledge (Webb 2009; Griffin & Harley 1996) | Thresholds on FSRS stability are design choices |
| A word is known only after it was also produced | Form recall is the strongest level of word knowledge (Laufer & Goldstein 2004); production from meaning beats imitation (Kang, Gollan & Pashler 2013) | Makes "known" slower to reach, by design |
| A review or check prefers a sentence in a different voice from the last time the word was heard (after preferring a sentence not heard yet) | Words heard from several talkers are learned and recognized better (Barcroft & Sommers 2005; Sommers & Barcroft 2007); high variability training generalizes to new voices (Thomson 2018). See `features-from-the-literature.md` | Five voices is a design choice; the studies used up to six talkers. TTS voices vary less than people do |
| Phrases and mini dialogues (on the Podcast page): 8 short everyday dialogues of 6 lines, made only of course words; the phone says the A lines and the learner says the B lines from their meaning, scored on the phone like Repeat, then hears and sees the line. "Show me" always works, so speaking never blocks. A dialogue opens at 95% of its words met, like an episode, and counts for the streak but not for word memory | Formulaic chunks make speech more fluent (Boers et al. 2006; Wood 2002); fluency practice that repeats the same content helps (De Jong & Perfetti 2011); interaction drives acquisition (Mackey & Goo 2007), and with no partner at runtime (ADR 0002) a scripted turn is the nearest thing; trying to produce before seeing the answer is retrieval practice (Karpicke & Roediger 2008); saying things out loud helps memory (MacLeod et al. 2010) | Moderate evidence for chunks and spoken turns. 8 dialogues, 6 lines and the learner taking the B part are design choices. Ungraded on purpose: the recognizer's score is feedback, not a memory signal |
| Phrases and mini dialogues (on the More practice page): 8 short everyday dialogues of 6 lines, made only of course words; the phone says the A lines and the learner says the B lines from their meaning, scored on the phone like Repeat, then hears and sees the line. "Show me" always works, so speaking never blocks. A dialogue opens at 95% of its words met, like an episode, and counts for the streak but not for word memory | Formulaic chunks make speech more fluent (Boers et al. 2006; Wood 2002); fluency practice that repeats the same content helps (De Jong & Perfetti 2011); interaction drives acquisition (Mackey & Goo 2007), and with no partner at runtime (ADR 0002) a scripted turn is the nearest thing; trying to produce before seeing the answer is retrieval practice (Karpicke & Roediger 2008); saying things out loud helps memory (MacLeod et al. 2010) | Moderate evidence for chunks and spoken turns. 8 dialogues, 6 lines and the learner taking the B part are design choices. Ungraded on purpose: the recognizer's score is feedback, not a memory signal |
| Reading practice (on the More practice page): 10 words the learner has already met, written. A word is shown in kana while it is young (pick its meaning) and with its kanji once its memory lasts 30 days (pick its reading); up to half the session is kanji. After the pick the word is said, with its reading and meaning. Particles and endings are left out. Not graded into word memory | Seeing a word's spelling helps remember its spoken form and meaning (orthographic facilitation: Rosenthal & Ehri 2008; Ricketts, Bishop & Nation 2009); reading comes after the spoken word, as the owner's goal is listening first; kanji learning is easier on top of a known spoken word (Kuo & Hooper 2004) | Moderate, low priority for this owner. 10 words, half kanji and the 30-day threshold (shared with the native-speed ladder) are design choices. Ungraded so reading never pushes listening reviews around |
| Pitch lines: after every reveal, the sentence in kana as said, with a thin line high or low over each mora and a step where the pitch changes; accent phrases are spaced apart. Worked out at build time from OpenJTalk, the analyzer the voice itself uses, so the line matches the audio | Visual pitch displays helped learners perceive and produce Japanese pitch accent (Hirata 2004b; Motohashi-Saigo & Hardison 2009); seeing a word's form while hearing it helps (orthographic facilitation: Rosenthal & Ehri 2008) | Moderate for pitch learning, weak for its effect on understanding. Shown always after the reveal (small, under the sentence) is a design choice; OpenJTalk's accent is right for most words but not all |
| Every 14 days (once 60 words are heard), the end of a lesson offers a listening check-in: 10 sentences never answered before, made of heard words, at 1.2x, each with the meaning check. The result is shown next to the previous one; its answers also count as reviews | Learners misjudge their own learning, so a real test is a better signal than a feeling (Bjork, Dunlosky & Kornell 2013); visible progress and mastery experiences sustain motivation (Amabile & Kramer 2011; Bandura 1977); testing itself strengthens memory (Roediger & Karpicke 2006) | 14 days, 10 sentences and 60 words are design choices. Sentences differ between check-ins, so scores are comparable only roughly |
| An optional evening review (off by default): at 21:30, only on days with a lesson already done, one quiet note offering a short lesson before sleep | Practice split across two sessions with sleep in between needed half the relearning and was retained better six months later than the same practice within one day (Mazza et al. 2016) | 21:30 is a design choice. One study, though consistent with sleep consolidation research; the lesson itself is the normal next lesson |
| An episode shows 2 questions and the words in it the learner hasn't met before it plays (it waits for Play); after it ends, the questions are answered with the right answer shown, and "Listen again" is offered. Episode answers don't feed word memory | Prequestions improve learning of what follows, even when guessed wrong (Richland, Kornell & Kao 2009; Carpenter & Toftness 2017; Pan & Carpenter 2023); listening with a purpose and checking helps weaker listeners most (Vandergrift & Tafaghodtari 2010); repetition is among the most useful listening supports (Chang & Read 2006); words met only by ear need more help (Vidal 2011) | Two questions with three options are design choices. Gist questions are not tied to one word, so they stay out of FSRS |
| Lessons lean toward ~85% right from the last 40 answers (once there are 20): under 80% right, one new word less (never under 2) and words need twice the memory strength before each harder exercise; over 90%, they climb to Build it and Say it at half the strength. New words never go up | The ~85% sweet spot for learning (Wilson et al. 2019); difficulty helps only while the learner can still succeed (Bjork & Bjork 2011); harder retrievals that succeed build stronger memories (Pyc & Rawson 2009) | 80%, 90%, 40 answers and the 2x and 0.5x factors are design choices. Wilson et al. derive 85% for idealized learners, not for language apps |
| Turning on the reminder asks for a moment of the day ("after breakfast"); the notification names it, at a time that fits it | Implementation intentions ("when X, I do Y") have a medium-to-large effect on reaching goals across 94 studies (Gollwitzer & Sheeran 2006); habits form by repetition in a stable context (Lally et al. 2010; Wood & Neal 2007) | The six moments and their suggested times are design choices. Notifications lift engagement for a few hours and wear off when mechanical (Bidargaddi et al. 2018), so there is still only one a day, and only if today is not done |
| Back after 2 or more missed days, the next lesson is only due reviews (at most 5) and recent mistakes, with no new words, and Home says it is good to see the learner | Broken streaks make people disengage more than the lost days justify (Silverman & Barasch 2023); easing and rewarding a return after a missed session was among the best nudges in a 61,000-person megastudy (Milkman et al. 2021); one missed day barely slows habit formation (Lally et al. 2010) | "2 days" and "no new words" are design choices. FSRS still owns the schedule; the pile of due words simply comes back over the next lessons, most forgotten first |
| A review sentence plays faster as its weakest word grows strong: 1.1x from 7 days of stability, 1.2x from 30 days; never 1.25x (natural speed for audio recorded at 0.8x). New words, checks, relived mistakes and words that just went wrong stay at 1x | Faster speech lowers L2 comprehension (Griffiths 1992), and listeners adapt to faster speech with exposure, carrying over to new sentences (Dupoux & Green 1997; Adank & Janse 2009) | Steps and thresholds are design choices; the cap below natural speed is the owner's rule so sentences stay clear. The Slow button and Repeat are unchanged |
| A sentence that uses grammar the learner hasn't read about (a particle, the copula, a verb or adjective ending; 36 points) opens with a short note: what it is, how it attaches, what it changes in the sentence, one example. The first note also explains how a sentence is built (verb last, particles after the word, endings on the verb). At most 2 points per note and 3 notes per lesson; each note shows once and can be reread from the dictionary sheet. See `grammar-notes.md` | Explicit instruction beats implicit exposure alone (Norris & Ortega 2000; Spada & Tomita 2010; Goo et al. 2015); learners skip endings and particles when content words carry the meaning (VanPatten 2004; N. Ellis 2006); pre-training the key parts before a lesson helps (Mayer, Mathias & Wetzell 2002); explanations help novices and get in the way of experts, so show once (Kalyuga et al. 2003) | Kang, Sok & Han (2019) found implicit instruction about as durable, so notes add to listening, never replace it; explanation alone helps less than practice with input (VanPatten & Oikkenon 1996), hence the sentence and its checks right after. 2 points, 3 notes and the wording are design choices |
| A lesson word that is conjugated in its sentence is shown as heard (見ました: みました · vi, miré), not as its dictionary form; the dictionary form follows, smaller. A Meaning pick on such a word says "you heard みました, from みる" before asking what みる means | Learners attend to content words and skip endings that repeat their meaning (VanPatten 2004; N. Ellis 2006), so showing only the root lets the ending stay unnoticed; a gloss of the word as used in the sentence avoids wrong-sense guesses (Hulstijn, Hollander & Greidanus 1996) | None found for showing the form; the root is still taught, since FSRS tracks words, not forms |
| After the reveal, a short "How it is made" card for a conjugated word: the dictionary form and its meaning, one line per ending on what it changes, and the result (見る + polite + past = vi). One line says that endings, not the person, change Japanese verbs | Explicit instruction beats implicit exposure on average (Norris & Ortega 2000; Spada & Tomita 2010; Goo et al. 2015); a brief focus on form inside a meaning-focused task is how to give it without leaving communication (Long 1991; Doughty & Williams 1998); low-salience inflections need attention drawn to them to be learned (N. Ellis 2006; Schmidt 1990) | Explicit-instruction studies often measure with tests that favor explicit knowledge (Norris & Ortega 2000), so the gain for fast listening is less certain. Showing it after the sentence is heard (not before) and on every conjugated word are design choices |

### What we are not doing, and why

- **Multiple-choice only.** Recognition is the weakest level of knowledge (Laufer & Goldstein 2004); the ladder must reach production.
- **Typing Japanese.** Slow and error-prone on a phone and tests the keyboard more than memory; tiles and speech cover production.
- **Hearts, lives, energy or penalties for mistakes.** Errors followed by feedback help learning (Kornell et al. 2009); punishing them makes learners avoid hard items.
- **Grammar drills or a grammar course.** Sentences carry the grammar and Build it practices word order. The only explanations are short and sit inside lessons: a grammar note before the first sentence that uses a particle or ending (`grammar-notes.md`), and the "How it is made" card on a conjugated word after the reveal.
- **Isolated word flashcards.** Words are always practiced inside a sentence with audio, for context and for listening.

## References

- Adelman, J. S., Brown, G. D. A., & Quesada, J. F. (2006). Contextual diversity, not word frequency, determines word-naming and lexical decision times. *Psychological Science*, 17(9), 814-823.
- Adesope, O. O., Trevisan, D. A., & Sundararajan, N. (2017). Rethinking the use of tests: A meta-analysis of practice testing. *Review of Educational Research*, 87(3), 659-701.
- Bahrick, H. P., Bahrick, L. E., Bahrick, A. S., & Bahrick, P. E. (1993). Maintenance of foreign language vocabulary and the spacing effect. *Psychological Science*, 4(5), 316-321.
- Barcroft, J. (2007). Effects of opportunities for word retrieval during second language vocabulary learning. *Language Learning*, 57(1), 35-56.
- Bjork, E. L., & Bjork, R. A. (2011). Making things hard on yourself, but in a good way: Creating desirable difficulties to enhance learning. In *Psychology and the real world* (pp. 56-64). Worth.
- Bjork, R. A. (1994). Memory and metamemory considerations in the training of human beings. In J. Metcalfe & A. Shimamura (Eds.), *Metacognition: Knowing about knowing* (pp. 185-205). MIT Press.
- Bolger, D. J., Balass, M., Landen, E., & Perfetti, C. A. (2008). Context variation and definitions in learning the meanings of words. *Discourse Processes*, 45(2), 122-159.
- Brunmair, M., & Richter, T. (2019). Similarity matters: A meta-analysis of interleaved learning and its moderators. *Psychological Bulletin*, 145(11), 1029-1052.
- Butler, A. C., & Roediger, H. L. (2008). Feedback enhances the positive effects and reduces the negative effects of multiple-choice testing. *Memory & Cognition*, 36(3), 604-616.
- Cepeda, N. J., Pashler, H., Vul, E., Wixted, J. T., & Rohrer, D. (2006). Distributed practice in verbal recall tasks: A review and quantitative synthesis. *Psychological Bulletin*, 132(3), 354-380.
- Cepeda, N. J., Vul, E., Rohrer, D., Wixted, J. T., & Pashler, H. (2008). Spacing effects in learning: A temporal ridgeline of optimal retention. *Psychological Science*, 19(11), 1095-1102.
- Doughty, C., & Williams, J. (Eds.). (1998). *Focus on form in classroom second language acquisition*. Cambridge University Press.
- Dunlosky, J., & Rawson, K. A. (2012). Overconfidence produces underachievement: Inaccurate self evaluations undermine students' learning and retention. *Learning and Instruction*, 22(4), 271-280.
- Dunlosky, J., Rawson, K. A., Marsh, E. J., Nathan, M. J., & Willingham, D. T. (2013). Improving students' learning with effective learning techniques. *Psychological Science in the Public Interest*, 14(1), 4-58.
- Ellis, N. C. (2006). Selective attention and transfer phenomena in L2 acquisition: Contingency, cue competition, salience, interference, overshadowing, blocking, and perceptual learning. *Applied Linguistics*, 27(2), 164-194.
- Goo, J., Granena, G., Yilmaz, Y., & Novella, M. (2015). Implicit and explicit instruction in L2 learning: Norris & Ortega (2000) revisited and updated. In P. Rebuschat (Ed.), *Implicit and explicit learning of languages* (pp. 443-482). John Benjamins.
- Griffin, G., & Harley, T. A. (1996). List learning of second language vocabulary. *Applied Psycholinguistics*, 17(4), 443-460.
- Hulstijn, J. H., Hollander, M., & Greidanus, T. (1996). Incidental vocabulary learning by advanced foreign language students: The influence of marginal glosses, dictionary use, and reoccurrence of unknown words. *The Modern Language Journal*, 80(3), 327-339.
- Kang, S. H. K., Gollan, T. H., & Pashler, H. (2013). Don't just repeat after me: Retrieval practice is better than imitation for foreign vocabulary learning. *Psychonomic Bulletin & Review*, 20(6), 1259-1265.
- Kang, S. H. K., McDermott, K. B., & Roediger, H. L. (2007). Test format and corrective feedback modify the effect of testing on long-term retention. *European Journal of Cognitive Psychology*, 19(4-5), 528-558.
- Karpicke, J. D., & Bauernschmidt, A. (2011). Spaced retrieval: Absolute spacing enhances learning regardless of relative spacing. *Journal of Experimental Psychology: Learning, Memory, and Cognition*, 37(5), 1250-1257.
- Karpicke, J. D., & Roediger, H. L. (2008). The critical importance of retrieval for learning. *Science*, 319(5865), 966-968.
- Kim, S. K., & Webb, S. (2022). The effects of spaced practice on second language learning: A meta-analysis. *Language Learning*, 72(1), 269-319.
- Kornell, N. (2009). Optimising learning using flashcards: Spacing is more effective than cramming. *Applied Cognitive Psychology*, 23(9), 1297-1317.
- Kornell, N., & Bjork, R. A. (2008). Learning concepts and categories: Is spacing the "enemy of induction"? *Psychological Science*, 19(6), 585-592.
- Kornell, N., Hays, M. J., & Bjork, R. A. (2009). Unsuccessful retrieval attempts enhance subsequent learning. *Journal of Experimental Psychology: Learning, Memory, and Cognition*, 35(4), 989-998.
- Krashen, S. D. (1982). *Principles and practice in second language acquisition*. Pergamon.
- Laufer, B., & Girsai, N. (2008). Form-focused instruction in second language vocabulary learning: A case for contrastive analysis and translation. *Applied Linguistics*, 29(4), 694-716.
- Laufer, B., & Goldstein, Z. (2004). Testing vocabulary knowledge: Size, strength, and computer adaptiveness. *Language Learning*, 54(3), 399-436.
- Laufer, B., & Hulstijn, J. (2001). Incidental vocabulary acquisition in a second language: The construct of task-induced involvement. *Applied Linguistics*, 22(1), 1-26.
- Long, M. H. (1991). Focus on form: A design feature in language teaching methodology. In K. de Bot, R. Ginsberg, & C. Kramsch (Eds.), *Foreign language research in cross-cultural perspective* (pp. 39-52). John Benjamins.
- Matthews, J., & Cheng, J. (2015). Recognition of high frequency words from speech as a predictor of L2 listening comprehension. *System*, 52, 1-13.
- Nakata, T. (2015). Effects of expanding and equal spacing on second language vocabulary learning. *Studies in Second Language Acquisition*, 37(4), 677-711.
- Nakata, T. (2017). Does repeated practice make perfect? The effects of within-session repeated retrieval on second language vocabulary learning. *Studies in Second Language Acquisition*, 39(4), 653-679.
- Nakata, T., & Suzuki, Y. (2019). Mixing grammar exercises facilitates long-term retention: Effects of blocking, interleaving, and increasing practice. *The Modern Language Journal*, 103(3), 629-647.
- Nakata, T., & Webb, S. (2016). Does studying vocabulary in smaller sets increase learning? The effects of part and whole learning on second language vocabulary acquisition. *Studies in Second Language Acquisition*, 38(3), 523-552.
- Nation, I. S. P. (2013). *Learning vocabulary in another language* (2nd ed.). Cambridge University Press.
- Norris, J. M., & Ortega, L. (2000). Effectiveness of L2 instruction: A research synthesis and quantitative meta-analysis. *Language Learning*, 50(3), 417-528.
- Pashler, H., Cepeda, N. J., Wixted, J. T., & Rohrer, D. (2005). When does feedback facilitate learning of words? *Journal of Experimental Psychology: Learning, Memory, and Cognition*, 31(1), 3-8.
- Pyc, M. A., & Rawson, K. A. (2009). Testing the retrieval effort hypothesis: Does greater difficulty correctly recalling information lead to higher levels of memory? *Journal of Memory and Language*, 60(4), 437-447.
- Roediger, H. L., & Karpicke, J. D. (2006). Test-enhanced learning: Taking memory tests improves long-term retention. *Psychological Science*, 17(3), 249-255.
- Rowland, C. A. (2014). The effect of testing versus restudy on retention: A meta-analytic review of the testing effect. *Psychological Bulletin*, 140(6), 1432-1463.
- Schmidt, R. W. (1990). The role of consciousness in second language learning. *Applied Linguistics*, 11(2), 129-158.
- Schneider, V. I., Healy, A. F., & Bourne, L. E. (2002). What is learned under difficult conditions is hard to forget: Contextual interference effects in foreign vocabulary acquisition, retention, and transfer. *Journal of Memory and Language*, 46(2), 419-440.
- Shintani, N., Li, S., & Ellis, R. (2013). Comprehension-based versus production-based grammar instruction: A meta-analysis of comparative studies. *Language Learning*, 63(2), 296-329.
- Slamecka, N. J., & Graf, P. (1978). The generation effect: Delineation of a phenomenon. *Journal of Experimental Psychology: Human Learning and Memory*, 4(6), 592-604.
- Spada, N., & Tomita, Y. (2010). Interactions between type of instruction and type of language feature: A meta-analysis. *Language Learning*, 60(2), 263-308.
- Swain, M. (1985). Communicative competence: Some roles of comprehensible input and comprehensible output in its development. In S. Gass & C. Madden (Eds.), *Input in second language acquisition* (pp. 235-253). Newbury House.
- Uchihara, T., Webb, S., & Yanagisawa, A. (2019). The effects of repetition on incidental vocabulary learning: A meta-analysis of correlational studies. *Language Learning*, 69(3), 559-599.
- van Zeeland, H., & Schmitt, N. (2013). Lexical coverage in L1 and L2 listening comprehension: The same or different from reading comprehension? *Applied Linguistics*, 34(4), 457-479.
- VanPatten, B. (Ed.). (2004). *Processing instruction: Theory, research, and commentary*. Lawrence Erlbaum.
- Webb, S. (2007). The effects of repetition on vocabulary knowledge. *Applied Linguistics*, 28(1), 46-65.
- Webb, S. (2009). The effects of receptive and productive learning of word pairs on vocabulary knowledge. *RELC Journal*, 40(3), 360-376.
- Webb, S., Yanagisawa, A., & Uchihara, T. (2020). How effective are intentional vocabulary-learning activities? A meta-analysis. *The Modern Language Journal*, 104(4), 715-738.
- Wilson, R. C., Shenhav, A., Straccia, M., & Cohen, J. D. (2019). The eighty five percent rule for optimal learning. *Nature Communications*, 10, 4646.
- Yanagisawa, A., & Webb, S. (2021). To what extent does the involvement load hypothesis predict incidental L2 vocabulary learning? A meta-analysis. *Language Learning*, 71(2), 487-536.
- Ye, J., Su, J., & Cao, Y. (2022). A stochastic shortest path algorithm for optimizing spaced repetition scheduling. *Proceedings of the 28th ACM SIGKDD Conference*, 4381-4390.
Page ranges are from the published versions; the papers' main findings are summarized, not quoted, so check the original before citing a number from this file.

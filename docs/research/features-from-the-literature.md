# Research: what to build next, according to the literature

**Question.** The app already has spaced retrieval (FSRS), a recognition-to-production exercise ladder, mistakes woven into short lessons, calendar-day streaks with automatic freezes, a tap dictionary with conjugations, Repeat and Say it with on-device recognition, podcast mode, auto-updates and audio packs. Which **new** features would most improve how much Japanese the learner understands and speaks, and which would make daily use more comfortable?

**Scope.** This review widens [`practice-and-repetition.md`](practice-and-repetition.md) (memory and exercises) to six more areas: listening and speech perception, speaking, reading and kanji, motivation and habit, the design of learning apps, and what studies of real language apps found. About 75 new sources, listed at the end. Sources already in `practice-and-repetition.md` are cited by name only.

**How strong is the evidence.** Every feature below carries one of these labels:

- **Strong**: one or more meta-analyses, or many controlled experiments, pointing the same way.
- **Moderate**: a meta-analysis with a transfer gap to our setting (other language, classroom instead of app), or several consistent experiments.
- **Weak**: a few studies, an adjacent field, or theory.
- **Design choice**: the literature gives a direction but not the number; we say so.

The ranked list is in [Ranked features](#ranked-features). Nothing in it is built yet: the owner picks.

---

## 1. Listening and speech perception

### 1.1 Hearing words in many voices makes them easier to recognize

Learners who heard new L2 words spoken by six talkers learned them better than learners who heard one talker, measured both in recall and in recognition from new voices (Barcroft & Sommers 2005; Sommers & Barcroft 2007). The same holds for perception of sounds: **high variability phonetic training** (HVPT), where a contrast is heard in many voices and words with immediate right/wrong feedback, is one of the best-replicated techniques in L2 speech (Logan, Lively & Pisoni 1991; Thomson 2018). Meta-analyses find solid gains in perception that carry over to new talkers and words and partly into production (Sakai & Moorman 2018; Uchihara, Karas & Thomson 2024; a 2025 SSLA meta-analysis of HVPT perceptual studies).

**For us.** We have three VOICEVOX voices. Each re-encounter of a word should, where possible, use a different voice than the last one, and more voices are cheap at build time. **Strength: strong** for the principle; the exact number of voices is a design choice.

### 1.2 Japanese length and pitch are the hard part for Spanish and English speakers

Japanese is timed by morae; listeners of other languages segment it differently (Cutler & Otake 1994). Vowel length (おばさん / おばあさん) and geminates (きて / きって) change meaning, and Spanish and English have no phonemic length, so these contrasts are a predictable trouble spot (this last point is phonology, not a study of Spanish speakers). Targeted perception training works for exactly these contrasts: Tajima et al. (2008) and Hirata (2004a) trained English speakers on Japanese length with multi-talker feedback and found gains that generalized to new words and sentences; training in sentence context transferred better (Hirata 2004a). Visual displays of length and pitch helped too (Hirata 2004b; Motohashi-Saigo & Hardison 2009).

**For us.** A short "Hear the difference" drill with minimal pairs from the course words, in several voices, with instant feedback. Pitch accent is learnable the same way but matters less for comprehension than length; its visual display is cheaper (section 1.6). **Strength: strong** for HVPT on length contrasts, **moderate** for pitch.

### 1.3 Speed: start slow, then move to native speed

Faster speech lowers L2 comprehension (Griffiths 1992). Listeners adapt to fast and time-compressed speech with exposure, and adaptation carries over to new sentences (Dupoux & Green 1997; Adank & Janse 2009). Our sentences are synthesized at about 0.8x. That helps at first, but the goal is real Japanese, which is faster and reduced; connected-speech features are a main source of listening failure (Field 2008; Brown & Kondo-Brown 2006; Goh 2000).

**For us.** As a word grows strong (FSRS stability), its sentences play closer to native speed (1.0x, then slightly faster), keeping pitch. Android's player can change speed without pitch, so no new audio is needed. **Strength: moderate.**

### 1.4 Listening with a purpose: questions before, check after

Answering questions *before* studying improves learning of that material, even when the guesses are wrong (Richland, Kornell & Kao 2009; Carpenter & Toftness 2017 for video; review in Pan & Carpenter 2023). In L2 listening, a metacognitive cycle (predict, listen, check, listen again) helped, most of all for weaker listeners (Vandergrift & Tafaghodtari 2010; Vandergrift & Goh 2012). Repeated listening is among the most useful supports for comprehension (Chang & Read 2006). Words met only in listening are learned more slowly than in reading and need more encounters (Vidal 2011; Peters & Webb 2018), so pre-teaching the few unknown words before an episode pays off.

**For us.** Podcast episodes gain: 2 questions before listening, a short comprehension check after, a second listen, and the episode's unknown words fed into the next lessons beforehand. **Strength: moderate.**

### 1.5 Text with audio: when to show it

Captions in the target language improve L2 listening comprehension and vocabulary (meta-analysis: Montero Perez, Van den Noortgate & Desmet 2013; Winke, Gass & Sydorenko 2010). Reading while listening builds listening fluency (Chang & Millett 2014; Webb & Chang 2012). The risk is learners reading instead of listening, which is why our lessons hide text until the reveal. A sequence that fits both: listen first without text, then with Japanese text, then once more without. **Strength: moderate.** Fits podcast mode's transcript.

### 1.6 Seeing pitch

Pitch accent lines drawn over words helped learners perceive and produce Japanese pitch (Hirata 2004b). OpenJTalk, already in our pipeline, outputs accent phrases at build time, so drawing them over the revealed sentence costs no runtime model. **Strength: moderate** for pitch learning; **weak** for its effect on comprehension.

## 2. Vocabulary and memory, beyond what we already do

### 2.1 Sleep between sessions

Practice spread across two sessions with sleep in between halved the relearning needed and improved retention after six months compared to the same practice within a day (Mazza et al. 2016). Spacing is already handled by FSRS; this adds that a short evening review is a good moment. **Strength: weak to moderate** (one strong study, consistent with the sleep-consolidation literature).

### 2.2 Saying words out loud

Words read aloud are remembered better than words read silently (the production effect: MacLeod et al. 2010). This supports Repeat and Say it, and a hands-free mode where answers are spoken. **Strength: moderate** (robust in L1 memory; L2 evidence is thinner).

### 2.3 Pictures and mnemonics: less than they promise

Pictures help L2 word learning only when learners don't over-trust them (Carpenter & Olson 2012). Keyword mnemonics give fast early gains but can forget faster than rote practice over weeks (Wang & Thomas 1995). Our sentences carry meaning already. **Not recommended** as a default feature.

### 2.4 Multi-word chunks

Fixed expressions (よろしくお願いします, ちょっと待って) are stored and retrieved as units, and learners who use more of them are judged more fluent (Boers et al. 2006; Wray 2002; Wood 2010). Practicing chunks with repetition under time pressure improved fluency (De Jong & Perfetti 2011; Nation 1989, the 4/3/2 technique). **Strength: moderate.**

## 3. Speaking

Pronunciation instruction works (meta-analyses: Lee, Jang & Plonsky 2015; Saito & Plonsky 2019), with bigger effects when feedback is explicit and immediate. Shadowing helps listening and pronunciation, more for learners at a low-intermediate level (Hamada 2016; Foote & McDonough 2017 with phones). Feedback on speech by recognition software helps when it is specific (Neri et al. 2008; McCrocklin 2016). Interaction drives acquisition (Mackey & Goo 2007), but we have no conversation partner at runtime and no AI (ADR 0002), so the nearest thing is **scripted dialogues**: the app speaks one part, the learner says the other, scored on-device like Say it. Willingness to talk grows with confidence built in low-risk practice (MacIntyre et al. 1998).

**Strength: moderate** for dialogues built from chunks with spoken turns; **strong** that pronunciation practice with feedback works in general.

## 4. Reading and kanji

Seeing a word's spelling while learning it helps remember its spoken form and meaning (orthographic facilitation: Rosenthal & Ehri 2008; Ricketts, Bishop & Nation 2009). For characters, teaching components (radicals) helped L2 learners (Taft & Chung 1999), and visual-verbal mnemonics helped early kanji/hanzi learning (Kuo & Hooper 2004). Reading is not the owner's first goal (listening and conversation are), so this is a later track: kana reading first, then kanji of known words. **Strength: moderate**, low priority for this owner.

## 5. Motivation and habit

### 5.1 Habit needs a fixed cue

Habits form through repetition in a stable context; a median of 66 days in Lally et al. (2010), with a single missed day making little difference, which backs our automatic freezes. Behavior moves from goals to context cues as habits form (Wood & Neal 2007). **Implementation intentions** ("after my morning coffee, I do my lesson") have a medium-to-large effect on reaching goals across 94 studies (Gollwitzer & Sheeran 2006). **Strength: strong.**

**For us.** When the learner turns on the reminder, ask "when and after what?" and phrase the notification with their own anchor. Notifications raise engagement in the next hours but wear off if repeated mechanically (Bidargaddi et al. 2018; Yancey & Settles 2020 on Duolingo's reminders).

### 5.2 Coming back after a gap

Broken streaks make people disengage more than the lost days justify (Silverman & Barasch 2023). In a megastudy of 54 nudges with 61,000 gym members, the best-performing ideas included rewarding a return after a missed session (Milkman et al. 2021). New starts (a new week, a new month) boost goal pursuit (Dai, Milkman & Riis 2014). In a spaced repetition app, a gap also produces a pile of due reviews that makes coming back feel worse.

**For us.** After 2 or more missed days: a short welcome-back lesson, reviews capped and spread over the next days (FSRS already orders by urgency), and no guilt copy. **Strength: moderate.**

### 5.3 Feeling of progress and competence

Visible progress on meaningful work is a strong daily motivator (Amabile & Kramer 2011), people speed up as they approach a goal (Kivetz, Urminsky & Zheng 2006), and competence is a core need in self-determination theory (Ryan & Deci 2000; Ryan, Rigby & Przybylski 2006). Self-efficacy grows mostly from mastery experiences (Bandura 1977). Learners misjudge their own learning (Bjork, Dunlosky & Kornell 2013), so a real test is a better signal than a feeling. We already show coverage. A periodic **listening check-in** on unseen sentences at native speed would show real growth and give data to tune difficulty. **Strength: moderate** for the motivation side; **design choice** for the format.

### 5.4 Rewards and competition

Points, badges and leaderboards have small positive average effects (Sailer & Homner 2020), but can lower intrinsic motivation and results when they become the goal (Hanus & Fox 2015; Deci, Koestner & Ryan 1999). Choice improves intrinsic motivation (Patall, Cooper & Robinson 2008). The app stays as it is: streak, coverage, no XP or leaderboards.

## 6. Learning app design and cognitive load

Short segments, signaling the key element and removing redundant text lower cognitive load (Mayer & Moreno 2003; Mayer 2009; Sweller 1988); we already highlight the new word and keep lessons short. Mobile learning has a moderate positive effect overall (Sung, Chang & Yang 2015; Burston 2015), and much of its value is using small pieces of time. Pairing a task with something pleasant, like listening only while walking, raised gym attendance (temptation bundling: Milkman, Minson & Volpp 2014), which supports an audio-only mode for walks and commutes. **Strength: moderate** that micro-sessions and an eyes-free mode increase practice time; **weak** for direct learning gains.

## 7. What studies of real language apps found

Duolingo learners reached reading and listening scores comparable to university semesters, but speaking lagged (Loewen et al. 2019; Loewen, Isbell & Sporn 2020; Jiang et al. 2021; Jiang et al. 2024). A review of 35 Duolingo studies found motivation from gamification but also learners chasing points over learning (Shortt et al. 2023). Duolingo's own model learned per-word forgetting curves from data (Settles & Meeder 2016), the same idea as FSRS. Two lessons for us: speaking needs its own practice (we have Repeat and Say it; dialogues would add turn-taking), and motivation features must reward learning, not activity.

---

## Ranked features

Ranked by expected gain in understanding and speaking, then comfort, then cost. "Cost" is our build effort: low (days), medium (a week), high (several weeks, new content).

| # | Feature | What the learner sees | Evidence | Learning | Comfort | Cost |
|---|---|---|---|---|---|---|
| 1 | **Many voices** | Each time a word comes back, a different voice says it; 2 to 3 more voices added | Strong: Barcroft & Sommers 2005; Sommers & Barcroft 2007; HVPT meta-analyses | High | — | Low |
| 2 | **Hear the difference** | 30-second drills inside lessons: おばさん or おばあさん? きて or きって? in many voices, instant feedback | Strong: HVPT (Logan et al. 1991; Thomson 2018; Sakai & Moorman 2018); Japanese length (Tajima et al. 2008; Hirata 2004a) | High | — | Medium |
| 3 | **Native-speed ladder** | Sentences of strong words play faster as they grow strong, up to natural speed | Moderate: Griffiths 1992; Dupoux & Green 1997; Adank & Janse 2009 | High | — | Low |
| 4 | **Welcome back** | After missed days: a short lesson, a capped review pile, a kind message | Moderate: Silverman & Barasch 2023; Milkman et al. 2021; Lally et al. 2010 | Medium | High | Low |
| 5 | **Habit plan** | When setting the reminder: "When and after what?" The reminder uses that anchor | Strong: Gollwitzer & Sheeran 2006; Wood & Neal 2007; Lally et al. 2010 | Medium (more days practiced) | Medium | Low |
| 6 | **Hands-free mode** | Audio-only review for walks: hear, answer out loud, hear the answer. No screen | Moderate to weak: production effect (MacLeod et al. 2010); retrieval (Karpicke & Roediger 2008); temptation bundling (Milkman et al. 2014) | Medium | Very high | High |
| 7 | **Podcast with a purpose** | 2 questions before an episode, a check after, a second listen; its unknown words taught first | Moderate: Pan & Carpenter 2023; Vandergrift & Tafaghodtari 2010; Vidal 2011; Chang & Read 2006 | Medium | Medium | Medium |
| 8 | **Phrases and mini-dialogues** | Everyday phrases, then short dialogues where the app says one line and you say the next | Moderate: Boers et al. 2006; De Jong & Perfetti 2011; Mackey & Goo 2007 | High for speaking | — | High (content) |
| 9 | **Auto-tune to ~85%** (already planned in M8) | Nothing visible: lessons get a bit easier or harder from your real answers | Moderate: Wilson et al. 2019; Bjork & Bjork 2011 | Medium | Medium | Low |
| 10 | **Pitch lines** | After the reveal, a thin line over the sentence shows high and low pitch | Moderate: Hirata 2004b; Motohashi-Saigo & Hardison 2009 | Low to medium | — | Low |
| 11 | **Listening check-in** | Every 2 weeks, 10 unseen sentences at native speed; a chart of how much you understand | Moderate/design: Amabile & Kramer 2011; Bandura 1977; Bjork et al. 2013 | Low (it measures) | Medium | Medium |
| 12 | **Evening mini-review** | An optional 2-minute review offered in the evening | Weak to moderate: Mazza et al. 2016 | Low to medium | Low | Low |
| 13 | **Kana, then kanji** | An optional reading track for words you already know by ear | Moderate: Rosenthal & Ehri 2008; Taft & Chung 1999 | Medium (reading) | — | High |

### What we recommend not to build

- **XP, leagues, leaderboards, badges.** Small average gains, risk of chasing points (Hanus & Fox 2015; Shortt et al. 2023; Deci et al. 1999).
- **Picture flashcards or keyword mnemonics as the default.** Weak or short-lived gains (Carpenter & Olson 2012; Wang & Thomas 1995).
- **An AI conversation partner.** Needs a runtime model, against ADR 0002; scripted dialogues (#8) get most of the benefit locally.
- **Always-on translations under the audio.** Hurts listening practice; the reveal-after-listening rule stays.

### When a feature is picked

Its learning rules go into the table "Every lesson rule against the literature" in [`practice-and-repetition.md`](practice-and-repetition.md), with the numbers that are design choices marked as such.

---

## References

Sources already listed in `practice-and-repetition.md` (Karpicke & Roediger 2008, Wilson et al. 2019, Bjork & Bjork 2011, and others) are not repeated here.

- Adank, P., & Janse, E. (2009). Perceptual learning of time-compressed and natural fast speech. *Journal of the Acoustical Society of America*, 126(5), 2649-2659.
- Amabile, T., & Kramer, S. (2011). *The progress principle*. Harvard Business Review Press.
- Bandura, A. (1977). Self-efficacy: Toward a unifying theory of behavioral change. *Psychological Review*, 84(2), 191-215.
- Barcroft, J., & Sommers, M. S. (2005). Effects of acoustic variability on second language vocabulary learning. *Studies in Second Language Acquisition*, 27(3), 387-414.
- Bidargaddi, N., Almirall, D., Murphy, S., Nahum-Shani, I., et al. (2018). To prompt or not to prompt? A microrandomized trial of time-varying push notifications to increase proximal engagement with a mobile health app. *JMIR mHealth and uHealth*, 6(11), e10123.
- Bjork, R. A., Dunlosky, J., & Kornell, N. (2013). Self-regulated learning: Beliefs, techniques, and illusions. *Annual Review of Psychology*, 64, 417-444.
- Boers, F., Eyckmans, J., Kappel, J., Stengers, H., & Demecheleer, M. (2006). Formulaic sequences and perceived oral proficiency: Putting a lexical approach to the test. *Language Teaching Research*, 10(3), 245-261.
- Brown, J. D., & Kondo-Brown, K. (Eds.) (2006). *Perspectives on teaching connected speech to second language speakers*. University of Hawai'i.
- Burston, J. (2015). Twenty years of MALL project implementation: A meta-analysis of learning outcomes. *ReCALL*, 27(1), 4-20.
- Carpenter, S. K., & Olson, K. M. (2012). Are pictures good for learning new vocabulary in a foreign language? Only if you think they are not. *Journal of Experimental Psychology: Learning, Memory, and Cognition*, 38(1), 92-101.
- Carpenter, S. K., & Toftness, A. R. (2017). The effect of prequestions on learning from video presentations. *Journal of Applied Research in Memory and Cognition*, 6(1), 104-109.
- Chang, A. C.-S., & Millett, S. (2014). The effect of extensive listening on developing L2 listening fluency: Some hard evidence. *ELT Journal*, 68(1), 31-40.
- Chang, A. C.-S., & Read, J. (2006). The effects of listening support on the listening performance of EFL learners. *TESOL Quarterly*, 40(2), 375-397.
- Cutler, A., & Otake, T. (1994). Mora or phoneme? Further evidence for language-specific listening. *Journal of Memory and Language*, 33(6), 824-844.
- Dai, H., Milkman, K. L., & Riis, J. (2014). The fresh start effect: Temporal landmarks motivate aspirational behavior. *Management Science*, 60(10), 2563-2582.
- De Jong, N., & Perfetti, C. A. (2011). Fluency training in the ESL classroom: An experimental study of fluency development and proceduralization. *Language Learning*, 61(2), 533-568.
- Deci, E. L., Koestner, R., & Ryan, R. M. (1999). A meta-analytic review of experiments examining the effects of extrinsic rewards on intrinsic motivation. *Psychological Bulletin*, 125(6), 627-668.
- Dupoux, E., & Green, K. (1997). Perceptual adjustment to highly compressed speech: Effects of talker and rate changes. *Journal of Experimental Psychology: Human Perception and Performance*, 23(3), 914-927.
- Field, J. (2008). *Listening in the language classroom*. Cambridge University Press.
- Foote, J. A., & McDonough, K. (2017). Using shadowing with mobile technology to improve L2 pronunciation. *Journal of Second Language Pronunciation*, 3(1), 34-56.
- Goh, C. C. M. (2000). A cognitive perspective on language learners' listening comprehension problems. *System*, 28(1), 55-75.
- Gollwitzer, P. M., & Sheeran, P. (2006). Implementation intentions and goal achievement: A meta-analysis of effects and processes. *Advances in Experimental Social Psychology*, 38, 69-119.
- Griffiths, R. (1992). Speech rate and listening comprehension: Further evidence of the relationship. *TESOL Quarterly*, 26(2), 385-390.
- Hamada, Y. (2016). Shadowing: Who benefits and how? Uncovering a booming EFL teaching technique for listening comprehension. *Language Teaching Research*, 20(1), 35-52.
- Hanus, M. D., & Fox, J. (2015). Assessing the effects of gamification in the classroom: A longitudinal study on intrinsic motivation, social comparison, satisfaction, effort, and academic performance. *Computers & Education*, 80, 152-161.
- Hirata, Y. (2004a). Training native English speakers to perceive Japanese length contrasts in word versus sentence contexts. *Journal of the Acoustical Society of America*, 116(4), 2384-2394.
- Hirata, Y. (2004b). Computer assisted pronunciation training for native English speakers learning Japanese pitch and durational contrasts. *Computer Assisted Language Learning*, 17(3-4), 357-376.
- Jiang, X., Rollinson, J., Plonsky, L., Gustafson, E., & Pajak, B. (2021). Evaluating the reading and listening outcomes of beginning-level Duolingo courses. *Foreign Language Annals*, 54(4), 974-1002.
- Jiang, X., Peters, R., Plonsky, L., & Pajak, B. (2024). The effectiveness of Duolingo in developing receptive and productive language knowledge and proficiency. *Language Learning & Technology*, 28(1).
- Kivetz, R., Urminsky, O., & Zheng, Y. (2006). The goal-gradient hypothesis resurrected: Purchase acceleration, illusionary goal progress, and customer retention. *Journal of Marketing Research*, 43(1), 39-58.
- Kuo, M.-L. A., & Hooper, S. (2004). The effects of visual and verbal coding mnemonics on learning Chinese characters in computer-based instruction. *Educational Technology Research and Development*, 52(3), 23-34.
- Lally, P., van Jaarsveld, C. H. M., Potts, H. W. W., & Wardle, J. (2010). How are habits formed: Modelling habit formation in the real world. *European Journal of Social Psychology*, 40(6), 998-1009.
- Lee, J., Jang, J., & Plonsky, L. (2015). The effectiveness of second language pronunciation instruction: A meta-analysis. *Applied Linguistics*, 36(3), 345-366.
- Loewen, S., Crowther, D., Isbell, D. R., Kim, K. M., Maloney, J., Miller, Z. F., & Rawal, H. (2019). Mobile-assisted language learning: A Duolingo case study. *ReCALL*, 31(3), 293-311.
- Loewen, S., Isbell, D. R., & Sporn, Z. (2020). The effectiveness of app-based language instruction for developing receptive linguistic knowledge and oral communicative ability. *Foreign Language Annals*, 53(2), 209-233.
- Logan, J. S., Lively, S. E., & Pisoni, D. B. (1991). Training Japanese listeners to identify English /r/ and /l/: A first report. *Journal of the Acoustical Society of America*, 89(2), 874-886.
- MacIntyre, P. D., Clément, R., Dörnyei, Z., & Noels, K. A. (1998). Conceptualizing willingness to communicate in a L2. *The Modern Language Journal*, 82(4), 545-562.
- Mackey, A., & Goo, J. (2007). Interaction research in SLA: A meta-analysis and research synthesis. In A. Mackey (Ed.), *Conversational interaction in second language acquisition* (pp. 407-452). Oxford University Press.
- MacLeod, C. M., Gopie, N., Hourihan, K. L., Neary, K. R., & Ozubko, J. D. (2010). The production effect: Delineation of a phenomenon. *Journal of Experimental Psychology: Learning, Memory, and Cognition*, 36(3), 671-685.
- Mayer, R. E. (2009). *Multimedia learning* (2nd ed.). Cambridge University Press.
- Mayer, R. E., & Moreno, R. (2003). Nine ways to reduce cognitive load in multimedia learning. *Educational Psychologist*, 38(1), 43-52.
- Mazza, S., Gerbier, E., Gustin, M.-P., Kasikci, Z., Koenig, O., Toppino, T. C., & Magnin, M. (2016). Relearn faster and retain longer: Along with practice, sleep makes perfect. *Psychological Science*, 27(10), 1321-1330.
- McCrocklin, S. M. (2016). Pronunciation learner autonomy: The potential of automatic speech recognition. *System*, 57, 25-42.
- Milkman, K. L., Minson, J. A., & Volpp, K. G. M. (2014). Holding the Hunger Games hostage at the gym: An evaluation of temptation bundling. *Management Science*, 60(2), 283-299.
- Milkman, K. L., Gromet, D., Ho, H., et al. (2021). Megastudies improve the impact of applied behavioural science. *Nature*, 600, 478-483.
- Montero Perez, M., Van den Noortgate, W., & Desmet, P. (2013). Captioned video for L2 listening and vocabulary learning: A meta-analysis. *System*, 41(3), 720-739.
- Motohashi-Saigo, M., & Hardison, D. M. (2009). Acquisition of L2 Japanese geminates: Training with waveform displays. *Language Learning & Technology*, 13(2), 29-47.
- Nation, P. (1989). Improving speaking fluency. *System*, 17(3), 377-384.
- Neri, A., Mich, O., Gerosa, M., & Giuliani, D. (2008). The effectiveness of computer assisted pronunciation training for foreign language learning by children. *Computer Assisted Language Learning*, 21(5), 393-408.
- Pan, S. C., & Carpenter, S. K. (2023). Prequestioning and pretesting effects: A review of empirical research, theoretical perspectives, and implications for educational practice. *Educational Psychology Review*, 35, 97.
- Patall, E. A., Cooper, H., & Robinson, J. C. (2008). The effects of choice on intrinsic motivation and related outcomes: A meta-analysis of research findings. *Psychological Bulletin*, 134(2), 270-300.
- Peters, E., & Webb, S. (2018). Incidental vocabulary acquisition through viewing L2 television and factors that affect learning. *Studies in Second Language Acquisition*, 40(3), 551-577.
- Richland, L. E., Kornell, N., & Kao, L. S. (2009). The pretesting effect: Do unsuccessful retrieval attempts enhance learning? *Journal of Experimental Psychology: Applied*, 15(3), 243-257.
- Ricketts, J., Bishop, D. V. M., & Nation, K. (2009). Orthographic facilitation in oral vocabulary acquisition. *Quarterly Journal of Experimental Psychology*, 62(10), 1948-1966.
- Rosenthal, J., & Ehri, L. C. (2008). The mnemonic value of orthography for vocabulary learning. *Journal of Educational Psychology*, 100(1), 175-191.
- Ryan, R. M., & Deci, E. L. (2000). Self-determination theory and the facilitation of intrinsic motivation, social development, and well-being. *American Psychologist*, 55(1), 68-78.
- Ryan, R. M., Rigby, C. S., & Przybylski, A. (2006). The motivational pull of video games: A self-determination theory approach. *Motivation and Emotion*, 30(4), 344-360.
- Sailer, M., & Homner, L. (2020). The gamification of learning: A meta-analysis. *Educational Psychology Review*, 32(1), 77-112.
- Saito, K., & Plonsky, L. (2019). Effects of second language pronunciation teaching revisited: A proposed measurement framework and meta-analysis. *Language Learning*, 69(3), 652-708.
- Sakai, M., & Moorman, C. (2018). Can perception training improve the production of second language phonemes? A meta-analytic review of 25 years of perception training research. *Applied Psycholinguistics*, 39(1), 187-224.
- Settles, B., & Meeder, B. (2016). A trainable spaced repetition model for language learning. *Proceedings of ACL 2016*, 1848-1858.
- Shortt, M., Tilak, S., Kuznetcova, I., Martens, B., & Akinkuolie, B. (2023). Gamification in mobile-assisted language learning: A systematic review of Duolingo literature from public release of 2012 to early 2020. *Computer Assisted Language Learning*, 36(3), 517-554.
- Silverman, J., & Barasch, A. (2023). On or off track: How (broken) streaks affect consumer decisions. *Journal of Consumer Research*, 49(6).
- Sommers, M. S., & Barcroft, J. (2007). An integrated account of the effects of acoustic variability in first language and second language: Evidence from amplitude, fundamental frequency, and speaking rate variability. *Applied Psycholinguistics*, 28(2), 231-249.
- Sung, Y.-T., Chang, K.-E., & Yang, J.-M. (2015). How effective are mobile devices for language learning? A meta-analysis. *Educational Research Review*, 16, 68-84.
- Sweller, J. (1988). Cognitive load during problem solving: Effects on learning. *Cognitive Science*, 12(2), 257-285.
- Taft, M., & Chung, K. (1999). Using radicals in teaching Chinese characters to second language learners. *Psychologia*, 42(4), 243-251.
- Tajima, K., Kato, H., Rothwell, A., Akahane-Yamada, R., & Munhall, K. G. (2008). Training English listeners to perceive phonemic length contrasts in Japanese. *Journal of the Acoustical Society of America*, 123(1), 397-413.
- Thomson, R. I. (2018). High variability [pronunciation] training (HVPT): A proven technique about which every language teacher and learner ought to know. *Journal of Second Language Pronunciation*, 4(2), 208-231.
- Uchihara, T., Karas, M., & Thomson, R. I. (2024). Does perceptual high variability phonetic training improve L2 speech production? A meta-analysis of perception-production connection. *Applied Psycholinguistics*, 45(3).
- Vandergrift, L., & Goh, C. C. M. (2012). *Teaching and learning second language listening: Metacognition in action*. Routledge.
- Vandergrift, L., & Tafaghodtari, M. H. (2010). Teaching L2 learners how to listen does make a difference: An empirical study. *Language Learning*, 60(2), 470-497.
- Vidal, K. (2011). A comparison of the effects of reading and listening on incidental vocabulary acquisition. *Language Learning*, 61(1), 219-258.
- Wang, A. Y., & Thomas, M. H. (1995). Effect of keywords on long-term retention: Help or hindrance? *Journal of Educational Psychology*, 87(3), 468-475.
- Webb, S., & Chang, A. C.-S. (2012). Vocabulary learning through assisted and unassisted repeated reading. *Canadian Modern Language Review*, 68(3), 267-290.
- Winke, P., Gass, S., & Sydorenko, T. (2010). The effects of captioning videos used for foreign language listening activities. *Language Learning & Technology*, 14(1), 65-86.
- Wood, D. (2010). *Formulaic language and second language speech fluency*. Continuum.
- Wood, W., & Neal, D. T. (2007). A new look at habits and the habit-goal interface. *Psychological Review*, 114(4), 843-863.
- Wray, A. (2002). *Formulaic language and the lexicon*. Cambridge University Press.
- Yancey, K. P., & Settles, B. (2020). A sleeping, recovering bandit algorithm for optimizing recurring notifications. *Proceedings of KDD 2020*, 3008-3016.
- High variability phonetic training (HVPT): A meta-analysis of L2 perceptual training studies (2025). *Studies in Second Language Acquisition*, first view. https://www.cambridge.org/core/product/6ABB8C1F32D88D53EA8D05A4565E76F6

Findings are summarized from memory of the papers and checked against their abstracts where possible; volume and page numbers marked without pages, and any number taken from this file, should be checked against the original before it becomes a rule.

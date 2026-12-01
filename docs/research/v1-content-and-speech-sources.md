# v1 content and speech sources

Research for ticket #2 (open research listed in the v1 spec, issue #1). It covers five questions: the spoken frequency list, openly licensed native audio, VOICEVOX terms, Android on-device Japanese speech recognition, and the dictionary.

Method: every claim below points to a primary source (official site, license text, source repository, Android reference). Where a source could not be fetched through the build sandbox's network proxy, the doc says so instead of guessing. Researched on 2026-11-30.

Hosts that were **not reachable** from the sandbox: `opus.nlpl.eu` and `object.pouta.csc.fi` (OpenSubtitles/OPUS), `downloads.tatoeba.org` and `api.tatoeba.org` (Tatoeba exports and API), `github.com` HTML pages for some repos, the 春日部つむぎ and VIRVOX terms pages, and `commonvoice.mozilla.org` (JavaScript only). Facts that depend on them are marked as unverified.

---

## 1. Spoken Japanese frequency list

### Requirements

- Spoken (or close to spoken) Japanese, lemma level, with readings (given or derivable with Sudachi).
- A license that lets us ship a derived list (rank, lemma, reading, frequency share) inside an MIT app. Attribution and CC BY-SA are fine (the dictionary is CC BY-SA already, see section 5).

### Candidates

| Source | Register | Lemmas | Redistribution of derived data | Verdict |
|---|---|---|---|---|
| **TUBELEX-JA** (NAIST) | YouTube subtitles (spontaneous and scripted speech), 100k videos | Yes (UniDic lemma + majority POS) | Repo under BSD-3-Clause; no separate data license stated | **Chosen** |
| wordfreq `ja` | Mix: Wikipedia, subtitles, web, Twitter, Reddit | No (MeCab/ipadic surface tokens) | CC BY-SA 4.0 | Fallback |
| OpenSubtitles 2018 `ja` (OPUS) | Film/TV subtitles, many translated | No (raw text) | "Unknown" license; asks for a link to opensubtitles.org | Rejected |
| hermitdave FrequencyWords `ja` | OpenSubtitles | No, and tokenization is broken | CC BY-SA 4.0 | Rejected |
| CEJC vocabulary list (NINJAL) | Everyday conversation (gold standard) | Yes | **No redistribution** | Rejected for shipping |
| CSJ frequency list (NINJAL) | Monologue / lectures | Yes | **No redistribution** | Rejected for shipping |
| BCCWJ frequency list (NINJAL) | Written (some web registers) | Yes | **No redistribution** | Rejected |
| jpdb.io lists | Mixed media | Partly | No license found | Rejected |

### Findings

**TUBELEX-JA.**
- TUBELEX is a multilingual YouTube subtitle corpus that includes Japanese. Its stated aim is approximating "everyday language exposure", "often better than" written corpora, Wikipedia or film subtitle corpora such as OpenSubtitles. Source: https://github.com/naist-nlp/tubelex (README).
- It ships a lemma variant for Japanese, `tubelex-ja-lemma-pos.tsv.xz`, with the majority POS per lemma. Columns: `word`, `count`, `videos`, `channels`, per-category counts, and a final `[TOTAL]` row. Source: https://github.com/naist-nlp/tubelex (README, "Word Frequency Lists").
- The Japanese corpus has 100,754 subtitle files and 163.4M tokens. Source: https://aclanthology.org/2025.coling-main.641.pdf (Table 1).
- On Japanese word familiarity, TUBELEX correlates better than CSJ, LaboroTVSpeech, wordfreq and OpenSubtitles (Pearson r: TUBELEX-lemma 0.637, LaboroTV 0.565, CSJ 0.523, wordfreq 0.522, OpenSubtitles 0.314). Lexical complexity shows the same ordering. Source: https://aclanthology.org/2025.coling-main.641.pdf (Tables 4 and 5).
- I downloaded `https://raw.githubusercontent.com/naist-nlp/tubelex/main/frequencies/tubelex-ja-lemma-pos.tsv.xz` (3.5 MB) and inspected it:
  - 337,757 lemma rows, with 165,937,400 total tokens in the `[TOTAL]` row.
  - The top lemmas look like conversational speech: の, て, だ, と, に, は, が, た, を, 為る, ます, です, ね, も, か, 言う, 居る, 有る, …, よ, けれど, 思う, あの (filler), 一寸 (ちょっと), 遣る (やる).
  - Token coverage I computed from the file, including particles and the `<num>` bucket: top 500 lemmas 77.0%, top 1,000 82.0%, top 2,000 86.9%, top 3,000 89.6%, top 5,000 92.5%. So the ~2,000-word target is reasonable.
- Lemmas are **UniDic lemma forms** (語彙素). These are often rare kanji spellings: 此れ (これ), 為る (する), 居る (いる), 一寸 (ちょっと), 遣る (やる). The file has **no reading column**, and some lemmas merge forms. The pipeline must map each lemma to the learner-facing spelling and a reading. Option A: re-tokenize with Sudachi and use its `normalized_form` and `reading_form`. Option B: match JMdict entries by kanji and kana. (Observed in the downloaded file; README "Word Frequency Lists".)
- License:
  - The repository's only license file is BSD-3-Clause ("Copyright (c) 2022-4, Adam Nohejl"): https://raw.githubusercontent.com/naist-nlp/tubelex/main/LICENSE.
  - Neither the README nor the paper names a separate license for the frequency lists. The paper only says they are "freely available online": https://aclanthology.org/2025.coling-main.641.pdf.
  - BSD-3 lets us redistribute in binary form if we reproduce the copyright notice and license text in the documentation. That fits the credits screen.
- The full subtitle text cannot be published for copyright reasons, so only frequency lists and models are released: https://github.com/naist-nlp/tubelex (README). We would ship only counts and ranks, never subtitle text.

**wordfreq.**
- Data files may be redistributed under CC BY-SA 4.0. Japanese draws on Wikipedia, subtitles (OPUS OpenSubtitles 2018), web (OSCAR), Twitter and Reddit, and is tokenized with MeCab + ipadic. Source: https://raw.githubusercontent.com/rspeer/wordfreq/master/README.md ("Sources and supported languages", "License").
- The data is frozen as a snapshot through about 2021 and will not be updated: https://raw.githubusercontent.com/rspeer/wordfreq/master/SUNSET.md.
- The author argues that a CSV export does not carry the attribution CC BY-SA needs. That is a request, not an extra license term. If we use it, the bundle must carry the attribution and the CC BY-SA notice: https://raw.githubusercontent.com/rspeer/wordfreq/master/README.md ("Can I convert wordfreq to a more convenient form…").
- It is less "spoken" than TUBELEX, because written registers are mixed in.

**OpenSubtitles / OPUS.**
- The OPUS site was not reachable. The HuggingFace loader for the same corpus lists the license as "unknown" and says: "If you use the OpenSubtitle corpus: Please, add a link to http://www.opensubtitles.org/ to your website and to your reports". Source: https://huggingface.co/datasets/Helsinki-NLP/open_subtitles/blob/main/open_subtitles.py. The legacy OPUS page has the same request plus a citation: https://opus.nlpl.eu/legacy/OpenSubtitles-v2012.php.
- Japanese in OpenSubtitles2018: 3.5K subtitle files, 3.2M sentences, 23.7M tokens. Source: https://aclanthology.org/L18-1275.pdf (Table 1). That is about 7× smaller than TUBELEX-JA, and it correlates worst with familiarity (see above).
- hermitdave's OpenSubtitles-derived list (content CC BY-SA 4.0, https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/README.md) is unusable for Japanese.
  - The 2018 `ja_full.txt` has dropped most kana, so tokens are stems like 言, 行, 分か.
  - The 2016 `ja_50k.txt` is split by character (い, の, は, て…).
  - Checked by downloading `content/2018/ja/ja_full.txt` and `content/2016/ja/ja_50k.txt` from `raw.githubusercontent.com/hermitdave/FrequencyWords/master/`.

**NINJAL lists (CEJC, CSJ, BCCWJ).** They are the best curated spoken data, but none can be redistributed:
- CEJC short-unit vocabulary list: free for research and education, "再配布は不可", commercial use "要相談". It has lemma, lemma reading, POS and pmw: https://www2.ninjal.ac.jp/conversation/cejc/data/0_CEJC短単位語彙表と語数表の解説_ver202209.pdf (section 7). Note: the PDF could not be downloaded directly; it was read through a fetch tool.
- CSJ frequency list: "再配布は不可". The repository record is tagged CC BY-NC-SA 3.0: https://repository.ninjal.ac.jp/record/3279/files/CSJ_frequencylist_manual_ver201803.pdf.
- BCCWJ frequency list: "再配布は不可". It is a written-language corpus: https://clrd.ninjal.ac.jp/bccwj/data-files/frequency-list/BCCWJ_frequencylist_manual_ver1_0.pdf.
- NINJAL's general policy defaults downloadable datasets to CC BY 4.0, but the lists above have their own individual terms: https://www.ninjal.ac.jp/ninjal_wp/wp-content/uploads/2022/05/license-policy-cpcr20220401.pdf.

**jpdb.** No license statement was found for jpdb-derived frequency lists. Community lists (https://github.com/MarvNC/jpdb-freq-list) are scraped from jpdb.io. Not usable.

**Sudachi** (tokenizer for the pipeline): SudachiDict and Sudachi are Apache-2.0, and SudachiDict includes UniDic and part of NEologd. Sources: https://raw.githubusercontent.com/WorksApplications/SudachiDict/develop/README.md and https://raw.githubusercontent.com/WorksApplications/Sudachi/develop/README.md.

**Decision:** Use **TUBELEX-JA, lemma variant** (`tubelex-ja-lemma-pos.tsv.xz`, unidic-lite segmentation) as the spoken frequency list.
- The pipeline maps each UniDic lemma to a learner-facing form and a reading with Sudachi and JMdict.
- It drops particles, auxiliaries, `<num>` and proper nouns from the *teachable* list, but keeps them in the coverage denominator.
- It ships only rank, lemma, reading and frequency share, credited under BSD-3-Clause. Before release, ask the author to confirm in writing that the BSD-3 license covers the frequency files.
- **Fallback:** wordfreq `ja` (CC BY-SA 4.0), lemmatized with Sudachi, with CC BY-SA attribution in the credits.

**Open risks:**
- (a) TUBELEX has no explicit data license beyond the repository's BSD-3 file. Mitigation: get written confirmation from Adam Nohejl.
- (b) UniDic lemma ≠ Sudachi lemma ≠ JMdict headword, so the mapping needs a hand-checked exceptions file for the top ~2,000.
- (c) YouTube register skews toward how-to and entertainment narration. Per-category counts could be used to down-weight some categories.
- (d) CEJC could validate the list offline (research use is free), but CEJC-derived numbers must never ship.

---

## 2. Openly licensed native audio

### Tatoeba

- Audio export: `https://downloads.tatoeba.org/exports/sentences_with_audio.tar.bz2`. Columns: sentence id, audio id, username, license, attribution URL. Single file: `https://tatoeba.org/audio/download/<audio id>`. The contributor chooses the license, and **"If the license field is empty, you may not reuse the audio outside the Tatoeba project."** Source: https://tatoeba.org/en/downloads.
- Sentence text is CC BY 2.0 FR, part of it is CC0 1.0, and the Tanaka Corpus sentences are public domain: https://tatoeba.org/en/downloads.
- Licenses a speaker can choose: CC BY, CC BY-SA, CC BY-NC, or none: https://en.wikipedia.org/wiki/Tatoeba (secondary source; the export file is the authority).
- **Japanese sentences with audio: 6,332** (Tatoeba's Japanese audio index, which shows only the latest 1,000): https://tatoeba.org/en/audio/index/jpn?page=1.
- Licenses of the Japanese contributors visible on that page:

  | Contributor | Recordings | License | Source |
  |---|---|---|---|
  | yomi | 616 | CC BY-NC 4.0 (not usable) | https://tatoeba.org/en/audio/of/yomi |
  | Soukai | 272 | none (not usable) | https://tatoeba.org/en/audio/of/Soukai |
  | CVjpn3 | 256 | none (not usable) | https://tatoeba.org/en/audio/of/CVjpn3 |
  | fal | 27 | CC BY 4.0 (usable with attribution) | https://tatoeba.org/en/audio/of/fal |

- The export and API hosts were blocked, so the **exact count of permissively licensed Japanese recordings could not be computed**. The sample suggests it is small: well under the 6,332 total, probably hundreds rather than thousands.
- How to filter in the pipeline:
  1. Join `sentences_with_audio.csv` with the Japanese sentence ids from `per_language/jpn/jpn_sentences.tsv.bz2`.
  2. Keep rows whose `license` is `CC BY 4.0`, `CC BY-SA 4.0` or `CC0`. Drop empty, `CC BY-NC*` and `CC BY-NC-ND*`.
  3. Store username, license and attribution URL per clip.
- CC BY-SA clips are fine, but the shipped clip (and any transcode of it) stays CC BY-SA.

### Mozilla Common Voice (Japanese)

- Data is CC0 1.0, and users must agree "to not attempt to determine the identity of speakers": https://huggingface.co/datasets/mozilla-foundation/common_voice_11_0/blame/main/README.md (the official site needs JavaScript and could not be read).
- Downloads now go through the Mozilla Data Collective: https://raw.githubusercontent.com/common-voice/cv-dataset/main/README.md.
- Japanese in Scripted Speech v27.0 (2026-09-11): 726 h total, 372.6 h validated, 585,330 clips, 7,852 speakers, 44,606 validated sentences, average clip 4.5 s. Source: https://raw.githubusercontent.com/common-voice/cv-dataset/main/datasets/scripted-speech/cv-corpus-27.0-2026-09-11.json.
- Usability:
  - CC0 makes it legally easy.
  - But these are read sentences from Common Voice's own text pool, not ours. We could use them only for sentences we take *from* that pool (or that match exactly), filtered by validation votes.
  - Recording quality varies widely by volunteer and microphone.
  - Worth one pipeline step: match our i+1 sentence candidates to validated CV sentences and pick the clip with the most up-votes.

### JSUT / JVS

- JSUT: "Re-distribution is not permitted". Commercial use only by contacting University of Tokyo TLO: https://sites.google.com/site/shinnosuketakamichi/publication/jsut.
- JVS: "Re-distribution is not permited": https://sites.google.com/site/shinnosuketakamichi/research-topics/jvs_corpus.
- Neither can ship inside the APK.

### Kokoro

Kokoro is a TTS model (Apache-2.0 weights), not a corpus of native audio. It is covered in section 3.

**Decision:**
- Native audio comes from **Tatoeba clips licensed CC BY / CC BY-SA / CC0** (filtered by the export's license column, credited per clip) and **Common Voice ja (CC0)** where the exact sentence exists, with validated votes and a manual listen.
- Everything else uses TTS (section 3).
- JSUT, JVS and NC or unlicensed Tatoeba clips are excluded.

**Open risks:**
- (a) The permissive Tatoeba Japanese count is unmeasured and likely small. Measure it in the first pipeline run.
- (b) Common Voice sentence overlap with our i+1 sentences may be low, and clip quality is uneven.
- (c) CC BY-SA audio must keep its license and attribution in the bundle's credits table.
- (d) Common Voice's no-identification term means we must not show speaker metadata beyond what's needed.

---

## 3. VOICEVOX and local TTS

### Licenses of the software

- **VOICEVOX ENGINE**: dual-licensed, LGPL v3 or a separate license (from Hiroshiba) that does not require publishing source: https://raw.githubusercontent.com/VOICEVOX/voicevox_engine/master/LICENSE.
- **VOICEVOX CORE**: source and build outputs are MIT (prebuilt cores before 0.16 had a different license): https://raw.githubusercontent.com/VOICEVOX/voicevox_core/main/README.md.
- **VOICEVOX app terms**:
  - "商用・非商用問わず利用することができます".
  - Generated audio must follow each voice library's terms.
  - Credit is required: "VOICEVOX を利用したことがわかるクレジット表記が必要".
  - Redistributing the software without permission is prohibited.

  Source: https://voicevox.hiroshiba.jp/term/.
- **Voice models (VVM) terms** (VOICEVOX 音声モデル 利用規約):
  1. Commercial and non-commercial use is allowed.
  2. The models can be bundled into an application.
  3. Generated audio follows each voice library's terms.
  4. When you let others use generated audio, you must oblige them to follow items 3 and 4.

  A VOICEVOX credit is required. Source: https://raw.githubusercontent.com/VOICEVOX/voicevox_vvm/main/TERMS.txt.

  For us, the engine runs only at build time, so we never redistribute VOICEVOX itself. But because of item 4, **the generated audio in the repo and APK cannot be relicensed under MIT**. It must be labelled "generated with VOICEVOX; use subject to VOICEVOX and the character's terms".

### Per-character terms

All from https://raw.githubusercontent.com/VOICEVOX/voicevox_vvm/main/TERMS.txt, which links each character's own terms. The credit string is always `VOICEVOX:<name>`.

**Safe for a free open-source app** (commercial and non-commercial use allowed with the credit, no extra condition):
- 四国めたん, ずんだもん, 九州そら, 東北ずん子, 東北きりたん, 東北イタコ, 中国うさぎ, 中部つるぎ, あんこもん. All follow https://zunko.jp/con_ongen_kiyaku.html.
- 春日部つむぎ (https://tsumugi-official.studio.site/rule, page could not be read: verify).
- 波音リツ (http://canon-voice.com/kiyaku.html).
- 玄野武宏, 白上虎太郎, 雀松朱司, 麒ヶ島宗麟, 黒沢冴白 (https://www.virvoxproject.com/voicevoxの利用規約, page could not be read: verify).
- 冥鳴ひまり, 剣崎雌雄, WhiteCUL, ちび式じい, 櫻歌ミコ, 小夜/SAYO, ナースロボ＿タイプＴ, †聖騎士 紅桜†, 春歌ナナ, 猫使アル, 猫使ビィ, 栗田まろん, あいえるたん, 満別花丸, 琴詠ニア, 離途, 夜語トバリ, 暁記ミタマ, 里石ユカ（つぼみ）, ブイブイ・コバコ, VOICEVOX Nemo (credit "VOICEVOX Nemo").

**Avoid** (extra conditions):
- 青山龍星, 後鬼: prior confirmation needed if a company is involved.
- もち子さん: excludes 音声作品・音声素材・ゲーム作品等, needs company confirmation, credit "VOICEVOX:もち子(cv 明日葉よもぎ)".
- No.7, ユーレイちゃん: non-commercial only.
- Voidoll: corporate use needs inquiry.
- ぞん子: commercial use needs inquiry.

**Zunko-family terms** (https://zunko.jp/con_ongen_kiyaku.html):
- The credit example is "VOICEVOX:ずんだもん、VOICEVOX:四国めたん". In an app, the credit goes somewhere findable such as an about/credits screen.
- Commercial use without credit costs ¥400,000 per character.
- Prohibited uses include political and religious activity, fake or misleading content, and 情報商材 (get-rich-quick info products). None of these conflicts with a learning app.

**Recommended v1 voice set** (natural adult voices, male and female, user story 19):
- Female: 四国めたん (ノーマル), 春日部つむぎ, 冥鳴ひまり, 九州そら (ノーマル).
- Male: 玄野武宏, 白上虎太郎, 雀松朱司.
- Avoid heavily stylized voices (ずんだもん's childlike style, 剣崎雌雄, etc.) as primary voices for listening practice.

**Credit string format** (in the credits screen and in a `CREDITS` file next to the audio): one line per voice used, exactly `VOICEVOX:四国めたん`, `VOICEVOX:玄野武宏`, and so on, plus a general "Audio generated with VOICEVOX (https://voicevox.hiroshiba.jp/)".

### Alternative local TTS with clear licenses

- **Kokoro-82M**: Apache-2.0 weights, trained only on permissive or non-copyrighted audio: https://huggingface.co/hexgrad/Kokoro-82M.
  - Japanese voices: jf_alpha (C+), jf_gongitsune (C), jf_nezumi (C-), jf_tebukuro (C), jm_kumo (C-). Four of them derive from CC BY Koniwa sources: https://huggingface.co/hexgrad/Kokoro-82M/blob/main/VOICES.md.
  - The Japanese G2P (misaki) uses pyopenjtalk with UniDic: https://raw.githubusercontent.com/hexgrad/misaki/main/README.md.
  - Cleanest license, but grades C/C+ (only one male voice) are lower quality than VOICEVOX.
- **Style-Bert-VITS2**: code AGPL-3.0 (part LGPL-3.0). Default models have their own terms of use: https://raw.githubusercontent.com/litagin02/Style-Bert-VITS2/master/README.md. AGPL is irrelevant for build-time-only use, but every model's terms must be checked one by one. Not recommended for v1.

**Decision:** Use **VOICEVOX at build time** (engine or CORE, run in the pipeline), with the 7-voice set above, all from the "no extra condition" group.
- Ship one `VOICEVOX:<name>` line per voice in the in-app credits and a `CREDITS` file.
- Mark the audio directory as **not MIT**, with a note pointing to the VOICEVOX and character terms (VVM item 4).
- Fallback TTS: Kokoro-82M (Apache-2.0) if a VOICEVOX term changes.

**Open risks:**
- (a) Character terms can change. Pin the TERMS.txt version used and re-check before each content release.
- (b) The 春日部つむぎ and VIRVOX pages could not be read here; check them by hand before shipping those voices.
- (c) VOICEVOX's anime-style voices and pitch accent need the owner's ear check.
- (d) The repo's MIT license must explicitly exclude generated audio.

---

## 4. Android on-device Japanese speech recognition

### Platform API facts

All from https://developer.android.com/reference/android/speech/SpeechRecognizer unless noted.

- `createOnDeviceSpeechRecognizer(Context)` was added in API 31. It must be called on the main thread, `destroy()` must be called afterwards, and it throws `UnsupportedOperationException` if `isOnDeviceRecognitionAvailable` is false.
- `isOnDeviceRecognitionAvailable(Context)` was added in API 31. In AOSP it only checks that `config_defaultOnDeviceSpeechRecognitionService` resolves to a component name:

  ```java
  ComponentName componentName = ComponentName.unflattenFromString(
          context.getString(R.string.config_defaultOnDeviceSpeechRecognitionService));
  return componentName != null;
  ```

  Source: https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/main/core/java/android/speech/SpeechRecognizer.java. The AOSP default for that string is **empty**, so each OEM must set it: https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/main/core/res/res/values/config.xml. "True" therefore means only that the ROM names a service, not that the service is installed or that it supports Japanese.
- `checkRecognitionSupport(Intent, Executor, RecognitionSupportCallback)` was added in API 33. It returns a `RecognitionSupport` with these lists (https://developer.android.com/reference/android/speech/RecognitionSupport):
  - `getInstalledOnDeviceLanguages()`: ready to use.
  - `getSupportedOnDeviceLanguages()`: supported but must be downloaded.
  - `getPendingOnDeviceLanguages()`: download scheduled.
  - `getOnlineLanguages()`: expected to be empty for on-device recognizers.
- `triggerModelDownload(Intent)` was added in API 33 and may need user approval. The overload with `ModelDownloadListener` was added in API 34 and calls back `onSuccess`, `onProgress`, `onScheduled` or `onError`.
- Errors to handle:
  - `ERROR_LANGUAGE_NOT_SUPPORTED` (API 31)
  - `ERROR_LANGUAGE_UNAVAILABLE` (API 31: "supported, but not available currently (e.g. not downloaded yet)")
  - `ERROR_CANNOT_CHECK_SUPPORT` (API 33)
  - `ERROR_CANNOT_LISTEN_TO_DOWNLOAD_EVENTS` (API 34)
- `RecognizerIntent.EXTRA_PREFER_OFFLINE` (API 23) asks for an offline engine only, but "Depending on the recognizer implementation, these values may have no effect". With `createOnDeviceSpeechRecognizer` it is redundant, but harmless to set. Source: https://developer.android.com/reference/android/speech/RecognizerIntent.
- Other useful extras (https://developer.android.com/reference/android/speech/RecognizerIntent):
  - `EXTRA_LANGUAGE = "ja-JP"`.
  - `EXTRA_MASK_OFFENSIVE_WORDS` (API 33, **default true**): set it to false so the learner's words are not masked.
  - `EXTRA_ENABLE_FORMATTING` (API 33): when set, the result list holds formatted text and then raw text.
  - `EXTRA_MAX_RESULTS`: request several hypotheses and score the best one.

### How to check that ja-JP is installed

The owner's phone is on Android 15 (API 35), so the API 33+ path applies.

1. `isOnDeviceRecognitionAvailable()`. If false, there is no platform on-device recognizer; go to the fallback.
2. Create the on-device recognizer, then `checkRecognitionSupport(intent with EXTRA_LANGUAGE=ja-JP)`:
   - `ja-JP` (or `ja`) in installed: ready.
   - In supported: call `triggerModelDownload` and show progress (API 34+ listener).
   - In pending: tell the user it is downloading.
   - Not listed, or `onError(ERROR_CANNOT_CHECK_SUPPORT)`: try a real `startListening` once and treat `ERROR_LANGUAGE_NOT_SUPPORTED` or `ERROR_LANGUAGE_UNAVAILABLE` as "not available".

### Xiaomi / HyperOS (Poco F7 Ultra, Android 15)

- I found **no official Xiaomi documentation** of which on-device recognition service HyperOS sets in `config_defaultOnDeviceSpeechRecognitionService`.
- The only evidence is third-party. A 2025 open-source PR reports that Samsung points the config at Android System Intelligence, while Xiaomi ROMs often leave it empty or point to a package that isn't installed, and users cannot fix this without root: https://github.com/Funput/Funput/pull/532. Its author had not tested on a Xiaomi device, so this is **unverified**.
- **This must be tested on the owner's phone first**, with a tiny diagnostic screen that logs the results of steps 1 and 2 above.

### Fallbacks if the platform path fails

- **ML Kit GenAI Speech Recognition** (`com.google.mlkit:genai-speech-recognition:1.0.0-alpha2`), from https://developers.google.com/ml-kit/genai/speech-recognition/android:
  - Runs on device and ships its own model.
  - Basic mode works on API 31+ and supports **ja-JP (Beta)**. Advanced mode runs only on select Gemini Nano devices.
  - `checkStatus()` and then `download` handle the model. It depends on AICore and Google services.
  - Alpha, with no SLA, and not supported on unlocked bootloaders.
  - Third-party evidence says it works where the platform config is missing: https://github.com/Funput/Funput/pull/532.
  - It is closed-source Google code, but no audio leaves the device, so it is compatible with ADR 0002/0004. It would block a future F-Droid listing.
- **Vosk** `vosk-model-small-ja-0.22`: 48 MB, Apache-2.0, CER 9.52 on CSJ. Fully open and bundled, with no Google dependency, at the cost of APK size: https://alphacephei.com/vosk/models.
- Whisper weights are MIT (https://raw.githubusercontent.com/openai/whisper/main/LICENSE), but small multilingual models are heavier and slower on device. Not recommended for v1.

### Guidance for users (user story 45)

When the check fails, show one short sheet:
1. Make sure "Speech Recognition & Synthesis" / "Speech Services by Google" is installed and updated.
2. Download Japanese for offline voice typing in the Google voice settings.
3. Retry.

Otherwise, Repeat stays off and everything else works. The exact menu path differs by OEM and Google app version, and **no first-party Google help page with the current path was found**, so verify the wording on the owner's phone before writing the copy.

### Output format and normalization

- The Android reference does not document the script of results.
- Google recognizers normally return standard orthography: mixed kanji and kana, sometimes digits and Latin letters, and punctuation when formatting is on. This is not from a primary source; confirm on device.
- Plan for mixed kanji/kana/digits:
  1. Request `EXTRA_MAX_RESULTS` > 1.
  2. Strip punctuation and spaces.
  3. NFKC-normalize and convert katakana to hiragana.
  4. Convert each kanji token to its reading.
- The cheapest reliable way to get readings: ship a build-time **surface → reading map** for every token in the content bundle (Sudachi `reading_form`), plus digit-to-kana rules.
- A full on-device analyzer (Sudachi or Kuromoji, both Apache-2.0) is only needed if transcripts contain words outside the bundle often.
- Then compare kana strings as the spec says (normalized edit distance, tolerant of long vowels and particles).

**Decision:**
- Platform `createOnDeviceSpeechRecognizer` with `ja-JP` is the primary path, gated by `isOnDeviceRecognitionAvailable` and, on API 33+, `checkRecognitionSupport` / `triggerModelDownload`.
- **ML Kit GenAI Speech Recognition (basic, ja-JP)** is the fallback if the Poco test shows the platform path is unavailable. **Vosk small-ja** is the fully open alternative if we want no Google dependency.
- Normalize transcripts to hiragana with a bundled surface→reading map.
- First implementation task: a diagnostic build run on the Poco F7 Ultra.

**Open risks:**
- (a) HyperOS behaviour is unknown until tested.
- (b) ML Kit speech is alpha, and Japanese basic mode is Beta.
- (c) Recognizer output format is undocumented.
- (d) Vosk adds about 48 MB.
- (e) The user-guidance wording depends on the OEM and Google app version.

**Poco F7 Ultra result (2026-12-01, hidden speech test):** Xiaomi 24122RKC7G, Android 17 / API 37. `isOnDeviceRecognitionAvailable` is true. Out of the box the on-device recognizer listed ja-JP as downloadable, not installed, and every recognizer failed with `LANGUAGE_UNAVAILABLE`. After `triggerModelDownload`, the on-device recognizer listed ja-JP as installed and, in airplane mode, transcribed 「これは私の本です」 exactly (standard orthography with kanji, sometimes a stray 「, confidence always 0.0). The default and Google recognizers (Google speech services) still don't support ja-JP offline and `checkRecognitionSupport` fails on them with `CANNOT_CHECK_SUPPORT`. **Decision:** the platform on-device recognizer is enough; no fallback is needed for v1. The app requests the Japanese download the first time Repeat finds it missing.

**Fallback APIs, checked 2026-12-01 (for M5, in case the Poco test fails):**
- **ML Kit GenAI Speech Recognition** `com.google.mlkit:genai-speech-recognition:1.0.0-alpha2` (the version the guide names). Client: `SpeechRecognition.getClient(speechRecognizerOptions { locale = Locale.JAPAN; preferredMode = MODE_BASIC })`; `checkStatus()` returns `FeatureStatus` (UNAVAILABLE, DOWNLOADABLE, DOWNLOADING, AVAILABLE); `download()` is a `Flow<DownloadStatus>`; `startRecognition(speechRecognizerRequest { audioSource = AudioSource.fromMic() })` is a `Flow<SpeechRecognizerResponse>` (PartialTextResponse, FinalTextResponse, ErrorResponse, CompletedResponse); `stopRecognition()`, `close()`. Basic mode is listed for API 31+, ja-JP in beta; advanced mode needs Gemini Nano chips (SM8750, the Poco's SoC, is on the list). It depends on the AICore app (errors 601/606 when missing), which Xiaomi may not ship. Sources: https://developers.google.com/ml-kit/genai/speech-recognition/android and its Kotlin reference.
- **Vosk** `com.alphacephei:vosk-android:0.3.75` plus `net.java.dev.jna:jna:5.18.1@aar` (Maven Central, Apache-2.0). `StorageService.unpack(context, "model-ja", "model", onModel, onError)` copies the model from assets (needs a `uuid` file); `Recognizer(model, 16000f)`, `SpeechService(recognizer, 16000f).startListening(listener)`; results are JSON (`{"partial": …}`, `{"text": …}`), and Japanese words come space-separated. R8: keep `com.sun.jna.*` and `org.vosk.**`, `-dontwarn java.awt.**`. Model `vosk-model-small-ja-0.22`, 48 MB, Apache-2.0; arm64 `libvosk.so` adds about 10 MB (use `abiFilters "arm64-v8a"`). Both native libraries are 16 KB page aligned. Sources: https://repo1.maven.org/maven2/com/alphacephei/vosk-android/0.3.75/, https://alphacephei.com/vosk/models, https://raw.githubusercontent.com/alphacep/vosk-android-demo/master/app/proguard-rules.pro.
- Order if the platform path fails: ML Kit when `checkStatus()` isn't UNAVAILABLE, otherwise Vosk. Vosk is the only option guaranteed to work on any phone, at the cost of APK size.

---

## 5. Dictionary (JMdict)

- **License**: EDRDG files are under CC BY-SA 4.0, commercial use is not restricted, and the software need not be open source: https://www.edrdg.org/edrdg/licence.html.
- **Derived files** are covered too. Altered or built-upon data may be distributed only under the same, similar or a compatible license. Users must not claim copyright over material they add: https://www.edrdg.org/edrdg/licence.html.
- **Attribution in apps**: on a separate screen reached from a menu (e.g. "About" or "Sources"). "It is not sufficient just to mention it on a start-up/launch page of the app." Include or link the documentation and license, using https://www.edrdg.org/wiki/index.php/JMdict-EDICT_Dictionary_Project as the link: https://www.edrdg.org/edrdg/licence.html.
- **Updating**: "If a software package, WWW server, smartphone app, etc. uses the files or incorporates data from the files … there must be a procedure for regular updating of the data from the most recent versions available": https://www.edrdg.org/edrdg/licence.html. JMdict is regenerated daily: https://www.edrdg.org/jmdict/j_jmdict.html. We need a documented refresh step (e.g. re-run the pipeline with the latest JMdict for each release).
- **Other-language glosses**: translations into other languages "are covered by separate copyright held by the compilers of that material": https://www.edrdg.org/edrdg/licence.html. The page does not name Spanish or state those compilers' terms.
- **Spanish availability**: the full `JMdict.gz` is multilingual, and `JMdict_e.gz` is English only: https://www.edrdg.org/jmdict/j_jmdict.html. In the jmdict-simplified release 3.6.2+20261026175559, **34,310 of 218,963 entries (≈16%) have Spanish (spa) glosses**, against 129,105 German and 69,403 Russian: https://github.com/scriptin/jmdict-simplified/releases/latest. jmdict-simplified publishes per-language JSON (including `spa`) under CC BY-SA 4.0 and releases every Monday: https://raw.githubusercontent.com/scriptin/jmdict-simplified/master/README.md.
- Coverage of our top ~2,000 words by Spanish glosses is not yet measured. Because Spanish entries tend to be common words, it should be much higher than 16%. Measure it in the pipeline.

**Decision:**
- Use full JMdict (via jmdict-simplified `eng` + `spa`, or the raw `JMdict.gz`), refreshed on every content release.
- Show the EDRDG acknowledgement and CC BY-SA 4.0 notice on a Credits/Sources screen reachable from Settings.
- Ship the dictionary part of the bundle under CC BY-SA 4.0.
- Fill missing Spanish glosses with AI translations of the English glosses at build time. These are marked as ours and also released CC BY-SA, because share-alike applies to the derived data.

**Open risks:**
- (a) The copyright of the Spanish glosses sits with their compilers, so email EDRDG (Jim Breen) to confirm that the Spanish glosses in JMdict may be redistributed under the same CC BY-SA terms.
- (b) AI-filled Spanish glosses need spot-checks.
- (c) The "regular updating" clause means each release must pull the latest JMdict, so write that into the pipeline docs.

---

## Summary of decisions

1. **Frequency list**: TUBELEX-JA lemma list (YouTube subtitles, BSD-3), mapped to Sudachi/JMdict readings. Fallback: wordfreq `ja` (CC BY-SA 4.0). NINJAL lists are excluded (no redistribution).
2. **Native audio**: Tatoeba clips with CC BY / BY-SA / CC0 only (6,332 Japanese sentences have audio in total, and the visible contributors are mostly NC or unlicensed) plus Common Voice ja (CC0) where the sentence matches. JSUT and JVS are excluded.
3. **TTS**: VOICEVOX at build time with 7 unconditioned voices (四国めたん, 春日部つむぎ, 冥鳴ひまり, 九州そら, 玄野武宏, 白上虎太郎, 雀松朱司), credited `VOICEVOX:<name>`, with the audio excluded from MIT. Fallback: Kokoro-82M (Apache-2.0).
4. **Speech recognition**: platform on-device recognizer with `checkRecognitionSupport`/`triggerModelDownload`. Test on the Poco first. Fallback: ML Kit GenAI Speech Recognition basic ja-JP, or Vosk small-ja. Normalize to hiragana with a bundled reading map.
5. **Dictionary**: full JMdict (CC BY-SA 4.0) with Spanish glosses where they exist (≈34k entries) and AI fill otherwise. EDRDG credit goes on a separate Sources screen, with a refresh on every release.

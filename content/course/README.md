# Course source

- `first-100.yaml`: the first 100 course words in path order, each with the i+1 sentences that teach it, in Japanese with Spanish and English translations. Written for this course with AI help at build time (ADR 0003). The pipeline test `test_the_first_100_words_are_the_most_frequent_ones_and_every_sentence_is_i_plus_1` checks that the words are exactly the 100 most frequent spoken lemmas (minus the `skipped` list) and that every sentence passes the verifier's text checks.
- `tubelex-ja-top5000.tsv`: the 5,000 most frequent lemmas of [TUBELEX-JA](https://github.com/naist-nlp/tubelex) (`frequencies/tubelex-ja-lemma-pos.tsv.xz`, unidic-lite segmentation), with counts and the corpus total. Used for path order and coverage.

## Writing sentences

A sentence may only use words taught before it plus the word it teaches. People's names (田中, 山田) and punctuation need no teaching. Word ids are UniDic lemmas as fugashi + unidic-lite give them (為る for する, 此れ for これ). When the tokenizer reads a word in a way that is not the everyday one, add it to `readings`.

Check a change with:

```sh
cd content/pipeline && pip install fugashi unidic-lite pyyaml pytest && python -m pytest -q
```

## TUBELEX-JA license

Copyright (c) 2022-4, Adam Nohejl. BSD 3-Clause License.

Redistribution and use in source and binary forms, with or without modification, are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this list of conditions and the following disclaimer.
2. Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following disclaimer in the documentation and/or other materials provided with the distribution.
3. Neither the name of the copyright holder nor the names of its contributors may be used to endorse or promote products derived from this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

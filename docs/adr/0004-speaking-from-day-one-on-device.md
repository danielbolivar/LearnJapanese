# Speaking practice from day one, recognized on device

Speaking is part of v1, not a later add-on, because repeating out loud helps both listening and speaking. The learner says a sentence aloud, an on-device speech recognizer (Android's offline recognition or a small local model) transcribes it, and the app compares it with the original sentence. No audio leaves the phone (ADR 0002).

We chose on-device recognition over cloud speech APIs to keep the app fully local, accepting lower accuracy and a dependency on the phone's Android version and installed language packs.

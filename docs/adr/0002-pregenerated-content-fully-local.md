# Pregenerated content, fully local at runtime

All learning content (sentences, translations, stories, audio) is produced and verified ahead of time and shipped with the app, downloaded all at once rather than in blocks. At runtime the app uses no server, no accounts and no external AI model or API: anything that evaluates the learner (for example checking what they said out loud) runs on the phone. Progress lives only on the phone.

AI is allowed, and encouraged, at **build time** to produce content (see ADR 0003). The line is: AI may help make the content, but the running app never sends the learner's data anywhere.

This keeps the app offline-capable, free to run and usable by anyone as is. The trade-offs: content can't adapt live to the learner, the app is larger, and changing content means regenerating it.

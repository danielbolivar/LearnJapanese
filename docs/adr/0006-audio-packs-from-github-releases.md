# Audio packs from GitHub Releases

With 2,570 words the audio is ~115 MB, and the self-updater (ADR 0005) downloads the whole APK on every merge. So the release build keeps only the audio of the first 300 path words (their sentences, the dictionary words they use, the first episodes: ~17 MB) inside the APK, and puts the rest into zips of about 300 path words each, published on one `audio-packs` prerelease. A sentence goes with the word it teaches, a dictionary word with the first sentence or episode that uses it, an episode with the last path word it needs. Each zip is named by the hash of its files, and `content/audio-packs.json` in the APK lists the packs, their checksums and files.

The app downloads the packs it lacks right after installing and each time the learner comes back, in the background, checks each zip's SHA-256, and keeps them in its own files; packs the current content no longer lists are deleted. An update downloads only the APK and the packs whose audio changed. Home shows the download while it runs. A new learner starts offline (the first lessons have their audio); a sentence whose pack has not arrived yet stays silent. Like the update check, the download is anonymous and carries no learner data; it amends ADR 0002 the same way ADR 0005 does.

The repository still holds all the audio (the content workflow reuses it by text), and debug builds keep all of it in the APK. `content/pipeline/learnjapanese_content/packs.py` does the split in `release.yml`, before the APK is built.

Old packs stay on the release for phones that have not updated yet; prune them when it nears GitHub's 1,000-asset cap.

We considered keeping everything in the APK (every update downloads 115 MB or more), Android App Bundles and Play Asset Delivery (need the Play Store), one file per download (GitHub caps a release at 1,000 assets) and lower bitrates (already 16 kb/s Opus; lower sounds worse).

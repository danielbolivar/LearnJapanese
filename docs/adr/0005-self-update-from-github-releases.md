# Self-update from GitHub Releases

The app updates itself without an app store. Every merge to `main` publishes a signed APK on GitHub Releases (`learnjapanese-<versionCode>.apk`, tag `v0.1.<versionCode>`). When it starts and each time the learner comes back to it (at most every 10 minutes), the installed app asks GitHub's public API for the latest release, downloads a newer package in the background, and installs it with Android's `PackageInstaller` when the learner leaves the app, so an update never interrupts a lesson. It asks Android to install without user action (`USER_ACTION_NOT_REQUIRED`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION`); when Android still wants a confirmation, Home shows one button to confirm it.

The owner asked for this so he never has to install APKs by hand. It is the one network call the app makes, and it amends ADR 0002: the request is anonymous, carries no learner data, and the app works the same offline or if GitHub can't be reached. Debug builds never update themselves and install next to the released app (`.debug` suffix).

Every release must be signed with the same key, kept in repository secrets (`SIGNING_KEYSTORE_BASE64`, `SIGNING_PASSWORD`); losing it means reinstalling by hand once. Releases are skipped until the secrets exist.

We considered Obtainium or F-Droid (another app to install and set up), an in-app "download" link (still a manual install each time) and code-push style updates (not available for native Android). Silent installs depend on the phone: Android allows them for an app updating itself, but some vendor builds (e.g. Xiaomi HyperOS) may still ask, which is why the confirm button exists.

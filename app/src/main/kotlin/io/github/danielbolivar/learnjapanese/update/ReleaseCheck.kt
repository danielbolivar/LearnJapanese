package io.github.danielbolivar.learnjapanese.update

/** A file attached to a GitHub release. */
data class ReleaseAsset(val name: String, val url: String)

/** A newer build of the app that can be downloaded. */
data class Update(val versionCode: Int, val url: String)

private val APK_NAME = Regex("""learnjapanese-(\d+)\.apk""")

/**
 * Picks the newest app package among a release's files, if it is newer than the running app.
 * Release packages are named `learnjapanese-<versionCode>.apk` by the release workflow.
 */
fun newerApk(currentVersionCode: Int, assets: List<ReleaseAsset>): Update? =
    assets
        .mapNotNull { asset -> APK_NAME.matchEntire(asset.name)?.let { Update(it.groupValues[1].toInt(), asset.url) } }
        .maxByOrNull { it.versionCode }
        ?.takeIf { it.versionCode > currentVersionCode }

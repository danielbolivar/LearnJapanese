package io.github.danielbolivar.learnjapanese.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.core.content.IntentCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Keeps the app up to date from GitHub Releases, without an app store (ADR 0005).
 *
 * When the app starts or the learner comes back to it, it asks GitHub for the latest release and downloads
 * a newer package in the background.
 * If Android lets this app update itself silently (it installed the running version, so it is the
 * installer of record), the package installs when the learner leaves the app, never mid-lesson.
 * Otherwise (the first version was installed by hand, or the phone, like Xiaomi's, wants a confirmation)
 * Home shows an Update button and the install starts in the foreground, where Android can ask.
 * Nothing about the learner is sent: it is one anonymous request for public release information.
 */
class AppUpdater(private val context: Context, private val currentVersionCode: Int) {
    private val downloaded = File(context.cacheDir, "updates/update.apk")

    /** Blocking: call off the main thread. Downloads a newer release if there is one. */
    fun checkAndDownload() {
        try {
            val release = JSONObject(httpGet(LATEST_RELEASE).decodeToString())
            val files = release.getJSONArray("assets")
            val assets = (0 until files.length()).map { i ->
                val f = files.getJSONObject(i)
                ReleaseAsset(f.getString("name"), f.getString("browser_download_url"))
            }
            val update = newerApk(currentVersionCode, assets) ?: run { downloaded.delete(); _ready.value = false; return }
            if (downloadedVersion() == update.versionCode) { _ready.value = true; return }
            downloaded.parentFile?.mkdirs()
            val tmp = File(downloaded.path + ".part")
            tmp.writeBytes(httpGet(update.url))
            tmp.renameTo(downloaded)
            _ready.value = downloadedVersion()?.let { it > currentVersionCode } == true
            Log.i(TAG, "Downloaded update ${update.versionCode}")
        } catch (e: Exception) {
            // Offline or GitHub unreachable: try again next time. The app works the same without updates.
            Log.i(TAG, "Update check skipped: ${e.message}")
        }
    }

    /**
     * True when Android will install an update without asking: this app installed the running version.
     * Updates of a version installed by hand (from the browser or a file manager) always need a tap.
     */
    fun canUpdateSilently(): Boolean = try {
        context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName == context.packageName
    } catch (e: Exception) {
        false
    }

    /** Installs a downloaded update if one is ready. The app process is replaced when it succeeds. */
    fun installIfReady() {
        if (downloadedVersion()?.let { it > currentVersionCode } != true) return
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
            if (Build.VERSION.SDK_INT >= 34) setPackageSource(PackageInstaller.PACKAGE_SOURCE_DOWNLOADED_FILE)
        }
        try {
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, downloaded.length()).use { out ->
                    downloaded.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val callback = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    Intent(context, InstallResultReceiver::class.java),
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                session.commit(callback.intentSender)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Update install failed", e)
            downloaded.delete()
            _ready.value = false
        }
    }

    /** Version of the downloaded package, read from the file itself; null if there is none or it is unreadable. */
    private fun downloadedVersion(): Int? {
        if (!downloaded.exists()) return null
        val info = context.packageManager.getPackageArchiveInfo(downloaded.path, 0) ?: return null
        return if (info.packageName == context.packageName) info.longVersionCode.toInt() else null
    }

    private fun httpGet(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        connection.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val TAG = "AppUpdater"
        private const val LATEST_RELEASE = "https://api.github.com/repos/danielbolivar/LearnJapanese/releases/latest"

        private val _ready = MutableStateFlow(false)

        /** A newer version is downloaded and can be installed. */
        val ready: StateFlow<Boolean> = _ready.asStateFlow()

        private val _confirmation = MutableStateFlow<Intent?>(null)

        /** Set when Android wants the learner to confirm an update; Home shows an Update button for it. */
        val confirmation: StateFlow<Intent?> = _confirmation.asStateFlow()

        internal fun needsConfirmation(intent: Intent?) {
            _confirmation.value = intent
        }
    }
}

/** Receives the result of an install session. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION ->
                AppUpdater.needsConfirmation(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java))
            PackageInstaller.STATUS_SUCCESS -> AppUpdater.needsConfirmation(null)
            else -> Log.w("AppUpdater", "Install status $status: ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
        }
    }
}

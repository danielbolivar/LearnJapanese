package io.github.danielbolivar.learnjapanese.audio

import android.content.Context
import android.net.Uri
import android.util.Log
import io.github.danielbolivar.learnjapanese.data.ContentBundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Audio that is not inside the APK (ADR 0006). The release build keeps the audio of the first words on the
 * path in the APK and lists the rest in `content/audio-packs.json`: zips on the `audio-packs` GitHub release,
 * named by the hash of their files. They download once, in the background, and stay in the app's files;
 * an update only downloads the packs whose audio changed. Debug builds have no list and keep all audio in
 * the APK.
 */
class AudioPacks(private val context: Context) {
    private val root = File(context.filesDir, "audio-packs")

    private val manifest: Manifest by lazy { readManifest() }

    /** Where an audio file plays from; null while the pack that holds it is still downloading. */
    fun uri(file: String): Uri? {
        val pack = manifest.packOf[file] ?: return Uri.parse("asset:///${ContentBundle.AUDIO_DIR}/$file")
        val local = File(dir(pack), file)
        return if (local.isFile) Uri.fromFile(local) else null
    }

    /**
     * Blocking: call off the main thread. Downloads every pack not yet on the phone and deletes packs the
     * current content no longer uses. Offline or GitHub unreachable: tries again next time.
     */
    fun sync() {
        val wanted = manifest.packs.map { it.name.removeSuffix(".zip") }.toSet()
        root.listFiles()?.filter { it.name !in wanted }?.forEach { it.deleteRecursively() }
        val total = manifest.packs.sumOf { it.size }
        var done = manifest.packs.filter { complete(it) }.sumOf { it.size }
        _progress.value = if (done < total) Progress(done, total) else null
        for (pack in manifest.packs) {
            if (complete(pack)) continue
            try {
                download(pack)
                done += pack.size
                _progress.value = if (done < total) Progress(done, total) else null
                Log.i(TAG, "Downloaded ${pack.name}")
            } catch (e: Exception) {
                Log.i(TAG, "Audio download stopped: ${e.message}")
                return
            }
        }
    }

    private fun download(pack: Pack) {
        val zip = File(context.cacheDir, "audio-packs/${pack.name}.part")
        zip.parentFile?.mkdirs()
        val connection = URL("$DOWNLOADS/${manifest.release}/${pack.name}").openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "HTTP ${connection.responseCode}" }
            connection.inputStream.use { input -> zip.outputStream().use { input.copyTo(it) } }
        } finally {
            connection.disconnect()
        }
        try {
            check(sha256(zip) == pack.sha256) { "${pack.name}: wrong checksum" }
            val target = dir(pack)
            val tmp = File(root, "${target.name}.tmp")
            tmp.deleteRecursively()
            tmp.mkdirs()
            ZipInputStream(zip.inputStream().buffered()).use { z ->
                while (true) {
                    val entry = z.nextEntry ?: break
                    require(isPlainFileName(entry.name)) { "${pack.name}: unexpected entry ${entry.name}" }
                    File(tmp, entry.name).outputStream().use { z.copyTo(it) }
                }
            }
            File(tmp, COMPLETE).createNewFile()
            target.deleteRecursively()
            check(tmp.renameTo(target)) { "${pack.name}: could not move into place" }
        } finally {
            zip.delete()
        }
    }

    private fun complete(pack: Pack) = File(dir(pack), COMPLETE).isFile

    private fun dir(pack: Pack) = File(root, pack.name.removeSuffix(".zip"))

    private fun readManifest(): Manifest = try {
        val json = JSONObject(context.assets.open(MANIFEST).use { it.readBytes() }.decodeToString())
        val packs = json.getJSONArray("packs").let { array ->
            (0 until array.length()).map { i ->
                val p = array.getJSONObject(i)
                val files = p.getJSONArray("files")
                Pack(p.getString("name"), p.getLong("size"), p.getString("sha256"), (0 until files.length()).map { files.getString(it) })
            }
        }
        Manifest(json.getString("release"), packs)
    } catch (e: java.io.FileNotFoundException) {
        Manifest("", emptyList()) // Debug build: all audio is in the APK.
    }

    private class Pack(val name: String, val size: Long, val sha256: String, val files: List<String>)

    private class Manifest(val release: String, val packs: List<Pack>) {
        val packOf: Map<String, Pack> = packs.flatMap { p -> p.files.map { it to p } }.toMap()
    }

    /** Bytes of audio on the phone out of all the packs. */
    data class Progress(val done: Long, val total: Long)

    companion object {
        private const val TAG = "AudioPacks"
        private const val MANIFEST = "content/audio-packs.json"
        private const val COMPLETE = ".complete"
        private const val DOWNLOADS = "https://github.com/danielbolivar/LearnJapanese/releases/download"

        private val _progress = MutableStateFlow<Progress?>(null)

        /** Null once every pack is on the phone (or the build has none). */
        val progress: StateFlow<Progress?> = _progress.asStateFlow()

        /** A pack holds plain audio files; anything with a path in it is refused. */
        fun isPlainFileName(name: String): Boolean =
            name.isNotEmpty() && '/' !in name && '\\' !in name && name != "." && name != ".."

        private fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(1 shl 16)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    digest.update(buffer, 0, n)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}

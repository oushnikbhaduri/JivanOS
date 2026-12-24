package com.oushnikbhaduri.jivanos.updates

import com.oushnikbhaduri.jivanos.domain.AppVersion
import com.oushnikbhaduri.jivanos.domain.Release
import com.oushnikbhaduri.jivanos.domain.plainNotes
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Where new versions come from. Both calls block and throw [IOException] when something fails. */
interface ReleaseSource {
    fun releases(): List<Release>

    /** [onProgress] gets the bytes so far, and may throw to stop the download. */
    fun download(release: Release, target: File, onProgress: (Long) -> Unit)
}

class GitHubBusy : IOException("GitHub is busy")

/**
 * The only code in JivanOS that uses the internet (ADR-0008). It reads one public page and downloads
 * one kind of file. It sends no account, token, identifier or personal data.
 */
class GitHubReleases : ReleaseSource {
    override fun releases(): List<Release> =
        open(LIST).use { connection -> parse(connection.inputStream.use { it.readBytes() }.decodeToString()) }

    override fun download(release: Release, target: File, onProgress: (Long) -> Unit) =
        open(release.url).use { connection ->
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        // Never fills the phone with a file that is larger than announced.
                        if (total > release.size) throw IOException("The file is larger than announced")
                        output.write(buffer, 0, count)
                        onProgress(total)
                    }
                }
            }
        }

    private fun open(address: String): HttpURLConnection {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        connection.setRequestProperty("User-Agent", "JivanOS")
        val code = connection.responseCode
        if (code == HttpURLConnection.HTTP_OK && connection.url.protocol == "https") return connection
        connection.disconnect()
        throw if (code == 403 || code == 429) GitHubBusy() else IOException("GitHub answered $code")
    }

    private inline fun <T> HttpURLConnection.use(block: (HttpURLConnection) -> T): T = try {
        block(this)
    } finally {
        disconnect()
    }

    companion object {
        private const val REPOSITORY = "oushnikbhaduri/JivanOS"

        // The whole list, because GitHub's "latest" address leaves out pre-releases.
        private const val LIST = "https://api.github.com/repos/$REPOSITORY/releases?per_page=30"
        private const val FILES = "https://github.com/$REPOSITORY/releases/download/"
        private const val MAX_SIZE = 200L * 1024 * 1024
        private val sha = Regex("sha256:([0-9a-f]{64})")
        private val json = Json { ignoreUnknownKeys = true }

        /** Leaves out drafts and every release without one clear, checkable file from this repository. */
        fun parse(text: String): List<Release> = try {
            json.decodeFromString<List<ReleaseAnswer>>(text).filter { !it.draft }.mapNotNull { release ->
                val version = AppVersion.parse(release.tag) ?: return@mapNotNull null
                val file = release.assets.singleOrNull { it.name.endsWith(".apk") } ?: return@mapNotNull null
                val value = sha.matchEntire(file.digest.orEmpty())?.groupValues?.get(1) ?: return@mapNotNull null
                if (!file.url.startsWith(FILES) || file.size !in 1..MAX_SIZE) return@mapNotNull null
                Release(version, plainNotes(release.body.orEmpty()), file.url, file.size, value)
            }
        } catch (e: IllegalArgumentException) {
            throw IOException("GitHub's answer cannot be read", e)
        }
    }
}

@Serializable
private data class ReleaseAnswer(
    @SerialName("tag_name") val tag: String,
    val draft: Boolean = false,
    val body: String? = null,
    val assets: List<FileAnswer> = emptyList(),
)

@Serializable
private data class FileAnswer(
    val name: String,
    val size: Long,
    val digest: String? = null,
    @SerialName("browser_download_url") val url: String,
)

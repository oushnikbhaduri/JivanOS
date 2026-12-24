package com.oushnikbhaduri.jivanos.updates

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.oushnikbhaduri.jivanos.domain.AppVersion
import com.oushnikbhaduri.jivanos.domain.Release
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class UpdaterTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val bytes = ByteArray(200_000) { it.toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
    private var time = 1_000_000_000L
    private var offline = false
    private var checks = 0
    private var received = bytes
    private var whileDownloading: () -> Unit = {}
    private var allowed = true
    private var genuine = true
    private var installedFile: ByteArray? = null
    private var releases = listOf(Release(AppVersion(1, 4, 0), listOf("New"), "https://x", bytes.size.toLong(), sha))

    private val source = object : ReleaseSource {
        override fun releases(): List<Release> {
            checks++
            if (offline) throw IOException("offline")
            return releases
        }
        override fun download(release: Release, target: File, onProgress: (Long) -> Unit) {
            if (offline) throw IOException("offline")
            target.writeBytes(received)
            whileDownloading()
            onProgress(received.size.toLong())
        }
    }
    private val installer = object : UpdateInstaller {
        override fun isAllowed() = allowed
        override fun isGenuine(file: File) = genuine
        override fun install(file: File) { installedFile = file.readBytes() }
    }

    private fun updater(installed: AppVersion? = AppVersion(1, 3, 0)) =
        Updater(app, source, installer, installed, CoroutineScope(Dispatchers.Unconfined), Dispatchers.Unconfined) { time }

    @Test
    fun `a new version is offered then downloaded and installed only after a tap`() {
        val updater = updater()
        updater.checkQuietly()
        assertTrue(updater.state.value.shows)
        assertEquals(null, installedFile)
        updater.update()
        assertTrue(bytes.contentEquals(installedFile))
        assertEquals(UpdateStep.INSTALLING to 100, updater.state.value.let { it.step to it.percent })
        updater.installationFailed("Cancelled")
        assertEquals(UpdateStep.IDLE to "Cancelled", updater.state.value.let { it.step to it.message })
    }

    @Test
    fun `later hides one version until a newer one or a new start`() {
        val updater = updater()
        updater.checkQuietly()
        updater.postpone()
        time += 2 * 3_600_000
        updater.checkQuietly()
        assertFalse(updater.state.value.shows)
        assertTrue(updater().apply { checkQuietly() }.state.value.shows)
        releases = releases.map { it.copy(version = AppVersion(1, 5, 0)) }
        time += 2 * 3_600_000
        updater.checkQuietly()
        assertTrue(updater.state.value.shows)
        updater.postpone()
        updater.check()
        assertTrue(updater.state.value.shows)
    }

    @Test
    fun `automatic checks run once an hour and can be turned off`() {
        val updater = updater()
        updater.checkQuietly()
        time += 3_599_000
        updater.checkQuietly()
        assertEquals(1, checks)
        time += 2_000
        updater.checkQuietly()
        assertEquals(2, checks)
        updater.setAutomatic(false)
        time += 9_000_000
        updater.checkQuietly()
        updater().checkQuietly()
        assertEquals(2, checks)
        updater.check()
        assertEquals(3, checks)
    }

    @Test
    fun `without internet only a check by hand says so`() {
        offline = true
        val updater = updater()
        updater.checkQuietly()
        assertEquals(null, updater.state.value.message)
        updater.check()
        assertEquals("GitHub could not be reached.", updater.state.value.message)
        assertFalse(updater.state.value.shows)
    }

    @Test
    fun `a cut changed or foreign file is never installed`() {
        val updater = updater()
        updater.checkQuietly()
        fun refused() {
            updater.update()
            assertEquals(null, installedFile)
            assertTrue(updater.state.value.message!!.contains("Nothing was changed"))
            assertFalse(File(app.cacheDir, "updates/JivanOS.apk").exists())
        }
        received = bytes.copyOf(1_000)
        refused()
        received = bytes.clone().also { it[5] = 99 }
        refused()
        received = bytes
        genuine = false
        refused()
    }

    @Test
    fun `a missing permission is asked for before downloading`() {
        allowed = false
        val updater = updater()
        updater.checkQuietly()
        updater.update()
        assertEquals(true to UpdateStep.IDLE, updater.state.value.let { it.needsPermission to it.step })
        allowed = true
        updater.update()
        assertTrue(bytes.contentEquals(installedFile))
    }

    @Test
    fun `a cancelled download installs nothing`() {
        val updater = updater()
        updater.checkQuietly()
        whileDownloading = { updater.cancel() }
        updater.update()
        assertEquals(null, installedFile)
        assertEquals(UpdateStep.IDLE to true, updater.state.value.let { it.step to it.shows })
    }

    @Test
    fun `a trial build never contacts GitHub`() {
        val updater = updater(installed = null)
        updater.checkQuietly()
        updater.check()
        assertEquals(0 to false, checks to updater.state.value.supported)
    }

    @Test
    fun `an unreadable file is not genuine`() {
        val file = File(app.cacheDir, "x.apk").apply { writeText("not an app") }
        assertFalse(ApkInstaller(app).isGenuine(file))
    }

    @Test
    fun `GitHub's list is read with pre-releases and without unsafe entries`() {
        fun entry(tag: String, url: String = "https://github.com/oushnikbhaduri/JivanOS/releases/download/$tag/a.apk", digest: String = "\"sha256:$sha\"", draft: Boolean = false) =
            """{"tag_name":"$tag","draft":$draft,"prerelease":true,"body":"- One","assets":[{"name":"a.apk","size":10,"digest":$digest,"browser_download_url":"$url"}]}"""
        val answer = listOf(
            entry("v1.4.0"), entry("v1.5.0", draft = true), entry("v1.6.0", url = "https://example.com/a.apk"),
            entry("v1.7.0", digest = "null"), entry("nightly"), """{"tag_name":"v1.8.0","assets":[]}""",
        ).joinToString(",", "[", "]")
        val found = GitHubReleases.parse(answer).single()
        assertEquals("1.4.0" to listOf("• One"), found.version.toString() to found.notes)
        assertThrows(IOException::class.java) { GitHubReleases.parse("<html>") }
    }

    /** Protects the promise in ADR-0008. */
    @Test
    fun `no other code uses the internet`() {
        val network = Regex("""java\.net\.|javax\.net\.|okhttp|android\.net\.http|WebView|DownloadManager""")
        val users = File("src/main/java").walk().filter { it.extension == "kt" && network.containsMatchIn(it.readText()) }
        assertEquals(listOf("GitHubReleases.kt"), users.map { it.name }.toList())
    }
}

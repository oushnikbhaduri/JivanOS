package com.oushnikbhaduri.jivanos.updates

import android.content.Context
import com.oushnikbhaduri.jivanos.domain.AppVersion
import com.oushnikbhaduri.jivanos.domain.Release
import com.oushnikbhaduri.jivanos.domain.newerThan
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

enum class UpdateStep { IDLE, CHECKING, DOWNLOADING, INSTALLING }

data class UpdateState(
    /** False in trial builds, which have another app ID and cannot be updated. */
    val supported: Boolean,
    val automatic: Boolean,
    val step: UpdateStep = UpdateStep.IDLE,
    val available: Release? = null,
    /** The user chose Later for the available version. */
    val postponed: Boolean = false,
    val percent: Int = 0,
    val needsPermission: Boolean = false,
    val message: String? = null,
) {
    val isUpdating get() = step == UpdateStep.DOWNLOADING || step == UpdateStep.INSTALLING
    val shows get() = available != null && !postponed
}

/** Finds, downloads and checks a new version. Nothing is downloaded before the user agrees. */
class Updater(
    private val context: Context,
    private val source: ReleaseSource,
    private val installer: UpdateInstaller,
    private val installed: AppVersion?,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val stored = context.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val mutableState =
        MutableStateFlow(UpdateState(installed != null, stored.getBoolean("automatic", true)))
    val state = mutableState.asStateFlow()

    // Only in memory, so opening the app fresh always looks again.
    private var lastCheck: Long? = null
    private var work: Job? = null

    fun setAutomatic(on: Boolean) {
        stored.edit().putBoolean("automatic", on).apply()
        mutableState.update { it.copy(automatic = on) }
    }

    /** Called whenever the app comes to the front. Stays silent about every problem. */
    fun checkQuietly() {
        val age = lastCheck?.let { now() - it }
        if (state.value.automatic && (age == null || age !in 0 until HOUR)) check(quiet = true)
    }

    fun check(quiet: Boolean = false) {
        val current = installed ?: return
        if (work?.isActive == true) return
        lastCheck = now()
        mutableState.update { it.copy(step = UpdateStep.CHECKING, message = null) }
        start {
            try {
                val newest = source.releases().newerThan(current)
                mutableState.update {
                    val sameAsBefore = newest?.version == it.available?.version
                    it.copy(
                        step = UpdateStep.IDLE, available = newest, postponed = quiet && sameAsBefore && it.postponed,
                        message = if (newest == null && !quiet) "You have the newest version." else null,
                    )
                }
            } catch (e: IOException) {
                val problem = if (e is GitHubBusy) "GitHub is busy. Try again later." else "GitHub could not be reached."
                mutableState.update { it.copy(step = UpdateStep.IDLE, message = problem.takeUnless { quiet }) }
            }
        }
    }

    /** Keeps the job before it runs, so Cancel can never miss it. */
    private fun start(block: suspend CoroutineScope.() -> Unit) {
        val job = scope.launch(io, CoroutineStart.LAZY, block)
        work = job
        job.start()
    }

    fun postpone() = mutableState.update { it.copy(postponed = true, message = null) }

    fun update() {
        val release = state.value.available ?: return
        if (work?.isActive == true || state.value.isUpdating) return
        if (!installer.isAllowed()) {
            mutableState.update { it.copy(needsPermission = true) }
            return
        }
        mutableState.update {
            it.copy(step = UpdateStep.DOWNLOADING, percent = 0, needsPermission = false, message = null)
        }
        start {
            val problem = try {
                downloadAndInstall(release)
            } catch (_: IOException) {
                "The download did not finish. Check the connection and try again."
            } catch (_: SecurityException) {
                "Android did not allow the installation."
            }
            if (problem != null) installationFailed(problem)
        }
    }

    /** Returns what went wrong, or null once Android has taken over. */
    private fun CoroutineScope.downloadAndInstall(release: Release): String? {
        val folder = File(context.cacheDir, "updates")
        folder.deleteRecursively()
        folder.mkdirs()
        val file = File(folder, "JivanOS.apk")
        val job = coroutineContext.job
        source.download(release, file) { bytes ->
            job.ensureActive()
            mutableState.update { it.copy(percent = (bytes * 100 / release.size).toInt()) }
        }
        if (file.length() != release.size || file.sha256() != release.sha256 || !installer.isGenuine(file)) {
            folder.deleteRecursively()
            return "The file is damaged or not genuine, so it was deleted. Nothing was changed."
        }
        job.ensureActive()
        mutableState.update { it.copy(step = UpdateStep.INSTALLING) }
        installer.install(file)
        return null
    }

    fun cancel() {
        if (state.value.step != UpdateStep.DOWNLOADING) return
        work?.cancel()
        mutableState.update { it.copy(step = UpdateStep.IDLE) }
    }

    fun installationFailed(problem: String) =
        mutableState.update { it.copy(step = UpdateStep.IDLE, message = problem, postponed = false) }

    private fun File.sha256(): String {
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val HOUR = 60 * 60_000L
    }
}

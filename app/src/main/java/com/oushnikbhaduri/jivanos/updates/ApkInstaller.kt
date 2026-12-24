package com.oushnikbhaduri.jivanos.updates

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import com.oushnikbhaduri.jivanos.JivanApplication
import java.io.File

interface UpdateInstaller {
    /** True once the user has allowed JivanOS to install apps in Android settings. */
    fun isAllowed(): Boolean

    /** True only for a newer JivanOS that is signed with the same key as this one. */
    fun isGenuine(file: File): Boolean

    /** Hands the file to Android. The app closes when the installation succeeds. */
    fun install(file: File)
}

class ApkInstaller(private val context: Context) : UpdateInstaller {
    private val packages = context.packageManager

    override fun isAllowed() = packages.canRequestPackageInstalls()

    @Suppress("DEPRECATION") // The replacement needs Android 13.
    override fun isGenuine(file: File): Boolean {
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val update = packages.getPackageArchiveInfo(file.path, flags) ?: return false
        val installed = packages.getPackageInfo(context.packageName, flags)
        return update.packageName == installed.packageName && update.longVersionCode > installed.longVersionCode &&
            update.signers().let { it.isNotEmpty() && it == installed.signers() }
    }

    private fun PackageInfo.signers(): Set<String> =
        signingInfo?.apkContentsSigners.orEmpty().map { it.toCharsString() }.toSet()

    override fun install(file: File) {
        val installer = packages.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            setSize(file.length())
            // The user has already tapped Update. Android can still decide to ask again.
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            file.inputStream().use { input ->
                session.openWrite("jivanos", 0, file.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val result = Intent(context, InstallResultReceiver::class.java)
            // Android adds the result to this intent, so it cannot be immutable. It names its one receiver.
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            session.commit(PendingIntent.getBroadcast(context, id, result, flags).intentSender)
        }
    }
}

/** Hears from Android's installer, and opens its confirmation when Android wants one. */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val updater = (context.applicationContext as JivanApplication).container.updater
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                confirmation?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            PackageInstaller.STATUS_FAILURE_ABORTED ->
                updater.installationFailed("The update was cancelled. Nothing was changed.")
            PackageInstaller.STATUS_FAILURE_BLOCKED ->
                updater.installationFailed("The phone blocked the update. On Samsung, check Auto Blocker in Settings.")
            PackageInstaller.STATUS_FAILURE_STORAGE ->
                updater.installationFailed("There is not enough free space for the update.")
            else -> updater.installationFailed("Android could not install the update. Your data is unchanged.")
        }
    }
}

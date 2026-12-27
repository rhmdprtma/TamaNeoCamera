package id.tamaid.tamaneocamera

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

object UpdateChecker {

    private const val VERSION_URL =
        "https://github.com/rhmdprtma/TamaNeoCamera/releases/download/latest/version.txt"
    private const val APK_URL =
        "https://github.com/rhmdprtma/TamaNeoCamera/releases/download/latest/TamaNeoCamera.apk"

    fun check(activity: Activity) {
        thread {
            try {
                val connection = URL(VERSION_URL).openConnection() as HttpURLConnection
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.instanceFollowRedirects = true
                val latest = connection.inputStream.bufferedReader()
                    .use { it.readText() }.trim().toLong()
                connection.disconnect()
                val info = activity.packageManager
                    .getPackageInfo(activity.packageName, 0)
                val current = if (Build.VERSION.SDK_INT >= 28) {
                    info.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    info.versionCode.toLong()
                }
                if (latest > current) {
                    activity.runOnUiThread {
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            AlertDialog.Builder(activity)
                                .setTitle("Ada update baru")
                                .setMessage("Versi baru TamaNeoCamera sudah tersedia. Download sekarang?")
                                .setPositiveButton("Download") { _, _ ->
                                    activity.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(APK_URL))
                                    )
                                }
                                .setNegativeButton("Nanti", null)
                                .show()
                        }
                    }
                }
            } catch (e: Exception) {
                // Diam saja kalau gagal cek, misalnya tidak ada internet
            }
        }
    }
}

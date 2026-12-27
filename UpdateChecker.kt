package id.tamaid.tamaneocamera

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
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
                val latest = URL(VERSION_URL).readText().trim().toLong()
                val current = activity.packageManager
                    .getPackageInfo(activity.packageName, 0).longVersionCode
                if (latest > current) {
                    activity.runOnUiThread {
                        if (!activity.isFinishing) {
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

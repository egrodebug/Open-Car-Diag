package com.opencardiag.ui.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.net.toUri

/** Where users send problem reports and messages. */
object Contact {
    const val EMAIL = "sh.n.n786@gmail.com"

    /**
     * An email compose screen addressed to [EMAIL]. `mailto:` with no address in the URI limits the choice to mail
     * apps; the address goes in the extra, which is the form mail apps read.
     */
    fun mailIntent(
        subject: String,
        body: String,
    ): Intent =
        Intent(Intent.ACTION_SENDTO, "mailto:".toUri())
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(EMAIL))
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, body)

    /**
     * What helps to reproduce a problem: the app and Android versions and the phone model. Nothing about the car,
     * its VIN or the garage. It is visible in the email, so the user can read and edit it before sending.
     */
    fun mailBody(context: Context): String =
        buildString {
            // Two empty lines to write in, then the details below a separator.
            appendLine()
            appendLine()
            appendLine("--")
            append(deviceInfo(appVersion(context)))
        }

    internal fun deviceInfo(appVersion: String): String =
        buildString {
            appendLine("App: $appVersion")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            append("Phone: ${Build.MANUFACTURER} ${Build.MODEL}")
        }

    private fun appVersion(context: Context): String =
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        } catch (ignored: PackageManager.NameNotFoundException) {
            "?"
        }
}

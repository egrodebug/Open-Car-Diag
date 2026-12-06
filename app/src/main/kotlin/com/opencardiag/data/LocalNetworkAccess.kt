package com.opencardiag.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri

/**
 * Android 17 blocks connections to devices on the local network (a Wi-Fi OBD adapter is one) for apps targeting
 * API 37, until the user grants [PERMISSION]. Older versions allow it with INTERNET alone.
 */
object LocalNetworkAccess {
    const val PERMISSION = "android.permission.ACCESS_LOCAL_NETWORK"
    private const val FIRST_SDK = 37

    fun isGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < FIRST_SDK ||
            context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    /** The app's system settings page, where a declined permission can still be allowed. */
    fun appSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
}

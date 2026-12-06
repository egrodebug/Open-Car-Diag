package com.opencardiag.data

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.opencardiag.core.obd.log.TrafficLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Saves the raw adapter log where the user can share it. */
interface LogStore {
    /**
     * Writes [log] with a header naming the app version, Android version and [source]. Returns a content URI string.
     *
     * @throws IOException when the file can't be written.
     */
    suspend fun save(
        log: TrafficLog,
        source: String,
    ): String
}

/** One fixed file in the app cache, shared through the app's FileProvider; each save replaces the last one. */
class FileLogStore(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : LogStore {
    override suspend fun save(
        log: TrafficLog,
        source: String,
    ): String =
        withContext(ioDispatcher) {
            val header =
                listOf(
                    "app ${appVersion()}",
                    "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                    "source $source",
                )
            val dir = File(context.cacheDir, LOG_DIR)
            if (!dir.isDirectory && !dir.mkdirs()) throw IOException("cannot create $LOG_DIR")
            val file = File(dir, LOG_FILE)
            file.writeText(log.render(header), Charsets.UTF_8)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file).toString()
        }

    private fun appVersion(): String {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else versionCodeLegacy(info)
        return "${info.versionName} ($code)"
    }

    @Suppress("DEPRECATION")
    private fun versionCodeLegacy(info: android.content.pm.PackageInfo): Long = info.versionCode.toLong()

    companion object {
        const val LOG_DIR = "logs"
        const val LOG_FILE = "adapter-log.txt"

        /** A chooser for sending a saved file; the receiving app gets read access to this one file only. */
        fun shareIntent(
            uri: String,
            mimeType: String,
            chooserTitle: String,
        ): Intent {
            val send =
                Intent(Intent.ACTION_SEND)
                    .setType(mimeType)
                    .putExtra(Intent.EXTRA_STREAM, uri.toUri())
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            return Intent.createChooser(send, chooserTitle)
        }
    }
}

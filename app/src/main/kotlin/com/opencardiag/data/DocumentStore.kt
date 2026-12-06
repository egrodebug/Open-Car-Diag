package com.opencardiag.data

import android.content.ContentResolver
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Reads and writes documents the user picked with the system file picker (Storage Access Framework). */
interface DocumentStore {
    suspend fun write(
        uri: String,
        text: String,
    )

    suspend fun read(uri: String): String
}

class ContentDocumentStore(
    private val resolver: ContentResolver,
    private val ioDispatcher: CoroutineDispatcher,
) : DocumentStore {
    override suspend fun write(
        uri: String,
        text: String,
    ) = withContext(ioDispatcher) {
        // "wt" truncates: overwriting a longer old backup must not leave its tail behind.
        val stream = resolver.openOutputStream(uri.toUri(), "wt") ?: throw IOException("cannot open document")
        stream.bufferedWriter().use { it.write(text) }
    }

    override suspend fun read(uri: String): String =
        withContext(ioDispatcher) {
            val stream = resolver.openInputStream(uri.toUri()) ?: throw IOException("cannot open document")
            stream.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > MAX_BYTES) throw IOException("document too large")
                }
                out.toString(Charsets.UTF_8.name())
            }
        }

    private companion object {
        /** Far larger than any real garage; stops a wrong pick (a video) from filling memory. */
        const val MAX_BYTES = 8 * 1024 * 1024
    }
}

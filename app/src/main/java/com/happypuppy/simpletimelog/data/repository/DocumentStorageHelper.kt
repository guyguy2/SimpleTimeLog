package com.happypuppy.simpletimelog.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Storage Access Framework helper for reading and writing UTF-8 backup and export documents.
 */
@Singleton
open class DocumentStorageHelper @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    open fun writeUtf8(uri: Uri, content: String) {
        val out = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IOException("Unable to open output stream for document")
        out.use { it.write(content.toByteArray(Charsets.UTF_8)) }
    }

    open fun readBoundedUtf8(uri: Uri): String? {
        val contentResolver = context.contentResolver
        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    val reportedSize = cursor.getLong(sizeIdx)
                    if (reportedSize > BackupManager.MAX_IMPORT_BYTES) {
                        throw IOException("Backup file exceeds maximum supported size")
                    }
                }
            }
        }
        return contentResolver.openInputStream(uri)?.use { stream ->
            BackupManager.readBoundedUtf8(stream, BackupManager.MAX_IMPORT_BYTES)
        }
    }
}

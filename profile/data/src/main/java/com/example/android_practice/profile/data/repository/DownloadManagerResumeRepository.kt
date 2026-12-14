package com.example.android_practice.profile.data.repository

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.ParcelFileDescriptor
import androidx.core.net.toUri
import com.example.android_practice.profile.domain.model.ResumeDocument
import com.example.android_practice.profile.domain.model.ResumeError
import com.example.android_practice.profile.domain.model.ResumeException
import com.example.android_practice.profile.domain.repository.ResumeRepository
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal class DownloadManagerResumeRepository(context: Context) : ResumeRepository {
    private val downloads = context.getSystemService(DownloadManager::class.java)
    private val mutex = Mutex()

    override suspend fun download(url: String): ResumeDocument = withContext(Dispatchers.IO) {
        val source = parseUrl(url)
        mutex.withLock {
            try {
                findExistingDownload(source) ?: downloadPdf(source)
            } catch (error: CancellationException) {
                throw error
            } catch (error: IOException) {
                throw ResumeException(ResumeError.STORAGE, error)
            } catch (error: SecurityException) {
                throw ResumeException(ResumeError.STORAGE, error)
            } catch (error: IllegalArgumentException) {
                throw ResumeException(ResumeError.STORAGE, error)
            } catch (error: IllegalStateException) {
                throw ResumeException(ResumeError.STORAGE, error)
            }
        }
    }

    private fun findExistingDownload(source: Uri): ResumeDocument? {
        val query = DownloadManager.Query().setFilterByStatus(DownloadManager.STATUS_SUCCESSFUL)
        return downloads.query(query)?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)
            val urlColumn = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_URI)
            val titleColumn = cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)
            while (cursor.moveToNext()) {
                if (cursor.getString(urlColumn) != source.toString() || cursor.getString(titleColumn) != TITLE) continue
                val id = cursor.getLong(idColumn)
                val document = try {
                    readPdf(id)
                } catch (_: IOException) {
                    null
                } catch (_: ResumeException) {
                    null
                }
                if (document != null) return@use document
            }
            null
        }
    }

    private suspend fun downloadPdf(source: Uri): ResumeDocument {
        val request = DownloadManager.Request(source)
            .setTitle(TITLE)
            .setMimeType("application/pdf")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "resume-${UUID.randomUUID()}.pdf")
        val id = downloads.enqueue(request)
        if (id < 0) throw ResumeException(ResumeError.STORAGE)

        var keepFile = false
        try {
            val document = withTimeoutOrNull(TIMEOUT_MILLIS) { awaitPdf(id) }
                ?: throw ResumeException(ResumeError.NETWORK)
            keepFile = true
            return document
        } finally {
            if (!keepFile) runCatching { downloads.remove(id) }
        }
    }

    private suspend fun awaitPdf(id: Long): ResumeDocument {
        val query = DownloadManager.Query().setFilterById(id)
        while (true) {
            val ready = downloads.query(query)?.use { cursor ->
                if (!cursor.moveToFirst()) throw ResumeException(ResumeError.STORAGE)
                val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val bytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                if (bytes > MAX_BYTES || total > MAX_BYTES) throw ResumeException(ResumeError.INVALID_FILE)
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> true
                    DownloadManager.STATUS_FAILED -> {
                        val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                        throw ResumeException(failureReason(reason))
                    }
                    else -> false
                }
            } ?: throw ResumeException(ResumeError.STORAGE)
            if (ready) return readPdf(id)
            delay(POLL_INTERVAL_MILLIS)
        }
    }

    private fun readPdf(id: Long): ResumeDocument {
        val uri = downloads.getUriForDownloadedFile(id) ?: throw ResumeException(ResumeError.STORAGE)
        if (uri.scheme != "content") throw ResumeException(ResumeError.STORAGE)
        val descriptor = downloads.openDownloadedFile(id)
        ParcelFileDescriptor.AutoCloseInputStream(descriptor).use { input ->
            if (descriptor.statSize > MAX_BYTES) throw ResumeException(ResumeError.INVALID_FILE)
            val header = ByteArray(1024)
            var count = 0
            while (count < header.size) {
                val read = input.read(header, count, header.size - count)
                if (read <= 0) break
                count += read
            }
            if (!String(header, 0, count, Charsets.UTF_8).trimStart('\uFEFF', ' ', '\r', '\n', '\t').startsWith("%PDF-")) {
                throw ResumeException(ResumeError.INVALID_FILE)
            }
        }
        return ResumeDocument(uri.toString())
    }

    private fun parseUrl(url: String): Uri {
        val parsed = try {
            URI(url.trim())
        } catch (error: URISyntaxException) {
            throw ResumeException(ResumeError.INVALID_URL, error)
        }
        val supportedScheme = parsed.scheme.equals("http", ignoreCase = true) ||
            parsed.scheme.equals("https", ignoreCase = true)
        if (!supportedScheme || parsed.host.isNullOrBlank() || parsed.port !in -1..65535) {
            throw ResumeException(ResumeError.INVALID_URL)
        }
        return parsed.toASCIIString().toUri().normalizeScheme()
    }

    private fun failureReason(reason: Int): ResumeError = when (reason) {
        DownloadManager.ERROR_FILE_ERROR,
        DownloadManager.ERROR_INSUFFICIENT_SPACE,
        DownloadManager.ERROR_DEVICE_NOT_FOUND,
        DownloadManager.ERROR_FILE_ALREADY_EXISTS -> ResumeError.STORAGE
        DownloadManager.ERROR_UNHANDLED_HTTP_CODE,
        DownloadManager.ERROR_TOO_MANY_REDIRECTS,
        in 400..599 -> ResumeError.SERVER
        else -> ResumeError.NETWORK
    }

    private companion object {
        const val TITLE = "Resume"
        const val MAX_BYTES = 20L * 1024 * 1024
        const val TIMEOUT_MILLIS = 120_000L
        const val POLL_INTERVAL_MILLIS = 500L
    }
}

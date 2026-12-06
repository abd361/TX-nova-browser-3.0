package com.example.browser

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import com.example.data.local.BrowserRepository
import com.example.data.local.DownloadEntity
import com.example.data.model.DownloadStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TxNovaDownloadManager(
    private val context: Context,
    private val repository: BrowserRepository,
) {
    private val systemDownloadManager: DownloadManager =
        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager

    suspend fun enqueueDownload(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
    ): Result<String> = withContext(Dispatchers.IO) {
        val parsed = runCatching { Uri.parse(url) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            repository.insertDownload(
                DownloadEntity(
                    systemDownloadId = -1L,
                    fileName = fileName,
                    url = url,
                    mimeType = mimeType ?: "application/octet-stream",
                    status = DownloadStatus.FAILED,
                    errorReason = "Only HTTP and HTTPS downloads are supported.",
                ),
            )
            return@withContext Result.failure(IllegalArgumentException("Unsupported download scheme"))
        }

        val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .ifBlank { "download_${System.currentTimeMillis()}" }
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: "application/octet-stream"

        return@withContext runCatching {
            val request = DownloadManager.Request(parsed).apply {
                setTitle(guessedName)
                setDescription("Downloaded via TX NOVA")
                setMimeType(resolvedMime)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)

                if (!userAgent.isNullOrBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }
                val cookies = CookieManager.getInstance().getCookie(url)
                if (!cookies.isNullOrBlank()) {
                    addRequestHeader("Cookie", cookies)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, guessedName)
                } else {
                    setDestinationInExternalFilesDir(
                        context,
                        Environment.DIRECTORY_DOWNLOADS,
                        guessedName,
                    )
                }
            }

            val downloadId = systemDownloadManager.enqueue(request)
            repository.insertDownload(
                DownloadEntity(
                    systemDownloadId = downloadId,
                    fileName = guessedName,
                    url = url,
                    mimeType = resolvedMime,
                    status = DownloadStatus.QUEUED,
                ),
            )
            guessedName
        }.onFailure { error ->
            repository.insertDownload(
                DownloadEntity(
                    systemDownloadId = -1L,
                    fileName = guessedName,
                    url = url,
                    mimeType = resolvedMime,
                    status = DownloadStatus.FAILED,
                    errorReason = error.localizedMessage ?: "Failed to start download",
                ),
            )
        }
    }

    suspend fun syncActiveDownloads(): Boolean = withContext(Dispatchers.IO) {
        val active = repository.getActiveDownloads()
        if (active.isEmpty()) return@withContext false

        var stillRunning = false
        for (item in active) {
            if (item.systemDownloadId <= 0L) continue
            val query = DownloadManager.Query().setFilterById(item.systemDownloadId)
            var cursor: Cursor? = null
            try {
                cursor = systemDownloadManager.query(query)
                if (cursor != null && cursor.moveToFirst()) {
                    val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val downloadedCol = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val totalCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    val reasonCol = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                    val localUriCol = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)

                    val sysStatus = if (statusCol >= 0) cursor.getInt(statusCol) else DownloadManager.STATUS_FAILED
                    val downloadedBytes = if (downloadedCol >= 0) cursor.getLong(downloadedCol) else item.downloadedBytes
                    val totalBytes = if (totalCol >= 0) cursor.getLong(totalCol) else item.totalBytes
                    val reasonCode = if (reasonCol >= 0) cursor.getInt(reasonCol) else 0
                    val localUri = if (localUriCol >= 0) cursor.getString(localUriCol) else item.localUri

                    val mappedStatus = when (sysStatus) {
                        DownloadManager.STATUS_PENDING -> {
                            stillRunning = true
                            DownloadStatus.QUEUED
                        }
                        DownloadManager.STATUS_RUNNING -> {
                            stillRunning = true
                            DownloadStatus.RUNNING
                        }
                        DownloadManager.STATUS_PAUSED -> {
                            stillRunning = true
                            DownloadStatus.PAUSED
                        }
                        DownloadManager.STATUS_SUCCESSFUL -> DownloadStatus.COMPLETED
                        else -> DownloadStatus.FAILED
                    }

                    val errorReason = if (mappedStatus == DownloadStatus.FAILED) {
                        mapErrorReason(reasonCode)
                    } else {
                        null
                    }

                    val resolvedUri = if (mappedStatus == DownloadStatus.COMPLETED) {
                        systemDownloadManager.getUriForDownloadedFile(item.systemDownloadId)?.toString()
                            ?: localUri
                    } else {
                        localUri
                    }

                    repository.updateDownload(
                        item.copy(
                            downloadedBytes = downloadedBytes,
                            totalBytes = totalBytes,
                            status = mappedStatus,
                            errorReason = errorReason,
                            localUri = resolvedUri,
                        ),
                    )
                } else {
                    repository.updateDownload(
                        item.copy(
                            status = DownloadStatus.FAILED,
                            errorReason = "Download was canceled or removed from system queue.",
                        ),
                    )
                }
            } finally {
                cursor?.close()
            }
        }
        stillRunning
    }

    fun openDownloadedFile(download: DownloadEntity): Boolean {
        val uri: Uri = if (download.systemDownloadId > 0L) {
            systemDownloadManager.getUriForDownloadedFile(download.systemDownloadId)
                ?: download.localUri?.let { Uri.parse(it) }
        } else {
            download.localUri?.let { Uri.parse(it) }
        } ?: return false

        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, download.mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun removeDownload(download: DownloadEntity) = withContext(Dispatchers.IO) {
        if (download.systemDownloadId > 0L &&
            (download.status == DownloadStatus.QUEUED ||
                download.status == DownloadStatus.RUNNING ||
                download.status == DownloadStatus.PAUSED)
        ) {
            runCatching { systemDownloadManager.remove(download.systemDownloadId) }
        }
        repository.deleteDownloadById(download.id)
    }

    private fun mapErrorReason(reason: Int): String = when (reason) {
        DownloadManager.ERROR_CANNOT_RESUME -> "Cannot resume download."
        DownloadManager.ERROR_DEVICE_NOT_FOUND -> "Storage device not found."
        DownloadManager.ERROR_FILE_ALREADY_EXISTS -> "A file with this name already exists."
        DownloadManager.ERROR_FILE_ERROR -> "Local file storage error."
        DownloadManager.ERROR_HTTP_DATA_ERROR -> "Network data transfer interrupted."
        DownloadManager.ERROR_INSUFFICIENT_SPACE -> "Insufficient storage space."
        DownloadManager.ERROR_TOO_MANY_REDIRECTS -> "Too many server redirects."
        DownloadManager.ERROR_UNHANDLED_HTTP_CODE -> "Server returned an unsupported error code."
        else -> "Download failed (code $reason)."
    }
}

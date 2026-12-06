package com.example.data.local

import com.example.data.model.BrowserSettings
import com.example.data.model.SearchEngine
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow

class BrowserRepository(
    private val bookmarkDao: BookmarkDao,
    private val downloadDao: DownloadDao,
    private val settingsDataStore: SettingsDataStore,
) {
    val bookmarksFlow: Flow<List<BookmarkEntity>> = bookmarkDao.observeBookmarks()
    val foldersFlow: Flow<List<String>> = bookmarkDao.observeFolders()
    val downloadsFlow: Flow<List<DownloadEntity>> = downloadDao.observeDownloads()
    val settingsFlow: Flow<BrowserSettings> = settingsDataStore.settingsFlow

    suspend fun addBookmark(title: String, url: String, folder: String) {
        val cleanFolder = folder.trim().ifEmpty { "General" }
        val cleanTitle = title.trim().ifEmpty { url }
        val existing = bookmarkDao.findByUrl(url)
        if (existing != null) {
            bookmarkDao.update(existing.copy(title = cleanTitle, folder = cleanFolder))
        } else {
            bookmarkDao.insert(BookmarkEntity(title = cleanTitle, url = url, folder = cleanFolder))
        }
    }

    suspend fun updateBookmark(bookmark: BookmarkEntity) {
        bookmarkDao.update(
            bookmark.copy(
                title = bookmark.title.trim().ifEmpty { bookmark.url },
                folder = bookmark.folder.trim().ifEmpty { "General" },
            ),
        )
    }

    suspend fun deleteBookmarkById(id: Long) = bookmarkDao.deleteById(id)

    suspend fun deleteBookmarkByUrl(url: String) = bookmarkDao.deleteByUrl(url)

    suspend fun insertDownload(download: DownloadEntity): Long = downloadDao.insert(download)

    suspend fun updateDownload(download: DownloadEntity) = downloadDao.update(download)

    suspend fun getActiveDownloads(): List<DownloadEntity> = downloadDao.getActiveDownloads()

    suspend fun deleteDownloadById(id: Long) = downloadDao.deleteById(id)

    suspend fun clearCompletedDownloads() = downloadDao.deleteCompletedAndFailed()

    suspend fun updateThemeMode(mode: ThemeMode) = settingsDataStore.updateThemeMode(mode)
    suspend fun updateSearchEngine(engine: SearchEngine) = settingsDataStore.updateSearchEngine(engine)
    suspend fun setJavaScriptEnabled(enabled: Boolean) = settingsDataStore.setJavaScriptEnabled(enabled)
    suspend fun setDesktopSiteDefault(enabled: Boolean) = settingsDataStore.setDesktopSiteDefault(enabled)
    suspend fun setBlockThirdPartyCookies(enabled: Boolean) = settingsDataStore.setBlockThirdPartyCookies(enabled)
    suspend fun setClearDataOnExit(enabled: Boolean) = settingsDataStore.setClearDataOnExit(enabled)
    suspend fun setSearchSuggestionsEnabled(enabled: Boolean) = settingsDataStore.setSearchSuggestionsEnabled(enabled)
    suspend fun setShowQuickShortcuts(enabled: Boolean) = settingsDataStore.setShowQuickShortcuts(enabled)
    suspend fun setShowGreeting(enabled: Boolean) = settingsDataStore.setShowGreeting(enabled)
    suspend fun setOpenDownloadsOnStart(enabled: Boolean) = settingsDataStore.setOpenDownloadsOnStart(enabled)
}

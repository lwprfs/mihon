package eu.kanade.tachiyomi.data.export

import android.content.Context
import android.net.Uri
import android.util.Log
import eu.kanade.domain.manga.interactor.UpdateManga
import eu.kanade.tachiyomi.data.backup.models.BackupCovers
import eu.kanade.tachiyomi.data.cache.CoverCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import mihon.core.archive.ArchiveReader
import tachiyomi.domain.manga.interactor.GetFavorites

object CustomCoverRestorer {

    suspend fun restoreFromZip(
        context: Context,
        uri: Uri,
        coverCache: CoverCache,
        getFavorites: GetFavorites,
        updateManga: UpdateManga,
        onRestoreComplete: () -> Unit,
        onRestoreFailure: () -> Unit,
    ) {
        withContext(Dispatchers.IO) {
            val contentResolver = context.contentResolver

            try {
                val pfd = contentResolver.openFileDescriptor(uri, "r") ?: return@withContext onRestoreFailure()
                ArchiveReader(pfd).use { archiveReader ->
                    var protoData: ByteArray? = null

                    archiveReader.useEntries { entries ->
                        entries.forEach { entry ->
                            if (entry.name == "manga_urls.proto") {
                                archiveReader.getInputStream(entry.name)?.use { stream ->
                                    protoData = stream.readBytes()
                                }
                            }
                        }
                    }

                    val data = protoData
                    if (data == null) {
                        onRestoreFailure()
                        return@withContext
                    }

                    val backupCovers = ProtoBuf.decodeFromByteArray<BackupCovers>(data)
                    val mangas = getFavorites.await()
                    val expectedFiles = backupCovers.covers.associateBy { it.filename }

                    val restoredMangaIds = mutableListOf<Long>()

                    ArchiveReader(contentResolver.openFileDescriptor(uri, "r")!!).use { imageReader ->
                        imageReader.useEntries { entries ->
                            entries.forEach { entry ->
                                val backupCover = expectedFiles[entry.name] ?: return@forEach
                                val matchingManga = mangas.find {
                                    it.url == backupCover.mangaUrl && it.source == backupCover.sourceId
                                } ?: return@forEach

                                imageReader.getInputStream(entry.name)?.use { imageStream ->
                                    coverCache.setCustomCoverToCache(matchingManga, imageStream)
                                    restoredMangaIds += matchingManga.id
                                }
                            }
                        }
                    }

                    // Changes the image cache key, so the new covers are shown
                    restoredMangaIds.forEach { updateManga.awaitUpdateCoverLastModified(it) }

                    onRestoreComplete()
                }
            } catch (e: Exception) {
                Log.e("CustomCoverRestorer", "Restore failed", e)
                onRestoreFailure()
            }
        }
    }
}

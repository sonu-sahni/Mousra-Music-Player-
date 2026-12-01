package com.example.data.scanner

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import com.example.data.local.entity.SongEntity
import com.example.domain.ai.MoodClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalAudioScanner(
    private val context: Context,
    private val moodClassifier: MoodClassifier
) {
    private val supportedMimeTypes = setOf(
        "audio/mpeg", "audio/mp3", "audio/flac", "audio/x-flac",
        "audio/wav", "audio/x-wav", "audio/mp4", "audio/ogg"
    )

    suspend fun scanDeviceAudio(): List<SongEntity> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<SongEntity>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.IS_MUSIC
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= 15000"

        try {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                while (cursor.moveToNext()) {
                    val mime = cursor.getString(mimeCol)?.lowercase()
                    if (mime != null && mime !in supportedMimeTypes && !mime.startsWith("audio/")) continue

                    val id = cursor.getLong(idCol)
                    val title = cursor.getString(titleCol).orEmpty().ifBlank { "Unknown Track" }
                    val artist = cursor.getString(artistCol).orEmpty()
                        .let { if (it == "<unknown>" || it.isBlank()) "Unknown Artist" else it }
                    val album = cursor.getString(albumCol).orEmpty().ifBlank { "Single" }
                    val albumId = cursor.getLong(albumIdCol)
                    val durationMs = cursor.getLong(durationCol)
                    val dateAdded = cursor.getLong(dateCol)

                    val contentUri = ContentUris.withAppendedId(collection, id).toString()
                    val artworkUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()

                    val analysis = moodClassifier.analyze(
                        title = title,
                        artist = artist,
                        album = album,
                        genre = null,
                        durationMs = durationMs,
                        mimeType = mime
                    )

                    songs.add(
                        SongEntity(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = durationMs,
                            contentUri = contentUri,
                            artworkUri = artworkUri,
                            genre = null,
                            mimeType = mime,
                            dateAddedSec = dateAdded,
                            mood = analysis.primaryMood,
                            featureVector = analysis.featureVector
                        )
                    )
                }
            }
        } catch (_: SecurityException) {
            // Permission not yet granted — return empty safely
        }
        songs
    }

    suspend fun importFromUri(uri: Uri): SongEntity? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Transient URI grant still playable during current session
        }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                ?: "Imported Track"
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: "Imported"
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(1_000L) ?: 180_000L
            val mime = context.contentResolver.getType(uri)

            val analysis = moodClassifier.analyze(title, artist, album, genre, durationMs, mime)
            SongEntity(
                id = uri.toString().hashCode().toLong() and 0x7FFFFFFFL or (1L shl 40),
                title = title,
                artist = artist,
                album = album,
                albumId = 0L,
                durationMs = durationMs,
                contentUri = uri.toString(),
                artworkUri = null,
                genre = genre,
                mimeType = mime,
                dateAddedSec = System.currentTimeMillis() / 1000L,
                mood = analysis.primaryMood,
                featureVector = analysis.featureVector
            )
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}

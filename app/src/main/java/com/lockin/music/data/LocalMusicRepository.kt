package com.lockin.music.data

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object LocalMusicRepository {

    private val ALBUM_ART_URI: Uri = Uri.parse("content://media/external/audio/albumart")

    suspend fun loadTracks(context: Context): List<AudioTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<AudioTrack>()
        val seenIds = HashSet<Long>()
        val seenNames = HashSet<String>()
        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.TRACK)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Audio.Media.DATA)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.BITRATE)
            }
        }.toTypedArray()

        val selection = "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%') AND ${MediaStore.Audio.Media.DURATION} >= 5000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
            val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                -1
            }
            @Suppress("DEPRECATION")
            val dataCol = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            } else {
                -1
            }
            val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
            } else {
                -1
            }

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Unknown Track"
                val rawArtist = cursor.getString(artistCol)
                val artist = if (rawArtist.isNullOrBlank() || rawArtist == "<unknown>") "Ambient Artist" else rawArtist
                val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() } ?: "Local Collection"
                val albumId = cursor.getLong(albumIdCol)
                val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                val mimeType = cursor.getString(mimeCol) ?: "audio/mpeg"
                val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                val trackNumber = if (trackCol >= 0) cursor.getInt(trackCol).coerceAtLeast(0) else 0
                val bitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol).coerceAtLeast(0) else 0

                val folderPath = when {
                    relPathCol >= 0 -> cursor.getString(relPathCol)?.trimEnd('/') ?: "Music"
                    dataCol >= 0 -> File(cursor.getString(dataCol) ?: "").parent ?: "Music"
                    else -> "Music"
                }
                val folderName = folderPath.substringAfterLast('/').ifBlank { "Music" }

                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val albumArtUri = ContentUris.withAppendedId(ALBUM_ART_URI, albumId)

                if (seenIds.add(id)) {
                    seenNames.add("$folderPath/$title")
                    tracks.add(
                        AudioTrack(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = durationMs,
                            contentUri = contentUri,
                            albumArtUri = albumArtUri,
                            folderName = folderName,
                            folderPath = folderPath,
                            mimeType = mimeType,
                            bitrate = bitrate,
                            sampleRate = 0,
                            sizeBytes = sizeBytes,
                            albumId = albumId,
                            trackNumber = trackNumber
                        )
                    )
                }
            }
        }

        // Also query MediaStore.Files for .opus and .webm (YouTube Opus) that MediaStore.Audio may skip
        runCatching {
            val filesUri = MediaStore.Files.getContentUri("external")
            val fileProjection = buildList {
                add(MediaStore.Files.FileColumns._ID)
                add(MediaStore.Files.FileColumns.DISPLAY_NAME)
                add(MediaStore.Files.FileColumns.MIME_TYPE)
                add(MediaStore.Files.FileColumns.SIZE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.Files.FileColumns.RELATIVE_PATH)
                    add(MediaStore.Files.FileColumns.DURATION)
                }
            }.toTypedArray()

            val fileSelection = "${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.opus' OR ${MediaStore.Files.FileColumns.DISPLAY_NAME} LIKE '%.webm'"
            context.contentResolver.query(
                filesUri,
                fileProjection,
                fileSelection,
                null,
                "${MediaStore.Files.FileColumns.DISPLAY_NAME} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val fIdCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
                val fNameCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DISPLAY_NAME)
                val fMimeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MIME_TYPE)
                val fSizeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.SIZE)
                val fRelCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Files.FileColumns.RELATIVE_PATH)
                } else -1
                val fDurCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Files.FileColumns.DURATION)
                } else -1

                while (cursor.moveToNext()) {
                    val fId = cursor.getLong(fIdCol)
                    val displayName = cursor.getString(fNameCol) ?: continue
                    val title = displayName.substringBeforeLast('.')
                    val folderPath = if (fRelCol >= 0) cursor.getString(fRelCol)?.trimEnd('/') ?: "Downloads" else "Downloads"
                    if (!seenIds.add(fId) || !seenNames.add("$folderPath/$title")) continue

                    val folderName = folderPath.substringAfterLast('/').ifBlank { "Downloads" }
                    val mime = cursor.getString(fMimeCol) ?: if (displayName.endsWith(".opus", true)) "audio/opus" else "audio/webm"
                    val sizeBytes = cursor.getLong(fSizeCol).coerceAtLeast(0L)
                    val durationMs = if (fDurCol >= 0) cursor.getLong(fDurCol).coerceAtLeast(0L) else 0L
                    val contentUri = ContentUris.withAppendedId(filesUri, fId)

                    tracks.add(
                        AudioTrack(
                            id = fId,
                            title = title,
                            artist = "YouTube / Local Opus",
                            album = folderName,
                            durationMs = durationMs,
                            contentUri = contentUri,
                            albumArtUri = contentUri,
                            folderName = folderName,
                            folderPath = folderPath,
                            mimeType = mime,
                            bitrate = 0,
                            sampleRate = 48000,
                            sizeBytes = sizeBytes
                        )
                    )
                }
            }
        }
        tracks.sortedBy { it.title.lowercase() }
    }

    suspend fun loadTrackFromUri(context: Context, uri: Uri): AudioTrack = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var durationMs = 0L
        var bitrate = 0
        var sampleRate = 0
        var mimeType = context.contentResolver.getType(uri) ?: "audio/*"

        try {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            bitrate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                sampleRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)?.let { mimeType = it }
        } catch (_: Exception) {
            // Fallback to display name
        } finally {
            runCatching { retriever.release() }
        }

        val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }?.substringBeforeLast('.')

        AudioTrack(
            id = uri.toString().hashCode().toLong(),
            title = title?.takeIf { it.isNotBlank() } ?: displayName ?: "Audio File",
            artist = artist?.takeIf { it.isNotBlank() } ?: "Local File",
            album = album?.takeIf { it.isNotBlank() } ?: "Picked File",
            durationMs = durationMs,
            contentUri = uri,
            albumArtUri = uri,
            folderName = "Picked Files",
            folderPath = "Picked Files",
            mimeType = mimeType,
            bitrate = bitrate,
            sampleRate = sampleRate,
            sizeBytes = 0L
        )
    }
}

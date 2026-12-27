package com.jarvis.family.music

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import com.jarvis.family.domain.model.MusicTrack

/** Reads locally stored audio from MediaStore and resolves imported SAF document URIs. */
class MusicRepository(private val context: Context) {
    private val albumArtBase = Uri.parse("content://media/external/audio/albumart")

    fun queryLocalTracks(): List<MusicTrack> {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.IS_MUSIC
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} = 1 AND ${MediaStore.Audio.Media.DURATION} > 1000"
        val tracks = mutableListOf<MusicTrack>()
        val cursor = runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection, selection, null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )
        }.getOrNull() ?: return tracks
        cursor.use { cursor: Cursor ->
            val idIdx = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
            val titleIdx = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
            val artistIdx = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            val albumIdx = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
            val durationIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
            val albumIdIdx = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIdx)
                val uri = Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id.toString()).toString()
                val albumId = cursor.getLong(albumIdIdx)
                tracks.add(
                    MusicTrack(
                        id = "media:$id",
                        uri = uri,
                        title = cursor.getString(titleIdx) ?: "Unknown title",
                        artist = cursor.getString(artistIdx)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown artist",
                        album = cursor.getString(albumIdx) ?: "",
                        durationMs = cursor.getLong(durationIdx),
                        albumArtUri = if (albumId > 0) Uri.withAppendedPath(albumArtBase, albumId.toString()).toString() else null
                    )
                )
            }
        }
        return tracks
    }

    /** Reads display metadata for a user-imported SAF audio document. */
    fun documentTrack(uri: Uri): MusicTrack? {
        val name = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Imported audio"
        val displayName = context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) ?: name else name
        } ?: name
        val cleanTitle = displayName.substringBeforeLast('.')
        return MusicTrack(
            id = "saf:$uri",
            uri = uri.toString(),
            title = cleanTitle,
            artist = "Local file",
            album = "Imported",
            durationMs = 0L,
            isLocalImport = true
        )
    }

    fun findByTitle(tracks: List<MusicTrack>, query: String): MusicTrack? {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return tracks.firstOrNull()
        return tracks.firstOrNull { it.title.lowercase() == needle }
            ?: tracks.firstOrNull { needle in it.title.lowercase() }
            ?: tracks.firstOrNull { needle in it.artist.lowercase() }
    }
}

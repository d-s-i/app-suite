package app.local.music

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Locale

internal class MusicIndexStore(context: Context, name: String = "music-index.db") :
    SQLiteOpenHelper(context, name, null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE tracks (
            document_id TEXT PRIMARY KEY NOT NULL, name TEXT NOT NULL, size INTEGER, modified INTEGER,
            title TEXT, artist TEXT, duration INTEGER, sort_name TEXT NOT NULL, added_at INTEGER)""")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) db.execSQL("ALTER TABLE tracks ADD COLUMN added_at INTEGER")
        // Version 2 held Flow's discovery times, not Android's MediaStore dates.
        if (oldVersion == 2) db.execSQL("UPDATE tracks SET added_at = NULL")
    }

    // MusicFolder accepts exactly one tree: primary:Music on the system document provider.
    fun read(): List<IndexedTrack> = readableDatabase.rawQuery(
        "SELECT document_id, name, size, modified, title, artist, duration, added_at FROM tracks ORDER BY sort_name, document_id",
        null,
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                val document = MusicDocument(cursor.getString(0), cursor.getString(1),
                    if (cursor.isNull(2)) null else cursor.getLong(2),
                    if (cursor.isNull(3)) null else cursor.getLong(3))
                val tags = cursor.getString(4)?.let { TrackTags(it, cursor.getString(5), cursor.getLong(6)) }
                add(IndexedTrack(document, tags, if (cursor.isNull(7)) null else cursor.getLong(7)))
            }
        }
    }

    fun replace(tracks: List<IndexedTrack>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("tracks", null, null)
            for ((document, tags, addedAt) in tracks) {
                db.insertOrThrow("tracks", null, ContentValues().apply {
                    put("document_id", document.id)
                    put("name", document.name)
                    put("size", document.size)
                    put("modified", document.modified)
                    put("added_at", addedAt)
                    put("title", tags?.title)
                    put("artist", tags?.artist)
                    put("duration", tags?.durationMs)
                    put("sort_name", document.name.lowercase(Locale.ROOT))
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}

package com.example.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

fun SupportSQLiteDatabase.safeAddColumn(table: String, column: String, typeAndConstraints: String) {
    try {
        val cursor = query("PRAGMA table_info(`$table`)")
        var exists = false
        val nameIndex = cursor.getColumnIndex("name")
        while (cursor.moveToNext()) {
            if (nameIndex != -1 && cursor.getString(nameIndex).equals(column, ignoreCase = true)) {
                exists = true
                break
            }
        }
        cursor.close()
        if (!exists) {
            execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $typeAndConstraints")
            android.util.Log.i("DatabaseMigration", "Successfully added column `$column` to `$table`")
        }
    } catch (e: Exception) {
        android.util.Log.w("DatabaseMigration", "safeAddColumn failed on $table.$column: ${e.message}")
    }
}

fun SupportSQLiteDatabase.ensureDatabaseSchema() {
    try {
        // 1. Ensure tracks table exists with all required fields
        execSQL("""
            CREATE TABLE IF NOT EXISTS `tracks` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `artist` TEXT NOT NULL,
                `coverUrl` TEXT NOT NULL,
                `localFilePath` TEXT NOT NULL,
                `sourceUri` TEXT,
                `storageType` TEXT NOT NULL DEFAULT 'APP_PRIVATE',
                `durationMs` INTEGER NOT NULL DEFAULT 0,
                `isPodcast` INTEGER NOT NULL DEFAULT 0,
                `downloadedAt` INTEGER NOT NULL DEFAULT 0,
                `isFavorite` INTEGER NOT NULL DEFAULT 0,
                `isPinned` INTEGER NOT NULL DEFAULT 0,
                `lyrics` TEXT,
                `album` TEXT NOT NULL DEFAULT 'Unknown Album',
                `genre` TEXT NOT NULL DEFAULT 'General',
                `mimeType` TEXT,
                `codec` TEXT,
                `sampleRate` INTEGER,
                `bitrate` INTEGER,
                `bitDepth` INTEGER,
                `channelCount` INTEGER,
                `lastPlaybackPositionMs` INTEGER NOT NULL DEFAULT 0,
                `lastPlayedAt` INTEGER NOT NULL DEFAULT 0,
                `playCount` INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())

        // Ensure every column in tracks matches the Room Entity schema
        safeAddColumn("tracks", "title", "TEXT NOT NULL DEFAULT 'Unknown Title'")
        safeAddColumn("tracks", "artist", "TEXT NOT NULL DEFAULT 'Unknown Artist'")
        safeAddColumn("tracks", "coverUrl", "TEXT NOT NULL DEFAULT ''")
        safeAddColumn("tracks", "localFilePath", "TEXT NOT NULL DEFAULT ''")
        safeAddColumn("tracks", "sourceUri", "TEXT")
        safeAddColumn("tracks", "storageType", "TEXT NOT NULL DEFAULT 'APP_PRIVATE'")
        safeAddColumn("tracks", "durationMs", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn("tracks", "isPodcast", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn("tracks", "downloadedAt", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn("tracks", "isFavorite", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn("tracks", "isPinned", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn("tracks", "lyrics", "TEXT")
        safeAddColumn("tracks", "album", "TEXT NOT NULL DEFAULT 'Unknown Album'")
        safeAddColumn("tracks", "genre", "TEXT NOT NULL DEFAULT 'General'")
        safeAddColumn("tracks", "mimeType", "TEXT")
        safeAddColumn("tracks", "codec", "TEXT")
        safeAddColumn("tracks", "sampleRate", "INTEGER")
        safeAddColumn("tracks", "bitrate", "INTEGER")
        safeAddColumn("tracks", "bitDepth", "INTEGER")
        safeAddColumn("tracks", "channelCount", "INTEGER")
        safeAddColumn("tracks", "lastPlaybackPositionMs", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn("tracks", "lastPlayedAt", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn("tracks", "playCount", "INTEGER NOT NULL DEFAULT 0")

        // 2. Ensure playlists table exists
        execSQL("""
            CREATE TABLE IF NOT EXISTS `playlists` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL DEFAULT 0,
                `customArtworkUri` TEXT
            )
        """.trimIndent())
        safeAddColumn("playlists", "name", "TEXT NOT NULL DEFAULT 'Playlist'")
        safeAddColumn("playlists", "createdAt", "INTEGER NOT NULL DEFAULT 0")
        safeAddColumn("playlists", "customArtworkUri", "TEXT")

        // 3. Ensure playlist_tracks table exists
        execSQL("""
            CREATE TABLE IF NOT EXISTS `playlist_tracks` (
                `playlistId` INTEGER NOT NULL,
                `trackId` INTEGER NOT NULL,
                `sortOrder` INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(`playlistId`, `trackId`)
            )
        """.trimIndent())
        safeAddColumn("playlist_tracks", "sortOrder", "INTEGER NOT NULL DEFAULT 0")
    } catch (e: Exception) {
        android.util.Log.e("DatabaseMigration", "Fatal error ensuring schema integrity", e)
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.ensureDatabaseSchema()
    }
}

val ALL_MIGRATIONS = arrayOf(
    MIGRATION_1_2,
    MIGRATION_2_3,
    MIGRATION_3_4,
    MIGRATION_4_5,
    MIGRATION_5_6,
    MIGRATION_6_7,
    MIGRATION_7_8,
    MIGRATION_8_9,
    MIGRATION_9_10,
    MIGRATION_10_11,
    MIGRATION_11_12
)

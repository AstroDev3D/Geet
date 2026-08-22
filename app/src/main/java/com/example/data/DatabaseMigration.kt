package com.example.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE tracks ADD COLUMN mimeType TEXT")
        database.execSQL("ALTER TABLE tracks ADD COLUMN codec TEXT")
        database.execSQL("ALTER TABLE tracks ADD COLUMN sampleRate INTEGER")
        database.execSQL("ALTER TABLE tracks ADD COLUMN bitrate INTEGER")
        database.execSQL("ALTER TABLE tracks ADD COLUMN bitDepth INTEGER")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE playlists ADD COLUMN customArtworkUri TEXT")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tracks ADD COLUMN codec TEXT")
        db.execSQL("ALTER TABLE tracks ADD COLUMN mimeType TEXT")
        db.execSQL("ALTER TABLE tracks ADD COLUMN bitrate INTEGER")
        db.execSQL("ALTER TABLE tracks ADD COLUMN sampleRate INTEGER")
        db.execSQL("ALTER TABLE tracks ADD COLUMN channelCount INTEGER")
        db.execSQL("ALTER TABLE tracks ADD COLUMN bitDepth INTEGER")
        db.execSQL("ALTER TABLE tracks ADD COLUMN lyrics TEXT")
    }
}

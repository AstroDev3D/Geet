import re

path = "app/src/main/java/com/example/data/DatabaseMigration.kt"
with open(path, "r") as f:
    content = f.read()

migration_code = """val MIGRATION_6_7 = object : Migration(6, 7) {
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
"""

if "MIGRATION_6_7" not in content:
    content += "\n" + migration_code
    with open(path, "w") as f:
        f.write(content)

path_db = "app/src/main/java/com/example/data/AppDatabase.kt"
with open(path_db, "r") as f:
    db_content = f.read()

if "version = 6" in db_content:
    db_content = db_content.replace("version = 6", "version = 7")
    db_content = db_content.replace("MIGRATION_5_6)", "MIGRATION_5_6, MIGRATION_6_7)")
    with open(path_db, "w") as f:
        f.write(db_content)


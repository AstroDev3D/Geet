with open('app/src/main/java/com/example/data/DatabaseMigration.kt', 'r') as f:
    text = f.read()
if "MIGRATION_9_10" not in text:
    text += """
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE tracks ADD COLUMN lastPlayedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE tracks ADD COLUMN playCount INTEGER NOT NULL DEFAULT 0")
    }
}
"""
    with open('app/src/main/java/com/example/data/DatabaseMigration.kt', 'w') as f:
        f.write(text)

with open('app/src/main/java/com/example/data/AppDatabase.kt', 'r') as f:
    text = f.read()
if "MIGRATION_9_10" not in text:
    text = text.replace("version = 9", "version = 10")
    text = text.replace("MIGRATION_8_9)", "MIGRATION_8_9, MIGRATION_9_10)")
    with open('app/src/main/java/com/example/data/AppDatabase.kt', 'w') as f:
        f.write(text)

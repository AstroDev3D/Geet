import re

with open('app/src/main/java/com/example/data/AppDatabase.kt', 'r') as f:
    content = f.read()

content = content.replace(".fallbackToDestructiveMigration()", ".addMigrations(MIGRATION_1_2)")

with open('app/src/main/java/com/example/data/AppDatabase.kt', 'w') as f:
    f.write(content)


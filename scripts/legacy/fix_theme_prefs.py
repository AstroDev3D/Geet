import re

with open("app/src/main/java/com/example/ui/theme/ThemePreferences.kt", "r") as f:
    text = f.read()

# I see it didn't update previously because my previous script checked for "val reduceAnimations" not in text
# Let's forcefully add the missing flows
text = text.replace("val amoledTheme: Flow<Boolean>", "val reduceAnimations: Flow<Boolean>\n    val reduceBlur: Flow<Boolean>\n    val amoledTheme: Flow<Boolean>")
text = text.replace("suspend fun setAmoledTheme", "suspend fun setReduceAnimations(reduce: Boolean)\n    suspend fun setReduceBlur(reduce: Boolean)\n    suspend fun setAmoledTheme")

text = text.replace("override val amoledTheme:", "override val reduceAnimations: Flow<Boolean> = dataStore.data.map { it[REDUCE_ANIMATIONS] ?: false }\n    override val reduceBlur: Flow<Boolean> = dataStore.data.map { it[REDUCE_BLUR] ?: false }\n    override val amoledTheme:")

text = text.replace("override suspend fun setAmoledTheme", "override suspend fun setReduceAnimations(reduce: Boolean) { dataStore.edit { it[REDUCE_ANIMATIONS] = reduce } }\n    override suspend fun setReduceBlur(reduce: Boolean) { dataStore.edit { it[REDUCE_BLUR] = reduce } }\n    override suspend fun setAmoledTheme")

text = text.replace("val AMOLED_THEME =", "val REDUCE_ANIMATIONS = booleanPreferencesKey(\"reduce_animations\")\n        val REDUCE_BLUR = booleanPreferencesKey(\"reduce_blur\")\n        val AMOLED_THEME =")

with open("app/src/main/java/com/example/ui/theme/ThemePreferences.kt", "w") as f:
    f.write(text)


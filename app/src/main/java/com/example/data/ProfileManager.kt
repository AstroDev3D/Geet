package com.example.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ProfileKind { LOCAL }

data class LocalProfile(
    val id: String,
    val name: String,
    val avatarUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

class ProfileManager(context: Context) {
    private val appContext = context.applicationContext ?: context
    private val prefs = appContext.getSharedPreferences("profiles", Context.MODE_PRIVATE)
    private val lock = Any()

    private val _profiles = MutableStateFlow(loadProfiles())
    val profiles: StateFlow<List<LocalProfile>> = _profiles.asStateFlow()

    private val _activeProfileId = MutableStateFlow(prefs.getString("active_profile", null))
    val activeProfileId: StateFlow<String?> = _activeProfileId.asStateFlow()

    init { ensureDefaultProfile() }

    fun activeProfile(): LocalProfile? = _profiles.value.firstOrNull { it.id == _activeProfileId.value }

    fun addProfile(name: String): LocalProfile = synchronized(lock) {
        val profile = LocalProfile(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Profile" }
        )
        val next = _profiles.value + profile
        saveProfiles(next)
        profile
    }

    fun setActive(id: String) = synchronized(lock) {
        if (_profiles.value.none { it.id == id }) return@synchronized
        prefs.edit { putString("active_profile", id) }
        _activeProfileId.value = id
    }

    fun rename(id: String, name: String) = synchronized(lock) {
        val cleaned = name.trim()
        if (cleaned.isBlank()) return@synchronized
        saveProfiles(_profiles.value.map { if (it.id == id) it.copy(name = cleaned) else it })
    }

    fun remove(id: String): Boolean = synchronized(lock) {
        if (_profiles.value.size <= 1) return@synchronized false
        val next = _profiles.value.filterNot { it.id == id }
        saveProfiles(next)
        if (_activeProfileId.value == id) {
            val fallbackId = next.first().id
            prefs.edit { putString("active_profile", fallbackId) }
            _activeProfileId.value = fallbackId
        }
        true
    }

    private fun ensureDefaultProfile() = synchronized(lock) {
        if (_profiles.value.isNotEmpty()) {
            if (_activeProfileId.value == null || _profiles.value.none { it.id == _activeProfileId.value }) {
                val firstId = _profiles.value.first().id
                prefs.edit { putString("active_profile", firstId) }
                _activeProfileId.value = firstId
            }
            return@synchronized
        }
        val profile = LocalProfile(id = UUID.randomUUID().toString(), name = "Local profile")
        saveProfiles(listOf(profile))
        prefs.edit { putString("active_profile", profile.id) }
        _activeProfileId.value = profile.id
    }

    private fun saveProfiles(profiles: List<LocalProfile>) {
        val array = JSONArray()
        profiles.forEach {
            array.put(JSONObject().apply {
                put("id", it.id)
                put("name", it.name)
                put("avatarUri", it.avatarUri ?: "")
                put("createdAt", it.createdAt)
            })
        }
        prefs.edit { putString("profiles", array.toString()) }
        _profiles.value = profiles
    }

    private fun loadProfiles(): List<LocalProfile> {
        val raw = prefs.getString("profiles", null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val id = item.optString("id", "")
                    val name = item.optString("name", "")
                    if (id.isBlank() || name.isBlank()) continue
                    add(
                        LocalProfile(
                            id = id,
                            name = name,
                            avatarUri = item.optString("avatarUri").takeIf { it.isNotBlank() },
                            createdAt = item.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

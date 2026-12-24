package com.example.data

import android.content.Context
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
    private val prefs = context.getSharedPreferences("profiles", Context.MODE_PRIVATE)
    
    private val _profiles = MutableStateFlow(loadProfiles())
    val profiles: StateFlow<List<LocalProfile>> = _profiles.asStateFlow()

    private val _activeProfileId = MutableStateFlow(prefs.getString("active_profile", null))
    val activeProfileId: StateFlow<String?> = _activeProfileId.asStateFlow()

    init { ensureDefaultProfile() }

    fun activeProfile(): LocalProfile? = _profiles.value.firstOrNull { it.id == _activeProfileId.value }

    fun addProfile(name: String): LocalProfile {
        val profile = LocalProfile(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Profile" }
        )
        val next = _profiles.value + profile
        saveProfiles(next)
        return profile
    }

    fun setActive(id: String) {
        if (_profiles.value.none { it.id == id }) return
        prefs.edit().putString("active_profile", id).apply()
        _activeProfileId.value = id
    }

    fun rename(id: String, name: String) {
        val cleaned = name.trim()
        if (cleaned.isBlank()) return
        saveProfiles(_profiles.value.map { if (it.id == id) it.copy(name = cleaned) else it })
    }

    fun remove(id: String): Boolean {
        if (_profiles.value.size <= 1) return false
        val next = _profiles.value.filterNot { it.id == id }
        saveProfiles(next)
        if (_activeProfileId.value == id) { setActive(next.first().id) }
        return true
    }

    private fun ensureDefaultProfile() {
        if (_profiles.value.isNotEmpty()) {
            if (_activeProfileId.value == null) {
                setActive(_profiles.value.first().id)
            }
            return
        }
        val profile = LocalProfile(id = UUID.randomUUID().toString(), name = "Local profile")
        saveProfiles(listOf(profile))
        setActive(profile.id)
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
        prefs.edit().putString("profiles", array.toString()).apply()
        _profiles.value = profiles
    }

    private fun loadProfiles(): List<LocalProfile> {
        val raw = prefs.getString("profiles", null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                LocalProfile(
                    id = item.getString("id"),
                    name = item.getString("name"),
                    avatarUri = item.optString("avatarUri").takeIf { it.isNotBlank() },
                    createdAt = item.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }.getOrDefault(emptyList())
    }
}

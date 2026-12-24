package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.LocalProfile
import com.example.data.ProfileManager
import kotlinx.coroutines.flow.StateFlow

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val profileManager = ProfileManager(application)
    
    val profiles: StateFlow<List<LocalProfile>> = profileManager.profiles
    val activeProfileId: StateFlow<String?> = profileManager.activeProfileId
    
    fun activeProfile() = profileManager.activeProfile()
    
    fun addProfile(name: String) = profileManager.addProfile(name)
    fun setActive(id: String) = profileManager.setActive(id)
    fun rename(id: String, name: String) = profileManager.rename(id, name)
    fun remove(id: String) = profileManager.remove(id)
}

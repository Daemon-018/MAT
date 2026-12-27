package com.monarch.mat.ui

import android.content.Context
import com.monarch.mat.pets.PetSpecies

/**
 * Lightweight SharedPreferences persistence so user preferences survive restarts.
 */
class MatPrefs(context: Context) {

    private val prefs = context.getSharedPreferences("monarch_mat_prefs", Context.MODE_PRIVATE)

    var themeMode: MatThemeMode
        get() = prefs.getString(KEY_THEME, MatThemeMode.MIDNIGHT.name)
            ?.let { name -> MatThemeMode.entries.firstOrNull { it.name == name } }
            ?: MatThemeMode.MIDNIGHT
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    var selectedPet: PetSpecies
        get() = prefs.getString(KEY_PET, PetSpecies.MONARCH.name)
            ?.let { name -> PetSpecies.entries.firstOrNull { it.name == name } }
            ?: PetSpecies.MONARCH
        set(value) = prefs.edit().putString(KEY_PET, value.name).apply()

    var tokenSaverOn: Boolean
        get() = prefs.getBoolean(KEY_TOKEN_SAVER, true)
        set(value) = prefs.edit().putBoolean(KEY_TOKEN_SAVER, value).apply()

    var lastPreviewUrl: String
        get() = prefs.getString(KEY_PREVIEW_URL, "http://localhost:8080") ?: "http://localhost:8080"
        set(value) = prefs.edit().putString(KEY_PREVIEW_URL, value).apply()

    var relayUrl: String
        get() = prefs.getString(KEY_RELAY_URL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_RELAY_URL, value).apply()

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_PET = "selected_pet"
        private const val KEY_TOKEN_SAVER = "token_saver_on"
        private const val KEY_PREVIEW_URL = "last_preview_url"
        private const val KEY_RELAY_URL = "relay_url"
    }
}

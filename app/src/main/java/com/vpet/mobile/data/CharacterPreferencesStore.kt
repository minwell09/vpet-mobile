package com.vpet.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vpet.mobile.model.ModularCharacterConfig
import kotlinx.coroutines.flow.first

private val Context.characterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vpet_modular_character",
)

class CharacterPreferencesStore(private val context: Context) {

    suspend fun loadConfig(): ModularCharacterConfig {
        val prefs = context.characterDataStore.data.first()
        return ModularCharacterConfig.fromJsonString(prefs[KEY_CONFIG_JSON])
    }

    suspend fun saveConfig(config: ModularCharacterConfig) {
        context.characterDataStore.edit { prefs ->
            prefs[KEY_CONFIG_JSON] = config.toJsonString()
        }
    }

    companion object {
        private val KEY_CONFIG_JSON = stringPreferencesKey("modular_config_json")
    }
}

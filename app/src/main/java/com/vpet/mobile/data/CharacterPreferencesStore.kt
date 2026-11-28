package com.vpet.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vpet.mobile.model.ModularCharacterConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.characterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vpet_modular_character",
)

class CharacterPreferencesStore(private val context: Context) {

    val configFlow: Flow<ModularCharacterConfig> = context.characterDataStore.data.map { prefs ->
        ModularCharacterConfig.fromJsonString(prefs[KEY_CONFIG_JSON])
    }

    suspend fun loadConfig(): ModularCharacterConfig = configFlow.first()

    suspend fun saveConfig(config: ModularCharacterConfig) {
        context.characterDataStore.edit { prefs ->
            prefs[KEY_CONFIG_JSON] = config.toJsonString()
        }
    }

    companion object {
        private val KEY_CONFIG_JSON = stringPreferencesKey("modular_config_json")
    }
}

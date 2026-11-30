package com.vpet.mobile.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vpet.mobile.model.GameSaveData
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.PetNote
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

    val gameSaveFlow: Flow<GameSaveData> = context.characterDataStore.data.map { prefs ->
        GameSaveData.fromJsonString(prefs[KEY_GAME_STATE_JSON])
    }

    val notesFlow: Flow<List<PetNote>> = context.characterDataStore.data.map { prefs ->
        PetNote.listFromJsonString(prefs[KEY_NOTES_JSON])
    }

    suspend fun loadConfig(): ModularCharacterConfig = configFlow.first()

    suspend fun saveConfig(config: ModularCharacterConfig) {
        context.characterDataStore.edit { prefs ->
            prefs[KEY_CONFIG_JSON] = config.toJsonString()
        }
    }

    suspend fun loadGameSave(): GameSaveData = gameSaveFlow.first()

    suspend fun saveGameSave(save: GameSaveData) {
        context.characterDataStore.edit { prefs ->
            prefs[KEY_GAME_STATE_JSON] = save.toJsonString()
        }
    }

    suspend fun loadNotes(): List<PetNote> = notesFlow.first()

    suspend fun saveNotes(notes: List<PetNote>) {
        context.characterDataStore.edit { prefs ->
            prefs[KEY_NOTES_JSON] = PetNote.listToJsonString(notes)
        }
    }

    companion object {
        private val KEY_CONFIG_JSON = stringPreferencesKey("modular_config_json")
        private val KEY_GAME_STATE_JSON = stringPreferencesKey("vpet_game_save_json")
        private val KEY_NOTES_JSON = stringPreferencesKey("vpet_notes_json")
    }
}

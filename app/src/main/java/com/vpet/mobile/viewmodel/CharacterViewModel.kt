package com.vpet.mobile.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vpet.mobile.data.SpriteRepository
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.CharacterConfig
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.SpriteLoadState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class CharacterUiState(
    val config: CharacterConfig = CharacterConfig(),
    val characterName: String = "",
    val activeAnim: AnimType = AnimType.IDLE,
    val isLooping: Boolean = true,
    val activeFps: Int = AMBIENT_IDLE_FPS,
    val playbackNonce: Int = 0,
    val reactionBadge: String? = null,
    val spriteState: SpriteLoadState = SpriteLoadState.Loading,
    val snackbarMessage: String? = null,
) {
    companion object {
        const val AMBIENT_IDLE_FPS = 6
        const val REACTION_FPS = 8
    }
}

class CharacterViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val repository = SpriteRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(loadSavedInitialState())
    val uiState: StateFlow<CharacterUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var blinkTimerJob: Job? = null

    init {
        loadForAmbientAnim(AnimType.IDLE, loop = true, badge = null)
        startAmbientBlinkLoop()
    }

    private fun loadSavedInitialState(): CharacterUiState {
        val body = BodyType.entries.firstOrNull { it.key == prefs.getString(KEY_BODY, null) }
            ?: BodyType.STANDARD
        val gender = Gender.entries.firstOrNull { it.key == prefs.getString(KEY_GENDER, null) }
            ?: Gender.FEMALE
        val hair = HairStyle.entries.firstOrNull { it.key == prefs.getString(KEY_HAIR, null) }
            ?: HairStyle.LONG
        val skin = SkinTone.entries.firstOrNull { it.key == prefs.getString(KEY_SKIN, null) }
            ?: SkinTone.LIGHT
        val name = prefs.getString(KEY_NAME, "") ?: ""

        return CharacterUiState(
            config = CharacterConfig(
                bodyType = body,
                gender = gender,
                hairStyle = hair,
                skinTone = skin,
                animType = AnimType.IDLE,
            ),
            characterName = name,
        )
    }

    fun updateCharacterName(name: String) {
        _uiState.update { it.copy(characterName = name) }
    }

    fun updateGender(gender: Gender) {
        if (_uiState.value.config.gender == gender) return
        applyAppearanceChange { it.copy(gender = gender) }
    }

    fun previousBodyType() {
        val all = BodyType.entries
        val cur = all.indexOf(_uiState.value.config.bodyType)
        val prev = if (cur <= 0) all.lastIndex else cur - 1
        applyAppearanceChange { it.copy(bodyType = all[prev]) }
    }

    fun nextBodyType() {
        val all = BodyType.entries
        val cur = all.indexOf(_uiState.value.config.bodyType)
        applyAppearanceChange { it.copy(bodyType = all[(cur + 1) % all.size]) }
    }

    fun previousHairStyle() {
        val all = HairStyle.entries
        val cur = all.indexOf(_uiState.value.config.hairStyle)
        val prev = if (cur <= 0) all.lastIndex else cur - 1
        applyAppearanceChange { it.copy(hairStyle = all[prev]) }
    }

    fun nextHairStyle() {
        val all = HairStyle.entries
        val cur = all.indexOf(_uiState.value.config.hairStyle)
        applyAppearanceChange { it.copy(hairStyle = all[(cur + 1) % all.size]) }
    }

    fun updateSkinTone(skinTone: SkinTone) {
        if (_uiState.value.config.skinTone == skinTone) return
        applyAppearanceChange { it.copy(skinTone = skinTone) }
    }

    /**
     * Randomizes all appearance traits and plays a celebratory `happy` reaction.
     */
    fun randomizeAppearance() {
        val current = _uiState.value.config
        var next = current
        repeat(4) {
            next = CharacterConfig(
                bodyType = BodyType.entries.random(),
                gender = Gender.entries.random(),
                hairStyle = HairStyle.entries.random(),
                skinTone = SkinTone.entries.random(),
                animType = AnimType.IDLE,
            )
            if (next.baseKey() != current.baseKey()) return@repeat
        }
        applyAppearanceChange { next }
    }

    /**
     * Saves the created character internally inside the app (no file export/import).
     */
    fun confirmAndSaveCharacter() {
        val state = _uiState.value
        val cfg = state.config
        val displayName = state.characterName.trim().ifEmpty { "VPet" }

        prefs.edit()
            .putString(KEY_NAME, state.characterName.trim())
            .putString(KEY_BODY, cfg.bodyType.key)
            .putString(KEY_GENDER, cfg.gender.key)
            .putString(KEY_HAIR, cfg.hairStyle.key)
            .putString(KEY_SKIN, cfg.skinTone.key)
            .apply()

        _uiState.update { it.copy(snackbarMessage = "Đã lưu nhân vật: $displayName!") }
        loadForAmbientAnim(AnimType.HAPPY, loop = false, badge = "♥")
    }

    /**
     * Tapping directly on the character triggers a random `happy` or `talk` reaction (1 cycle).
     */
    fun onCharacterTapped() {
        val state = _uiState.value
        if (state.spriteState !is SpriteLoadState.Ready) return
        val reaction = if (Random.nextBoolean()) AnimType.HAPPY else AnimType.TALK
        val badge = if (reaction == AnimType.HAPPY) "♥" else "!"
        loadForAmbientAnim(reaction, loop = false, badge = badge)
    }

    /**
     * Called by SpriteAnimationCanvas when a one-shot animation (`blink`, `happy`, `talk`) completes.
     */
    fun onOneShotAnimationFinished() {
        if (_uiState.value.activeAnim != AnimType.IDLE) {
            loadForAmbientAnim(AnimType.IDLE, loop = true, badge = null)
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun applyAppearanceChange(transform: (CharacterConfig) -> CharacterConfig) {
        _uiState.update { it.copy(config = transform(it.config).copy(animType = AnimType.IDLE)) }
        loadForAmbientAnim(AnimType.HAPPY, loop = false, badge = "★")
    }

    /**
     * Ambient blink loop: every 3–4 seconds while standing in `idle`, play 1 cycle of `blink`.
     */
    private fun startAmbientBlinkLoop() {
        blinkTimerJob?.cancel()
        blinkTimerJob = viewModelScope.launch {
            while (true) {
                val waitMs = Random.nextLong(3000L, 4100L)
                delay(waitMs)
                val state = _uiState.value
                if (state.activeAnim == AnimType.IDLE && state.spriteState is SpriteLoadState.Ready) {
                    val available = repository.findAvailableAnimations(state.config)
                    if (AnimType.BLINK in available) {
                        loadForAmbientAnim(AnimType.BLINK, loop = false, badge = null)
                    }
                }
            }
        }
    }

    private fun loadForAmbientAnim(
        requestedAnim: AnimType,
        loop: Boolean,
        badge: String?,
    ) {
        loadJob?.cancel()
        val baseConfig = _uiState.value.config
        loadJob = viewModelScope.launch {
            val candidateAnims = buildList {
                add(requestedAnim)
                if (requestedAnim != AnimType.IDLE) add(AnimType.IDLE)
                if (requestedAnim != AnimType.TALK) add(AnimType.TALK)
            }

            for (anim in candidateAnims) {
                val result = repository.loadSpriteSheet(baseConfig.copy(animType = anim))
                if (result is SpriteLoadState.Ready) {
                    val effectiveLoop = if (anim == requestedAnim) loop else true
                    val fps = if (anim == AnimType.IDLE) {
                        CharacterUiState.AMBIENT_IDLE_FPS
                    } else {
                        CharacterUiState.REACTION_FPS
                    }
                    _uiState.update { cur ->
                        cur.copy(
                            activeAnim = anim,
                            isLooping = effectiveLoop,
                            activeFps = fps,
                            playbackNonce = cur.playbackNonce + 1,
                            reactionBadge = if (anim == requestedAnim) badge else null,
                            spriteState = SpriteLoadState.Ready(result.sheet, anim),
                        )
                    }
                    return@launch
                }
            }

            _uiState.update { cur ->
                cur.copy(
                    activeAnim = AnimType.IDLE,
                    isLooping = true,
                    reactionBadge = null,
                    spriteState = SpriteLoadState.Missing(baseConfig.spritesheetFileName(AnimType.IDLE)),
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        blinkTimerJob?.cancel()
        repository.clearCache()
    }

    companion object {
        private const val PREFS_NAME = "vpet_character_profile"
        private const val KEY_NAME = "character_name"
        private const val KEY_BODY = "body_type"
        private const val KEY_GENDER = "gender"
        private const val KEY_HAIR = "hair_style"
        private const val KEY_SKIN = "skin_tone"
    }
}

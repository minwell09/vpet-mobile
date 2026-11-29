package com.vpet.mobile.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vpet.mobile.data.AtlasSpriteRepository
import com.vpet.mobile.data.CharacterPreferencesStore
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.AtlasThumbnail
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.BottomStyle
import com.vpet.mobile.model.FaceType
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.GlassStyle
import com.vpet.mobile.model.HairColor
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.HatStyle
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.model.PropStyle
import com.vpet.mobile.model.ShoeStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.TopStyle
import com.vpet.mobile.model.WardrobeTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class CharacterUiState(
    val config: ModularCharacterConfig = ModularCharacterConfig(),
    val selectedTab: WardrobeTab = WardrobeTab.BODY_SKIN,
    val activeAnim: AnimType = AnimType.IDLE,
    val isOneShot: Boolean = false,
    val playbackNonce: Int = 0,
    val reactionBadge: String? = null,
    val renderBundle: ModularRenderBundle? = null,
    val isLoading: Boolean = true,
    val thumbnails: Map<String, AtlasThumbnail> = emptyMap(),
)

class CharacterViewModel(application: Application) : AndroidViewModel(application) {

    private val spriteRepo = AtlasSpriteRepository(application.applicationContext)
    private val prefsStore = CharacterPreferencesStore(application.applicationContext)

    private val _uiState = MutableStateFlow(CharacterUiState())
    val uiState: StateFlow<CharacterUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var blinkTimerJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = prefsStore.loadConfig()
            _uiState.update { it.copy(config = saved) }
            loadAnim(AnimType.IDLE, oneShot = false, badge = null)
            preloadTabThumbnails(WardrobeTab.BODY_SKIN)
            startAmbientBlinkLoop()
        }
    }

    fun selectTab(tab: WardrobeTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        preloadTabThumbnails(tab)
    }

    fun selectAnim(anim: AnimType) {
        val oneShot = (anim == AnimType.BLINK || anim == AnimType.YAWN || anim == AnimType.WAKEUP)
        val badge = when (anim) {
            AnimType.HAPPY -> "♥"
            AnimType.SLEEP -> "Zzz"
            AnimType.YAWN -> "Z.."
            AnimType.WAKEUP -> "!?"
            AnimType.DRAGGED -> "~"
            AnimType.SAD -> "..."
            AnimType.TALK -> "!"
            AnimType.WORK -> "💻"
            AnimType.EAT -> "🍔"
            AnimType.CHILL -> "🎮"
            AnimType.WATCH_MOVIE -> "🍿"
            else -> null
        }
        loadAnim(anim, oneShot = oneShot, badge = badge)
    }

    fun updateBodyType(bodyType: BodyType) = applyEquipmentChange { it.copy(bodyType = bodyType) }
    fun updateGender(gender: Gender) = applyEquipmentChange { it.copy(gender = gender) }
    fun updateSkinTone(skinTone: SkinTone) = applyEquipmentChange { it.copy(skinTone = skinTone) }
    fun updateFaceType(faceType: FaceType) = applyEquipmentChange { it.copy(faceType = faceType) }
    fun updateHairStyle(hairStyle: HairStyle) = applyEquipmentChange { it.copy(hairStyle = hairStyle) }
    fun updateHairColor(hairColor: HairColor) = applyEquipmentChange { it.copy(hairColor = hairColor) }
    fun updateTopStyle(topStyle: TopStyle) = applyEquipmentChange { it.copy(topStyle = topStyle) }
    fun updateBottomStyle(bottomStyle: BottomStyle) = applyEquipmentChange { it.copy(bottomStyle = bottomStyle) }
    fun updateShoeStyle(shoeStyle: ShoeStyle) = applyEquipmentChange { it.copy(shoeStyle = shoeStyle) }
    fun updateGlassStyle(glassStyle: GlassStyle) = applyEquipmentChange { it.copy(glassStyle = glassStyle) }
    fun updateHatStyle(hatStyle: HatStyle) = applyEquipmentChange { it.copy(hatStyle = hatStyle) }

    fun updatePropStyle(propStyle: PropStyle) {
        val updated = _uiState.value.config.copy(propStyle = propStyle)
        _uiState.update { it.copy(config = updated) }
        viewModelScope.launch {
            prefsStore.saveConfig(updated)
        }
        preloadTabThumbnails(_uiState.value.selectedTab)
        val previewAnim = propStyle.compatibleAnim ?: AnimType.IDLE
        val badge = when (previewAnim) {
            AnimType.WORK -> "💻"
            AnimType.EAT -> "🍔"
            AnimType.CHILL -> "🎮"
            AnimType.WATCH_MOVIE -> "🍿"
            else -> null
        }
        loadAnim(previewAnim, oneShot = false, badge = badge)
    }

    fun randomizeCharacter() {
        applyEquipmentChange {
            ModularCharacterConfig(
                bodyType = BodyType.entries.random(),
                gender = Gender.entries.random(),
                skinTone = SkinTone.entries.random(),
                faceType = FaceType.entries.random(),
                shoeStyle = ShoeStyle.entries.random(),
                bottomStyle = BottomStyle.entries.random(),
                topStyle = TopStyle.entries.random(),
                hairStyle = HairStyle.entries.random(),
                hairColor = HairColor.entries.random(),
                glassStyle = GlassStyle.entries.random(),
                hatStyle = HatStyle.entries.random(),
            )
        }
    }

    /**
     * Tapping directly on the character:
     * - If sleeping, wakes them up to `idle`.
     * - Otherwise triggers a random `happy` or `talk` 1-cycle reaction.
     */
    fun onCharacterTapped() {
        val state = _uiState.value
        if (state.activeAnim == AnimType.SLEEP) {
            loadAnim(AnimType.WAKEUP, oneShot = true, badge = "!?")
            return
        }
        val reaction = if (Random.nextBoolean()) AnimType.HAPPY else AnimType.TALK
        val badge = if (reaction == AnimType.HAPPY) "♥" else "!"
        loadAnim(reaction, oneShot = true, badge = badge)
    }

    fun onOneShotFinished() {
        if (_uiState.value.isOneShot) {
            loadAnim(AnimType.IDLE, oneShot = false, badge = null)
        }
    }

    suspend fun persistCurrentConfig() {
        prefsStore.saveConfig(_uiState.value.config)
    }

    private fun applyEquipmentChange(transform: (ModularCharacterConfig) -> ModularCharacterConfig) {
        val updated = transform(_uiState.value.config)
        _uiState.update { it.copy(config = updated) }
        viewModelScope.launch {
            prefsStore.saveConfig(updated)
        }
        preloadTabThumbnails(_uiState.value.selectedTab)
        // Celebrate outfit/hair/accessory change with 1 cycle of `happy` (6 frames), then return to `idle`
        loadAnim(AnimType.HAPPY, oneShot = true, badge = "★")
    }

    private fun startAmbientBlinkLoop() {
        blinkTimerJob?.cancel()
        blinkTimerJob = viewModelScope.launch {
            while (true) {
                delay(Random.nextLong(4000L, 5200L))
                val state = _uiState.value
                if (state.activeAnim == AnimType.IDLE && !state.isOneShot && state.renderBundle != null) {
                    loadAnim(AnimType.BLINK, oneShot = true, badge = null)
                }
            }
        }
    }

    private fun loadAnim(anim: AnimType, oneShot: Boolean, badge: String?) {
        loadJob?.cancel()
        val cfg = _uiState.value.config
        loadJob = viewModelScope.launch {
            val bundle = spriteRepo.loadModularBundle(cfg, anim)
                ?: spriteRepo.loadModularBundle(cfg, AnimType.IDLE)
            _uiState.update { cur ->
                cur.copy(
                    activeAnim = anim,
                    isOneShot = oneShot,
                    playbackNonce = cur.playbackNonce + 1,
                    reactionBadge = badge,
                    renderBundle = bundle,
                    isLoading = false,
                )
            }
        }
    }

    private fun preloadTabThumbnails(tab: WardrobeTab) {
        val cfg = _uiState.value.config
        val body = cfg.bodyType.key
        val basePack = "base_$body"
        val requests: List<Pair<String, String>> = when (tab) {
            WardrobeTab.BODY_SKIN -> SkinTone.entries.map {
                basePack to "01_body/${cfg.gender.key}_${it.key}_idle"
            } + BodyType.entries.map {
                "base_${it.key}" to "01_body/${cfg.gender.key}_${cfg.skinTone.key}_idle"
            }
            WardrobeTab.FACE -> FaceType.entries.map { basePack to "02_face/${it.key}_${cfg.skinTone.key}_idle" }
            WardrobeTab.HAIR -> HairStyle.entries.map { basePack to "06_hair/${it.key}_${cfg.hairColor.key}_idle" }
            WardrobeTab.TOPS -> TopStyle.entries.map { basePack to "05_tops/${it.key}_idle" }
            WardrobeTab.BOTTOMS -> BottomStyle.entries.map { basePack to "04_bottoms/${it.key}_idle" }
            WardrobeTab.SHOES -> ShoeStyle.entries.map { basePack to "03_shoes/${it.key}_idle" }
            WardrobeTab.GLASSES -> GlassStyle.entries.filter { it != GlassStyle.NONE }.map { basePack to "07_glasses/${it.key}_idle" }
            WardrobeTab.HATS -> HatStyle.entries.filter { it != HatStyle.NONE }.map { basePack to "08_hats/${it.key}_idle" }
            WardrobeTab.PROPS -> PropStyle.entries.mapNotNull { prop ->
                prop.compatibleAnim?.let { anim ->
                    ModularCharacterConfig.PROPS_ATLAS_PACK to "$body/09_props/${prop.key}_${anim.key}"
                }
            }
        }
        viewModelScope.launch {
            val loaded = mutableMapOf<String, AtlasThumbnail>()
            for ((packName, entryKey) in requests) {
                val thumb = spriteRepo.loadThumbnail(packName, entryKey)
                if (thumb != null) loaded["$packName:$entryKey"] = thumb
            }
            if (loaded.isNotEmpty()) {
                _uiState.update { cur -> cur.copy(thumbnails = cur.thumbnails + loaded) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        blinkTimerJob?.cancel()
        spriteRepo.clear()
    }
}

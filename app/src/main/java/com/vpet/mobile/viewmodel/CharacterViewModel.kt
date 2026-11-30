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
import com.vpet.mobile.model.EyeColor
import com.vpet.mobile.model.FaceType
import com.vpet.mobile.model.FacialDetail
import com.vpet.mobile.model.GameSaveData
import com.vpet.mobile.model.Gender
import com.vpet.mobile.model.GlassStyle
import com.vpet.mobile.model.HairColor
import com.vpet.mobile.model.HairStyle
import com.vpet.mobile.model.HatStyle
import com.vpet.mobile.model.MainSectionTab
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.model.PetActivity
import com.vpet.mobile.model.ShopBlanketItem
import com.vpet.mobile.model.ShopCatalog
import com.vpet.mobile.model.ShopConsumableItem
import com.vpet.mobile.model.ShopOutfitItem
import com.vpet.mobile.model.ShopSubTab
import com.vpet.mobile.model.ShoeStyle
import com.vpet.mobile.model.SkinTone
import com.vpet.mobile.model.TopStyle
import com.vpet.mobile.model.WardrobeSubTab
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
    val saveData: GameSaveData = GameSaveData(),
    val availableBodyTypes: Set<BodyType> = BodyType.entries.toSet(),
    val selectedSection: MainSectionTab = MainSectionTab.WARDROBE,
    val selectedWardrobeTab: WardrobeSubTab = WardrobeSubTab.BODY,
    val selectedShopTab: ShopSubTab = ShopSubTab.OUTFITS,
    val activeAnim: AnimType = AnimType.IDLE,
    val isOneShot: Boolean = false,
    val playbackNonce: Int = 0,
    val reactionBadge: String? = null,
    val feedbackBanner: String? = null,
    val feedbackNonce: Int = 0,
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
    private var feedbackJob: Job? = null
    private var activityReturnJob: Job? = null
    private var pendingSleepAfterYawn: Boolean = false

    init {
        viewModelScope.launch {
            val availableBodies = spriteRepo.getAvailableBodyTypes()
            val savedConfig = prefsStore.loadConfig()
            val safeConfig = if (availableBodies.contains(savedConfig.bodyType)) {
                savedConfig
            } else {
                savedConfig.copy(bodyType = availableBodies.firstOrNull() ?: BodyType.STANDARD)
            }
            val savedGame = prefsStore.loadGameSave()
            _uiState.update {
                it.copy(
                    config = safeConfig,
                    saveData = savedGame,
                    availableBodyTypes = availableBodies,
                )
            }
            loadAnim(AnimType.IDLE, oneShot = false, badge = null)
            preloadCurrentTabThumbnails()
            startAmbientBlinkLoop()
        }
    }

    fun selectSection(section: MainSectionTab) {
        _uiState.update { it.copy(selectedSection = section) }
        preloadCurrentTabThumbnails()
    }

    fun selectWardrobeTab(tab: WardrobeSubTab) {
        _uiState.update { it.copy(selectedWardrobeTab = tab) }
        preloadCurrentTabThumbnails()
    }

    fun selectShopTab(tab: ShopSubTab) {
        _uiState.update { it.copy(selectedShopTab = tab) }
        preloadCurrentTabThumbnails()
    }

    fun openShopOutfits() {
        _uiState.update {
            it.copy(
                selectedSection = MainSectionTab.SHOP,
                selectedShopTab = ShopSubTab.OUTFITS,
            )
        }
        preloadCurrentTabThumbnails()
    }

    fun openShopConsumables() {
        _uiState.update {
            it.copy(
                selectedSection = MainSectionTab.SHOP,
                selectedShopTab = ShopSubTab.FOOD,
            )
        }
        preloadCurrentTabThumbnails()
    }

    fun updateBodyType(bodyType: BodyType) {
        if (!_uiState.value.availableBodyTypes.contains(bodyType)) {
            showFeedback("${bodyType.label} pack not uploaded yet")
            return
        }
        val previousBody = _uiState.value.config.bodyType
        if (previousBody != bodyType) {
            spriteRepo.evictOtherBodyTypes(bodyType)
            val oldBasePrefix = "base_${previousBody.key}:"
            val oldLifestylePrefix = "lifestyle_${previousBody.key}:"
            val oldVnPrefix = "${ModularCharacterConfig.vnOutfitsPackFor(previousBody)}:"
            _uiState.update { cur ->
                cur.copy(
                    thumbnails = cur.thumbnails.filterKeys { k ->
                        !k.startsWith(oldBasePrefix) &&
                            !k.startsWith(oldLifestylePrefix) &&
                            !k.startsWith(oldVnPrefix)
                    },
                )
            }
        }
        applyEquipmentChange { it.copy(bodyType = bodyType) }
    }
    fun updateGender(gender: Gender) = applyEquipmentChange { it.copy(gender = gender) }
    fun updateSkinTone(skinTone: SkinTone) = applyEquipmentChange { it.copy(skinTone = skinTone) }
    fun updateFaceType(faceType: FaceType) = applyEquipmentChange { it.copy(faceType = faceType) }
    fun updateEyeColor(eyeColor: EyeColor) = applyEquipmentChange { it.copy(eyeColor = eyeColor) }
    fun updateFacialDetail(detail: FacialDetail) = applyEquipmentChange { it.copy(facialDetail = detail) }
    fun updateHairStyle(hairStyle: HairStyle) = applyEquipmentChange { it.copy(hairStyle = hairStyle) }
    fun updateHairColor(hairColor: HairColor) = applyEquipmentChange { it.copy(hairColor = hairColor) }
    fun updateShoeStyle(shoeStyle: ShoeStyle) = applyEquipmentChange { it.copy(shoeStyle = shoeStyle) }
    fun updateGlassStyle(glassStyle: GlassStyle) = applyEquipmentChange { it.copy(glassStyle = glassStyle) }

    fun updateTopStyle(topStyle: TopStyle) {
        if (!_uiState.value.saveData.isTopUnlocked(topStyle)) {
            showFeedback("Locked — Visit Shop to unlock ${topStyle.label}")
            openShopOutfits()
            return
        }
        applyEquipmentChange { cur ->
            val pairedBottom = if (topStyle.isVnOutfit) {
                BottomStyle.entries.firstOrNull { it.key == topStyle.key } ?: cur.bottomStyle
            } else {
                cur.bottomStyle
            }
            cur.copy(topStyle = topStyle, bottomStyle = pairedBottom)
        }
    }

    fun updateBottomStyle(bottomStyle: BottomStyle) {
        if (!_uiState.value.saveData.isBottomUnlocked(bottomStyle)) {
            showFeedback("Locked — Visit Shop to unlock ${bottomStyle.label}")
            openShopOutfits()
            return
        }
        applyEquipmentChange { it.copy(bottomStyle = bottomStyle) }
    }

    fun updateHatStyle(hatStyle: HatStyle) {
        if (!_uiState.value.saveData.isHatUnlocked(hatStyle)) {
            showFeedback("Locked — Visit Shop to unlock ${hatStyle.label}")
            openShopOutfits()
            return
        }
        applyEquipmentChange { it.copy(hatStyle = hatStyle) }
    }

    fun purchaseOutfit(item: ShopOutfitItem) {
        val currentSave = _uiState.value.saveData
        if (currentSave.unlockedIds.contains(item.unlockId)) {
            // Already owned -> equip immediately
            applyEquipmentChange { cur ->
                cur.copy(
                    topStyle = item.topStyle ?: cur.topStyle,
                    bottomStyle = item.bottomStyle ?: cur.bottomStyle,
                    hatStyle = item.hatStyle ?: cur.hatStyle,
                )
            }
            showFeedback("Equipped ${item.name}!")
            return
        }
        if (currentSave.coins < item.price) {
            showFeedback("Not enough Coins! Need ${item.price} Coins.")
            loadAnim(AnimType.SAD, oneShot = true, badge = "...")
            return
        }
        val updatedSave = currentSave.copy(
            coins = currentSave.coins - item.price,
            unlockedIds = currentSave.unlockedIds + item.unlockId,
        )
        val updatedConfig = _uiState.value.config.copy(
            topStyle = item.topStyle ?: _uiState.value.config.topStyle,
            bottomStyle = item.bottomStyle ?: _uiState.value.config.bottomStyle,
            hatStyle = item.hatStyle ?: _uiState.value.config.hatStyle,
        )
        _uiState.update { it.copy(saveData = updatedSave, config = updatedConfig) }
        viewModelScope.launch {
            prefsStore.saveGameSave(updatedSave)
            prefsStore.saveConfig(updatedConfig)
        }
        showFeedback("Purchased ${item.name}! -${item.price} Coins")
        loadAnim(AnimType.HAPPY, oneShot = true, badge = "★")
    }

    fun purchaseBlanket(item: ShopBlanketItem) {
        val currentSave = _uiState.value.saveData
        if (currentSave.isBlanketOwned(item.id)) {
            val updatedSave = currentSave.copy(equippedBlanketId = item.id)
            _uiState.update { it.copy(saveData = updatedSave) }
            viewModelScope.launch { prefsStore.saveGameSave(updatedSave) }
            showFeedback("Equipped ${item.name}!")
            loadAnim(AnimType.HAPPY, oneShot = true, badge = "★")
            return
        }
        if (currentSave.coins < item.price) {
            showFeedback("Not enough Coins! Need ${item.price} Coins.")
            loadAnim(AnimType.SAD, oneShot = true, badge = "...")
            return
        }
        val updatedSave = currentSave.copy(
            coins = currentSave.coins - item.price,
            ownedBlanketIds = currentSave.ownedBlanketIds + item.id,
            equippedBlanketId = item.id,
        )
        _uiState.update { it.copy(saveData = updatedSave) }
        viewModelScope.launch { prefsStore.saveGameSave(updatedSave) }
        showFeedback("Purchased ${item.name}! -${item.price} Coins")
        loadAnim(AnimType.HAPPY, oneShot = true, badge = "★")
    }

    fun purchaseConsumable(item: ShopConsumableItem) {
        val currentSave = _uiState.value.saveData
        if (currentSave.coins < item.price) {
            showFeedback("Not enough Coins! Need ${item.price} Coins.")
            loadAnim(AnimType.SAD, oneShot = true, badge = "...")
            return
        }
        val nextInv = currentSave.inventory.toMutableMap()
        nextInv[item.id] = (nextInv[item.id] ?: 0) + 1
        val updatedSave = currentSave.copy(
            coins = currentSave.coins - item.price,
            inventory = nextInv,
        )
        _uiState.update { it.copy(saveData = updatedSave) }
        viewModelScope.launch {
            prefsStore.saveGameSave(updatedSave)
        }
        showFeedback("Bought ${item.name} (+1) • -${item.price} Coins")
        loadAnim(AnimType.HAPPY, oneShot = true, badge = "+1")
    }

    fun performActivity(activity: PetActivity) {
        val currentSave = _uiState.value.saveData
        val s = currentSave.stats
        val nextStats = s.copy(
            energy = s.energy + activity.energyDelta,
            hunger = s.hunger + activity.hungerDelta,
            mood = s.mood + activity.moodDelta,
            health = s.health + activity.healthDelta,
        ).clamped()
        val updatedSave = currentSave.copy(
            coins = (currentSave.coins + activity.coinsDelta).coerceAtLeast(0),
            stats = nextStats,
        )
        _uiState.update { it.copy(saveData = updatedSave) }
        viewModelScope.launch {
            prefsStore.saveGameSave(updatedSave)
        }

        pendingSleepAfterYawn = false
        activityReturnJob?.cancel()

        when (activity) {
            PetActivity.REST_SLEEP -> {
                pendingSleepAfterYawn = true
                showFeedback("Resting... +40 Energy")
                loadAnim(AnimType.YAWN, oneShot = true, badge = "Z..")
            }

            PetActivity.CHAT_CHEER -> {
                val chosen = if (Random.nextBoolean()) AnimType.TALK else AnimType.HAPPY
                val badge = if (chosen == AnimType.HAPPY) "♥" else "!"
                showFeedback("${activity.title}: ${activity.subtitle}")
                loadAnim(chosen, oneShot = true, badge = badge)
            }

            else -> {
                val badge = when (activity) {
                    PetActivity.WORK -> "+50"
                    PetActivity.STUDY -> "+30"
                    PetActivity.READ_BOOK -> "READ"
                    PetActivity.PC_GAMING -> "PLAY"
                    PetActivity.WATCH_MOVIE -> "FILM"
                    else -> null
                }
                showFeedback("${activity.title}: ${activity.subtitle}")
                loadAnim(activity.anim, oneShot = false, badge = badge)
                activityReturnJob = viewModelScope.launch {
                    delay(8_000L)
                    if (_uiState.value.activeAnim == activity.anim) {
                        loadAnim(AnimType.IDLE, oneShot = false, badge = null)
                    }
                }
            }
        }
    }

    fun useConsumable(item: ShopConsumableItem) {
        val currentSave = _uiState.value.saveData
        val qty = currentSave.quantityOf(item.id)
        if (qty <= 0) {
            showFeedback("Out of ${item.name}! Buy more in Shop.")
            return
        }
        val nextInv = currentSave.inventory.toMutableMap()
        if (qty <= 1) nextInv.remove(item.id) else nextInv[item.id] = qty - 1

        val s = currentSave.stats
        val nextStats = s.copy(
            hunger = s.hunger + item.hungerDelta,
            mood = s.mood + item.moodDelta,
            health = s.health + item.healthDelta,
            energy = s.energy + item.energyDelta,
        ).clamped()
        val updatedSave = currentSave.copy(stats = nextStats, inventory = nextInv)
        _uiState.update { it.copy(saveData = updatedSave) }
        viewModelScope.launch {
            prefsStore.saveGameSave(updatedSave)
        }

        pendingSleepAfterYawn = false
        activityReturnJob?.cancel()
        val badge = if (item.animType == AnimType.HEAL) "✚" else "♥"
        val statNotes = buildList {
            if (item.hungerDelta > 0) add("+${item.hungerDelta} Hunger")
            if (item.moodDelta > 0) add("+${item.moodDelta} Mood")
            if (item.healthDelta > 0) add("+${item.healthDelta} Health")
            if (item.energyDelta > 0) add("+${item.energyDelta} Energy")
        }.joinToString(" • ")
        showFeedback("Used ${item.name}: $statNotes")

        loadAnim(
            anim = item.animType,
            oneShot = false,
            badge = badge,
            customVnPropId = item.id,
        )
        activityReturnJob = viewModelScope.launch {
            delay(5_500L)
            if (_uiState.value.activeAnim == item.animType) {
                loadAnim(AnimType.IDLE, oneShot = false, badge = null)
            }
        }
    }

    fun onCharacterTapped() {
        val state = _uiState.value
        pendingSleepAfterYawn = false
        activityReturnJob?.cancel()
        if (state.activeAnim == AnimType.SLEEP) {
            loadAnim(AnimType.WAKEUP, oneShot = true, badge = "!?")
            return
        }
        val reaction = if (Random.nextBoolean()) AnimType.HAPPY else AnimType.TALK
        val badge = if (reaction == AnimType.HAPPY) "♥" else "!"
        loadAnim(reaction, oneShot = true, badge = badge)
    }

    fun onOneShotFinished() {
        val state = _uiState.value
        if (!state.isOneShot) return
        if (pendingSleepAfterYawn && state.activeAnim == AnimType.YAWN) {
            pendingSleepAfterYawn = false
            loadAnim(AnimType.SLEEP, oneShot = false, badge = "Zzz")
        } else {
            loadAnim(AnimType.IDLE, oneShot = false, badge = null)
        }
    }

    suspend fun persistAll() {
        prefsStore.saveConfig(_uiState.value.config)
        prefsStore.saveGameSave(_uiState.value.saveData)
    }

    fun reloadFromStore() {
        viewModelScope.launch {
            val savedConfig = prefsStore.loadConfig()
            val savedGame = prefsStore.loadGameSave()
            _uiState.update { it.copy(config = savedConfig, saveData = savedGame) }
            loadAnim(AnimType.IDLE, oneShot = false, badge = null)
            preloadCurrentTabThumbnails()
        }
    }

    private fun showFeedback(message: String) {
        feedbackJob?.cancel()
        _uiState.update { it.copy(feedbackBanner = message, feedbackNonce = it.feedbackNonce + 1) }
        feedbackJob = viewModelScope.launch {
            delay(2_600L)
            _uiState.update { it.copy(feedbackBanner = null) }
        }
    }

    private fun applyEquipmentChange(transform: (ModularCharacterConfig) -> ModularCharacterConfig) {
        val updated = transform(_uiState.value.config)
        _uiState.update { it.copy(config = updated) }
        viewModelScope.launch {
            prefsStore.saveConfig(updated)
        }
        preloadCurrentTabThumbnails()
        pendingSleepAfterYawn = false
        activityReturnJob?.cancel()
        loadAnim(AnimType.HAPPY, oneShot = true, badge = "★")
    }

    private fun startAmbientBlinkLoop() {
        blinkTimerJob?.cancel()
        blinkTimerJob = viewModelScope.launch {
            while (true) {
                delay(Random.nextLong(4200L, 5600L))
                val state = _uiState.value
                if (state.activeAnim == AnimType.IDLE && !state.isOneShot && state.renderBundle != null) {
                    loadAnim(AnimType.BLINK, oneShot = true, badge = null)
                }
            }
        }
    }

    private fun loadAnim(
        anim: AnimType,
        oneShot: Boolean,
        badge: String?,
        customVnPropId: String? = null,
    ) {
        loadJob?.cancel()
        val cfg = _uiState.value.config
        val blanketId = _uiState.value.saveData.equippedBlanketId
        loadJob = viewModelScope.launch {
            val bundle = spriteRepo.loadModularBundle(
                config = cfg,
                anim = anim,
                customVnPropId = customVnPropId,
                equippedBlanketId = blanketId,
            ) ?: spriteRepo.loadModularBundle(cfg, AnimType.IDLE)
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

    private fun preloadCurrentTabThumbnails() {
        val state = _uiState.value
        val cfg = state.config
        val body = cfg.bodyType.key
        val basePack = "base_$body"
        val vnOutfitPack = ModularCharacterConfig.vnOutfitsPackFor(cfg.bodyType)

        val requests: List<Pair<String, String>> = when (state.selectedSection) {
            MainSectionTab.WARDROBE -> when (state.selectedWardrobeTab) {
                WardrobeSubTab.BODY -> SkinTone.entries.map {
                    basePack to "01_body/${cfg.gender.key}_${it.spriteToneKey}_idle"
                }
                WardrobeSubTab.FACE -> FaceType.entries.map {
                    basePack to "02_face/${it.key}_${cfg.skinTone.spriteToneKey}_idle"
                }
                WardrobeSubTab.HAIR -> HairStyle.entries.map {
                    basePack to "06_hair/${it.key}_${cfg.hairColor.spriteColorKey}_idle"
                }
                WardrobeSubTab.TOPS -> TopStyle.entries.map {
                    (if (it.isVnOutfit) vnOutfitPack else basePack) to "05_tops/${it.key}_idle"
                }
                WardrobeSubTab.BOTTOMS -> BottomStyle.entries.map {
                    (if (it.isVnOutfit) vnOutfitPack else basePack) to "04_bottoms/${it.key}_idle"
                }
                WardrobeSubTab.SHOES -> ShoeStyle.entries.map { basePack to "03_shoes/${it.key}_idle" }
                WardrobeSubTab.HATS -> HatStyle.entries.filter { it != HatStyle.NONE }.map {
                    (if (it.isVnOutfit) vnOutfitPack else basePack) to "08_hats/${it.key}_idle"
                }
                WardrobeSubTab.GLASSES -> GlassStyle.entries.filter { it != GlassStyle.NONE }.map {
                    basePack to "07_glasses/${it.key}_idle"
                }
            }

            MainSectionTab.SHOP -> when (state.selectedShopTab) {
                ShopSubTab.OUTFITS -> ShopCatalog.outfitsAndHats.map { vnOutfitPack to it.previewEntryKey() }
                ShopSubTab.BLANKETS -> ShopCatalog.blankets.map { ModularCharacterConfig.VN_BLANKETS_ATLAS_PACK to it.thumbEntryKey }
                ShopSubTab.FOOD -> ShopCatalog.foodItems.map { ModularCharacterConfig.VN_PROPS_ATLAS_PACK to it.thumbEntryKey }
                ShopSubTab.DRINKS -> ShopCatalog.drinkItems.map { ModularCharacterConfig.VN_PROPS_ATLAS_PACK to it.thumbEntryKey }
                ShopSubTab.MEDICINE -> ShopCatalog.medicineItems.map { ModularCharacterConfig.VN_PROPS_ATLAS_PACK to it.thumbEntryKey }
            }

            MainSectionTab.INTERACT -> state.saveData.inventory.keys.mapNotNull { id ->
                ShopCatalog.consumablesById[id]?.let { ModularCharacterConfig.VN_PROPS_ATLAS_PACK to it.thumbEntryKey }
            }
        }

        viewModelScope.launch {
            val loaded = mutableMapOf<String, AtlasThumbnail>()
            for ((packName, entryKey) in requests) {
                if (entryKey.isBlank()) continue
                val mapKey = "$packName:$entryKey"
                if (_uiState.value.thumbnails.containsKey(mapKey)) continue
                val thumb = spriteRepo.loadThumbnail(packName, entryKey)
                if (thumb != null) loaded[mapKey] = thumb
            }
            if (loaded.isNotEmpty()) {
                _uiState.update { cur -> cur.copy(thumbnails = cur.thumbnails + loaded) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        blinkTimerJob?.cancel()
        feedbackJob?.cancel()
        activityReturnJob?.cancel()
        spriteRepo.clear()
    }
}

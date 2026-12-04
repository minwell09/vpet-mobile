package com.vpet.mobile.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vpet.mobile.brain.PetBrain
import com.vpet.mobile.data.AtlasSpriteRepository
import com.vpet.mobile.data.CharacterPreferencesStore
import org.json.JSONObject
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.AtlasThumbnail
import com.vpet.mobile.model.BodyType
import com.vpet.mobile.model.GameSaveData
import com.vpet.mobile.model.MainSectionTab
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.model.PetActivity
import com.vpet.mobile.model.ShopConsumableItem
import com.vpet.mobile.model.ShopSubTab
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
    val availableBodyTypes: Set<BodyType> = setOf(BodyType.STANDARD),
    val selectedSection: MainSectionTab = MainSectionTab.INTERACT,
    val selectedShopTab: ShopSubTab = ShopSubTab.FOOD,
    val activeAnim: AnimType = AnimType.IDLE,
    val isOneShot: Boolean = false,
    val playbackNonce: Int = 0,
    val reactionBadge: String? = null,
    val feedbackBanner: String? = null,
    val feedbackNonce: Int = 0,
    val renderBundle: ModularRenderBundle? = null,
    val cafeBackdrop: ImageBitmap? = null,
    val isLoading: Boolean = true,
    val thumbnails: Map<String, AtlasThumbnail> = emptyMap(),
    val chatReply: String? = null,
    val personalityId: String = "cute",
)

class CharacterViewModel(application: Application) : AndroidViewModel(application) {

    private val spriteRepo = AtlasSpriteRepository(application.applicationContext)
    private val prefsStore = CharacterPreferencesStore(application.applicationContext)
    private val petBrain = PetBrain(application.applicationContext)

    private val _uiState = MutableStateFlow(
        CharacterUiState(personalityId = petBrain.personalityManager.getProfile().personalityId),
    )
    val uiState: StateFlow<CharacterUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var feedbackJob: Job? = null
    private var activityReturnJob: Job? = null

    init {
        viewModelScope.launch {
            val savedConfig = prefsStore.loadConfig()
            val savedGame = prefsStore.loadGameSave()
            val backdrop = spriteRepo.loadCafeBackdrop()
            _uiState.update {
                it.copy(
                    config = savedConfig,
                    saveData = savedGame,
                    availableBodyTypes = spriteRepo.getAvailableBodyTypes(),
                    cafeBackdrop = backdrop,
                )
            }
            loadAnim(AnimType.IDLE, oneShot = false, badge = null)
        }
    }

    fun selectSection(section: MainSectionTab) {
        _uiState.update { it.copy(selectedSection = section) }
    }

    fun selectShopTab(tab: ShopSubTab) {
        if (tab.isCustomization) return
        _uiState.update { it.copy(selectedShopTab = tab) }
    }

    fun openShopConsumables() {
        _uiState.update {
            it.copy(
                selectedSection = MainSectionTab.SHOP,
                selectedShopTab = ShopSubTab.FOOD,
            )
        }
    }

    fun previewAnimation(anim: AnimType) {
        activityReturnJob?.cancel()
        val isOneShot = anim == AnimType.JUMP || anim == AnimType.WAVE
        showFeedback("Playing: ${anim.label}")
        loadAnim(anim, oneShot = isOneShot, badge = null)
    }

    fun purchaseConsumable(item: ShopConsumableItem) {
        val currentSave = _uiState.value.saveData
        if (currentSave.coins < item.price) {
            showFeedback("Not enough Coins! Need ${item.price} Coins.")
            loadAnim(AnimType.CRY, oneShot = true, badge = "...")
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

        activityReturnJob?.cancel()

        val badge = when (activity) {
            PetActivity.WORK_OFFICE -> "+50"
            PetActivity.WORK_COOK -> "+30"
            PetActivity.WORK_DISHES -> "+35"
            PetActivity.SWIM -> "SWIM"
            PetActivity.DANCE -> "♪"
            PetActivity.WAVE -> "HI!"
            PetActivity.CHAT -> "!"
            PetActivity.REST -> "+40⚡"
        }
        showFeedback("${activity.title}: ${activity.subtitle}")

        if (activity.isOneShot) {
            loadAnim(activity.anim, oneShot = true, badge = badge)
        } else {
            loadAnim(activity.anim, oneShot = false, badge = badge)
            if (activity.anim != AnimType.IDLE) {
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

        activityReturnJob?.cancel()
        val badge = "♥"
        val statNotes = buildList {
            if (item.hungerDelta > 0) add("+${item.hungerDelta} Hunger")
            if (item.moodDelta > 0) add("+${item.moodDelta} Mood")
            if (item.healthDelta > 0) add("+${item.healthDelta} Health")
            if (item.energyDelta > 0) add("+${item.energyDelta} Energy")
        }.joinToString(" • ")
        showFeedback("Used ${item.name}: $statNotes")

        loadAnim(anim = item.animType, oneShot = true, badge = badge)
    }

    fun sendChatMessage(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        val response = petBrain.processInput(trimmed)
        val currentSave = _uiState.value.saveData
        val s = currentSave.stats
        val nextStats = s.copy(
            hunger = s.hunger + (response.statDelta["hunger"] ?: 0),
            energy = s.energy + (response.statDelta["energy"] ?: 0),
            mood = s.mood + (response.statDelta["affection"] ?: 0),
        ).clamped()
        val updatedSave = currentSave.copy(stats = nextStats)

        _uiState.update {
            it.copy(
                saveData = updatedSave,
                chatReply = response.reply,
                personalityId = petBrain.personalityManager.getProfile().personalityId,
            )
        }
        viewModelScope.launch {
            prefsStore.saveGameSave(updatedSave)
        }

        val mappedAnim = when (response.anim) {
            "happy" -> AnimType.HAPPY
            "sad", "angry" -> AnimType.CRY
            "eat" -> AnimType.WORK_COOK
            "think" -> AnimType.TALK
            else -> AnimType.IDLE
        }
        val badge = when (response.anim) {
            "happy" -> "♥"
            "sad" -> "..."
            "angry" -> "!"
            "eat" -> "★"
            "sleep" -> "Zzz"
            "think" -> "?"
            else -> null
        }
        activityReturnJob?.cancel()
        loadAnim(mappedAnim, oneShot = mappedAnim != AnimType.IDLE, badge = badge)
    }

    fun setPersonality(personalityId: String) {
        petBrain.personalityManager.updateOverride(
            JSONObject().put("personalityId", personalityId),
        )
        val activeId = petBrain.personalityManager.getProfile().personalityId
        _uiState.update { it.copy(personalityId = activeId) }
        showFeedback("Personality: ${activeId.replaceFirstChar { it.uppercase() }}")
    }

    fun onCharacterTapped() {
        activityReturnJob?.cancel()
        val reactions = listOf(
            AnimType.HAPPY to "♥",
            AnimType.WAVE to "HI!",
            AnimType.TALK to "!",
            AnimType.JUMP to "★",
        )
        val (reaction, badge) = reactions[Random.nextInt(reactions.size)]
        loadAnim(reaction, oneShot = true, badge = badge)
    }

    fun onOneShotFinished() {
        val state = _uiState.value
        if (!state.isOneShot) return
        loadAnim(AnimType.IDLE, oneShot = false, badge = null)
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

    private fun loadAnim(
        anim: AnimType,
        oneShot: Boolean,
        badge: String?,
    ) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val bundle = spriteRepo.loadCatgirlBundle(anim)
                ?: spriteRepo.loadCatgirlBundle(AnimType.IDLE)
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

    override fun onCleared() {
        super.onCleared()
        feedbackJob?.cancel()
        activityReturnJob?.cancel()
        spriteRepo.clear()
    }
}

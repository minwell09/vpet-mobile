package com.vpet.mobile.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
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
    val externalFolderName: String? = null,
    val snackbarMessage: String? = null,
) {
    companion object {
        const val AMBIENT_IDLE_FPS = 6
        const val REACTION_FPS = 8
    }
}

class CharacterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SpriteRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(CharacterUiState())
    val uiState: StateFlow<CharacterUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var blinkTimerJob: Job? = null

    init {
        loadForAmbientAnim(AnimType.IDLE, loop = true, badge = null)
        startAmbientBlinkLoop()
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
        // Try a few times to avoid picking the exact same combo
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

    fun onExternalFolderSelected(uri: Uri) {
        viewModelScope.launch {
            try {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: SecurityException) {
                // Active session permission still works
            }
            val folderName = repository.setExternalFolder(uri)
            _uiState.update {
                it.copy(
                    externalFolderName = folderName,
                    snackbarMessage = if (folderName != null) {
                        "Đã mở thư mục ngoài: $folderName"
                    } else {
                        "Không thể đọc thư mục đã chọn"
                    },
                )
            }
            loadForAmbientAnim(AnimType.IDLE, loop = true, badge = null)
        }
    }

    fun resetToBundledAssets() {
        viewModelScope.launch {
            repository.setExternalFolder(null)
            _uiState.update {
                it.copy(
                    externalFolderName = null,
                    snackbarMessage = "Đã quay về bộ tài nguyên mặc định (assets/vper)",
                )
            }
            loadForAmbientAnim(AnimType.IDLE, loop = true, badge = null)
        }
    }

    fun exportConfigJsonToUri(uri: Uri) {
        val state = _uiState.value
        val jsonContent = state.config.toJsonString(state.characterName)
        viewModelScope.launch(Dispatchers.IO) {
            val resultMsg = try {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonContent.toByteArray(Charsets.UTF_8))
                }
                "Đã lưu hồ sơ nhân vật (JSON)!"
            } catch (e: Exception) {
                "Lỗi lưu JSON: ${e.localizedMessage}"
            }
            _uiState.update { it.copy(snackbarMessage = resultMsg) }
        }
    }

    fun exportCurrentSpritesheetToUri(uri: Uri) {
        val ready = _uiState.value.spriteState as? SpriteLoadState.Ready
        if (ready == null) {
            _uiState.update { it.copy(snackbarMessage = "Chưa có spritesheet PNG cho biến thể này") }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val resultMsg = try {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(ready.sheet.rawPngBytes)
                }
                "Đã lưu ${ready.sheet.fileName}!"
            } catch (e: Exception) {
                "Lỗi lưu PNG: ${e.localizedMessage}"
            }
            _uiState.update { it.copy(snackbarMessage = resultMsg) }
        }
    }

    suspend fun createShareSpritesheetIntent(): Intent? = withContext(Dispatchers.IO) {
        val ready = _uiState.value.spriteState as? SpriteLoadState.Ready ?: return@withContext null
        val app = getApplication<Application>()
        val exportDir = File(app.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, ready.sheet.fileName)
        outFile.writeBytes(ready.sheet.rawPngBytes)

        val contentUri = FileProvider.getUriForFile(
            app,
            "${app.packageName}.fileprovider",
            outFile,
        )
        Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, contentUri)
            putExtra(Intent.EXTRA_SUBJECT, ready.sheet.fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun applyAppearanceChange(transform: (CharacterConfig) -> CharacterConfig) {
        _uiState.update { it.copy(config = transform(it.config).copy(animType = AnimType.IDLE)) }
        // Play celebratory `happy` for 1 cycle on appearance change, then return to `idle`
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
            // Try requested animation first; gracefully fall back to idle -> talk if a variant only has partial sheets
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

            // No spritesheet exists for this character variant yet -> graceful non-crashing Missing state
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
}

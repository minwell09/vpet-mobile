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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class CharacterUiState(
    val config: CharacterConfig = CharacterConfig(),
    val fps: Int = 8,
    val isPlaying: Boolean = true,
    val previewScale: Int = 7, // 6x - 8x default sweet spot
    val useCheckerboard: Boolean = false, // Default cozy Stardew sky + grass pedestal
    val spriteState: SpriteLoadState = SpriteLoadState.Loading,
    val availableAnims: Set<AnimType> = emptySet(),
    val externalFolderName: String? = null,
    val snackbarMessage: String? = null,
)

class CharacterViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SpriteRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(CharacterUiState())
    val uiState: StateFlow<CharacterUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        reloadSprite()
    }

    fun updateBodyType(bodyType: BodyType) {
        updateConfig { it.copy(bodyType = bodyType) }
    }

    fun updateGender(gender: Gender) {
        updateConfig { it.copy(gender = gender) }
    }

    fun updateHairStyle(hairStyle: HairStyle) {
        updateConfig { it.copy(hairStyle = hairStyle) }
    }

    fun updateSkinTone(skinTone: SkinTone) {
        updateConfig { it.copy(skinTone = skinTone) }
    }

    fun updateAnimType(animType: AnimType) {
        updateConfig { it.copy(animType = animType) }
    }

    fun previousAnimType() {
        val all = AnimType.entries
        val curIdx = all.indexOf(_uiState.value.config.animType)
        val prevIdx = if (curIdx <= 0) all.lastIndex else curIdx - 1
        updateAnimType(all[prevIdx])
    }

    fun nextAnimType() {
        val all = AnimType.entries
        val curIdx = all.indexOf(_uiState.value.config.animType)
        val nextIdx = (curIdx + 1) % all.size
        updateAnimType(all[nextIdx])
    }

    fun updateFps(fps: Int) {
        _uiState.update { it.copy(fps = fps.coerceIn(2, 16)) }
    }

    fun togglePlayPause() {
        _uiState.update { it.copy(isPlaying = !it.isPlaying) }
    }

    fun updatePreviewScale(scale: Int) {
        _uiState.update { it.copy(previewScale = scale.coerceIn(4, 10)) }
    }

    fun toggleCheckerboard() {
        _uiState.update { it.copy(useCheckerboard = !it.useCheckerboard) }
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
                // Non-persistable URI is still usable for the active session
            }
            val folderName = repository.setExternalFolder(uri)
            _uiState.update {
                it.copy(
                    externalFolderName = folderName,
                    snackbarMessage = if (folderName != null) {
                        "Đã nạp thư mục ngoài: $folderName"
                    } else {
                        "Không thể đọc thư mục đã chọn"
                    },
                )
            }
            reloadSprite()
        }
    }

    fun resetToBundledAssets() {
        viewModelScope.launch {
            repository.setExternalFolder(null)
            _uiState.update {
                it.copy(
                    externalFolderName = null,
                    snackbarMessage = "Đã quay về bộ tài nguyên tích hợp (assets/vper)",
                )
            }
            reloadSprite()
        }
    }

    fun exportConfigJsonToUri(uri: Uri) {
        val state = _uiState.value
        val jsonContent = state.config.toJsonString(state.fps)
        viewModelScope.launch(Dispatchers.IO) {
            val resultMsg = try {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonContent.toByteArray(Charsets.UTF_8))
                }
                "Đã lưu cấu hình JSON thành công!"
            } catch (e: Exception) {
                "Lỗi lưu JSON: ${e.localizedMessage}"
            }
            _uiState.update { it.copy(snackbarMessage = resultMsg) }
        }
    }

    fun exportCurrentSpritesheetToUri(uri: Uri) {
        val ready = _uiState.value.spriteState as? SpriteLoadState.Ready
        if (ready == null) {
            _uiState.update { it.copy(snackbarMessage = "Chưa có file PNG hợp lệ để xuất") }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val resultMsg = try {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(ready.sheet.rawPngBytes)
                }
                "Đã lưu ${ready.sheet.fileName} thành công!"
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

    private fun updateConfig(transform: (CharacterConfig) -> CharacterConfig) {
        _uiState.update { it.copy(config = transform(it.config)) }
        reloadSprite()
    }

    private fun reloadSprite() {
        loadJob?.cancel()
        val currentConfig = _uiState.value.config
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(spriteState = SpriteLoadState.Loading) }
            val available = repository.findAvailableAnimations(currentConfig)
            val result = repository.loadSpriteSheet(currentConfig)
            _uiState.update {
                it.copy(
                    spriteState = result,
                    availableAnims = available,
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.clearCache()
    }
}

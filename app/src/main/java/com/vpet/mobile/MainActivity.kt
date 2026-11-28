package com.vpet.mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vpet.mobile.ui.CharacterCustomizerScreen
import com.vpet.mobile.ui.theme.VPetMobileTheme
import com.vpet.mobile.viewmodel.CharacterViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VPetMobileTheme {
                val vm: CharacterViewModel = viewModel()
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val scope = rememberCoroutineScope()

                val folderPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree(),
                ) { uri ->
                    if (uri != null) {
                        vm.onExternalFolderSelected(uri)
                    }
                }

                val createJsonLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json"),
                ) { uri ->
                    if (uri != null) {
                        vm.exportConfigJsonToUri(uri)
                    }
                }

                val createPngLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("image/png"),
                ) { uri ->
                    if (uri != null) {
                        vm.exportCurrentSpritesheetToUri(uri)
                    }
                }

                CharacterCustomizerScreen(
                    state = uiState,
                    onBodyTypeSelected = vm::updateBodyType,
                    onGenderSelected = vm::updateGender,
                    onHairStyleSelected = vm::updateHairStyle,
                    onSkinToneSelected = vm::updateSkinTone,
                    onAnimTypeSelected = vm::updateAnimType,
                    onPrevAnim = vm::previousAnimType,
                    onNextAnim = vm::nextAnimType,
                    onFpsChanged = vm::updateFps,
                    onTogglePlayPause = vm::togglePlayPause,
                    onScaleChanged = vm::updatePreviewScale,
                    onToggleCheckerboard = vm::toggleCheckerboard,
                    onPickExternalFolder = { folderPickerLauncher.launch(null) },
                    onResetBundledAssets = vm::resetToBundledAssets,
                    onExportJsonClick = {
                        createJsonLauncher.launch("${uiState.config.baseKey()}_config.json")
                    },
                    onExportPngClick = {
                        createPngLauncher.launch(uiState.config.spritesheetFileName())
                    },
                    onSharePngClick = {
                        scope.launch {
                            val shareIntent = vm.createShareSpritesheetIntent()
                            if (shareIntent != null) {
                                context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ spritesheet PNG"))
                            }
                        }
                    },
                    onSnackbarShown = vm::clearSnackbar,
                )
            }
        }
    }
}

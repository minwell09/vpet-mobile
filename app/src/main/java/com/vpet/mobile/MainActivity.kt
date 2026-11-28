package com.vpet.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vpet.mobile.ui.CharacterCustomizerScreen
import com.vpet.mobile.ui.theme.VPetMobileTheme
import com.vpet.mobile.viewmodel.CharacterViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VPetMobileTheme {
                val vm: CharacterViewModel = viewModel()
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                CharacterCustomizerScreen(
                    state = uiState,
                    onCharacterNameChanged = vm::updateCharacterName,
                    onGenderSelected = vm::updateGender,
                    onPrevBodyType = vm::previousBodyType,
                    onNextBodyType = vm::nextBodyType,
                    onPrevHairStyle = vm::previousHairStyle,
                    onNextHairStyle = vm::nextHairStyle,
                    onSkinToneSelected = vm::updateSkinTone,
                    onRandomize = vm::randomizeAppearance,
                    onConfirmCharacter = vm::confirmAndSaveCharacter,
                    onCharacterTapped = vm::onCharacterTapped,
                    onOneShotFinished = vm::onOneShotAnimationFinished,
                    onSnackbarShown = vm::clearSnackbar,
                )
            }
        }
    }
}

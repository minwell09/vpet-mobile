package com.vpet.mobile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.vpet.mobile.service.FloatingPetService
import com.vpet.mobile.ui.CharacterCustomizerScreen
import com.vpet.mobile.ui.theme.VPetMobileTheme
import com.vpet.mobile.viewmodel.CharacterViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val vm: CharacterViewModel by viewModels()

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (Settings.canDrawOverlays(this)) {
            launchFloatingPetAndClose()
        } else {
            Toast.makeText(
                this,
                "Cần cấp quyền Hiển thị trên ứng dụng khác để thả nhân vật ra màn hình.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Hide floating overlay while the user is customizing in the editor
        FloatingPetService.stop(this)

        setContent {
            VPetMobileTheme {
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                CharacterCustomizerScreen(
                    state = uiState,
                    vm = vm,
                    onReleaseToScreen = ::onReleaseToScreenClicked,
                )
            }
        }
    }

    private fun onReleaseToScreenClicked() {
        lifecycleScope.launch {
            vm.persistCurrentConfig()
            if (Settings.canDrawOverlays(this@MainActivity)) {
                launchFloatingPetAndClose()
            } else {
                Toast.makeText(
                    this@MainActivity,
                    "Hãy bật quyền \"Hiển thị trên các ứng dụng khác\" cho VPet.",
                    Toast.LENGTH_LONG,
                ).show()
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName"),
                )
                overlayPermissionLauncher.launch(intent)
            }
        }
    }

    private fun launchFloatingPetAndClose() {
        FloatingPetService.start(this)
        finishAndRemoveTask()
    }
}

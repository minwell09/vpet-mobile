package com.vpet.mobile

import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.vpet.mobile.model.MainSectionTab
import com.vpet.mobile.service.FloatingPetService
import com.vpet.mobile.ui.MainScreen
import com.vpet.mobile.ui.theme.VPetMobileTheme
import com.vpet.mobile.viewmodel.CharacterViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val vm: CharacterViewModel by viewModels()

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (Settings.canDrawOverlays(this)) {
            launchFloatingPetAndMinimize()
        } else {
            Toast.makeText(
                this,
                "Please grant \"Display over other apps\" permission to summon your pet.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Hide floating overlay while the user is in the main app
        FloatingPetService.stop(this)
        handleTargetSectionIntent(intent)

        val previousCrash = VPetApplication.readAndClearCrashReport(this)

        setContent {
            VPetMobileTheme {
                val uiState by vm.uiState.collectAsStateWithLifecycle()
                var crashLog by remember { mutableStateOf(previousCrash) }

                MainScreen(
                    state = uiState,
                    vm = vm,
                    onSummonPet = ::onSummonPetClicked,
                )

                crashLog?.let { report ->
                    AlertDialog(
                        onDismissRequest = { crashLog = null },
                        title = { Text("Previous Crash Report") },
                        text = {
                            Text(
                                text = report,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState()),
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val cm = getSystemService(ClipboardManager::class.java)
                                    cm.setPrimaryClip(ClipData.newPlainText("VPet Crash", report))
                                    Toast.makeText(this@MainActivity, "Crash log copied!", Toast.LENGTH_SHORT).show()
                                    crashLog = null
                                },
                            ) {
                                Text("Copy Log")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { crashLog = null }) {
                                Text("Close")
                            }
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        FloatingPetService.stop(this)
        vm.reloadFromStore()
        handleTargetSectionIntent(intent)
    }

    private fun handleTargetSectionIntent(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_INITIAL_SECTION)) {
            SECTION_SHOP -> vm.selectSection(MainSectionTab.SHOP)
            SECTION_ANIMATIONS -> vm.selectSection(MainSectionTab.ANIMATIONS)
            SECTION_INTERACT -> vm.selectSection(MainSectionTab.INTERACT)
        }
    }

    private fun onSummonPetClicked() {
        lifecycleScope.launch {
            vm.persistAll()
            if (Settings.canDrawOverlays(this@MainActivity)) {
                launchFloatingPetAndMinimize()
            } else {
                Toast.makeText(
                    this@MainActivity,
                    "Enable \"Display over other apps\" for VPet Mobile.",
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

    private fun launchFloatingPetAndMinimize() {
        FloatingPetService.start(this)
        finishAndRemoveTask()
    }

    companion object {
        const val EXTRA_INITIAL_SECTION = "extra_initial_section"
        const val SECTION_ANIMATIONS = "animations"
        const val SECTION_SHOP = "shop"
        const val SECTION_INTERACT = "interact"
    }
}

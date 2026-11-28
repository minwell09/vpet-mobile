package com.vpet.mobile.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color as AndroidColor
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.vpet.mobile.MainActivity
import com.vpet.mobile.data.CharacterPreferencesStore
import com.vpet.mobile.data.SpriteRepository
import com.vpet.mobile.engine.ModularCharacterCanvas
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private data class FloatingPetUiState(
    val config: ModularCharacterConfig = ModularCharacterConfig(),
    val activeAnim: AnimType = AnimType.IDLE,
    val isOneShot: Boolean = false,
    val playbackNonce: Int = 0,
    val flipHorizontal: Boolean = false,
    val bundle: ModularRenderBundle? = null,
)

/**
 * Frameless 100% transparent Floating Overlay Pet Service.
 *
 * Displays ONLY the crisp 8-layer modular pixel-art character floating above other apps:
 * no wooden frame, no rectangular card, no border, no drop shadow.
 */
class FloatingPetService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var spriteRepo: SpriteRepository
    private lateinit var prefsStore: CharacterPreferencesStore

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val petState = MutableStateFlow(FloatingPetUiState())

    private var overlayView: ComposeView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var animLoadJob: Job? = null
    private var ambientBlinkJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        spriteRepo = SpriteRepository(applicationContext)
        prefsStore = CharacterPreferencesStore(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission not granted; stopping FloatingPetService.")
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundCompat()
        attachOverlayIfNeeded()
        reloadSavedCharacter()
        startAmbientBlinkLoop()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        ambientBlinkJob?.cancel()
        animLoadJob?.cancel()
        detachOverlay()
        spriteRepo.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun attachOverlayIfNeeded() {
        if (overlayView != null) return

        val owner = OverlayLifecycleOwner().also { it.onCreate() }
        lifecycleOwner = owner

        val density = resources.displayMetrics.density
        val petWindowPx = (PET_SIZE_DP * density).roundToInt()
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels

        val params = WindowManager.LayoutParams(
            petWindowPx,
            petWindowPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenWidth - petWindowPx) / 2
            y = (screenHeight * 0.55f).roundToInt()
        }
        overlayParams = params

        val composeView = ComposeView(this).apply {
            setBackgroundColor(AndroidColor.TRANSPARENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                FramelessFloatingPetContent()
            }
        }
        overlayView = composeView
        windowManager.addView(composeView, params)
    }

    private fun detachOverlay() {
        overlayView?.let { view ->
            try {
                windowManager.removeView(view)
            } catch (e: Exception) {
                Log.w(TAG, "Error removing overlay view", e)
            }
        }
        overlayView = null
        overlayParams = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
    }

    private fun reloadSavedCharacter() {
        serviceScope.launch {
            val saved = prefsStore.loadConfig()
            petState.update { it.copy(config = saved) }
            loadAnim(AnimType.IDLE, oneShot = false)
        }
    }

    private fun loadAnim(anim: AnimType, oneShot: Boolean) {
        animLoadJob?.cancel()
        val cfg = petState.value.config
        animLoadJob = serviceScope.launch {
            val bundle = spriteRepo.loadModularBundle(cfg, anim)
                ?: spriteRepo.loadModularBundle(cfg, AnimType.IDLE)
            petState.update { cur ->
                cur.copy(
                    activeAnim = anim,
                    isOneShot = oneShot,
                    playbackNonce = cur.playbackNonce + 1,
                    bundle = bundle,
                )
            }
        }
    }

    private fun startAmbientBlinkLoop() {
        ambientBlinkJob?.cancel()
        ambientBlinkJob = serviceScope.launch {
            while (true) {
                delay(Random.nextLong(4000L, 5200L))
                val cur = petState.value
                if (cur.activeAnim == AnimType.IDLE && !cur.isOneShot && cur.bundle != null) {
                    loadAnim(AnimType.BLINK, oneShot = true)
                }
            }
        }
    }

    @Composable
    private fun FramelessFloatingPetContent() {
        val state by petState.collectAsState()
        val bundle = state.bundle
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(PET_SIZE_DP.dp)
                .background(Color.Transparent),
        ) {
            if (bundle != null) {
                ModularCharacterCanvas(
                    bundle = bundle,
                    activeAnim = state.activeAnim,
                    isOneShot = state.isOneShot,
                    playbackNonce = state.playbackNonce,
                    onOneShotFinished = {
                        if (petState.value.isOneShot) {
                            loadAnim(AnimType.IDLE, oneShot = false)
                        }
                    },
                    onCharacterTapped = {
                        loadAnim(AnimType.HAPPY, oneShot = true)
                    },
                    showBackdrop = false,
                    flipHorizontal = state.flipHorizontal,
                    modifier = Modifier.size(PET_SIZE_DP.dp),
                )
            }
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "VPet Overlay",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Hiển thị nhân vật VPet lơ lửng trên màn hình"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, FloatingPetService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.star_on)
            .setContentTitle("VPet đang ở trên màn hình")
            .setContentText("Chạm để mở lại tủ đồ tùy chỉnh nhân vật")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .addAction(0, "Tắt nhân vật", stopPending)
            .build()
    }

    companion object {
        private const val TAG = "FloatingPetService"
        private const val CHANNEL_ID = "vpet_overlay_channel"
        private const val NOTIFICATION_ID = 1048
        private const val PET_SIZE_DP = 104
        const val ACTION_STOP = "com.vpet.mobile.action.STOP_OVERLAY"

        fun start(context: Context) {
            val intent = Intent(context, FloatingPetService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingPetService::class.java))
        }
    }
}

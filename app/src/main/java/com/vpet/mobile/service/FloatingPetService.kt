package com.vpet.mobile.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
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
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.hypot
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
 * Lightweight native View for the bottom-center circular `✕` dismiss zone.
 * Avoids creating/destroying a second Jetpack Compose Recomposer on every drag gesture.
 */
private class DismissTargetView(context: Context) : View(context) {
    private val density = context.resources.displayMetrics.density
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    var isHighlighted: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = if (isHighlighted) 31f * density else 27f * density

        bgPaint.color = if (isHighlighted) 0xE6D32F2FL.toInt() else 0xAA2E221BL.toInt()
        borderPaint.color = if (isHighlighted) 0xFFFFE066L.toInt() else 0xFFF6E2B3L.toInt()
        textPaint.textSize = if (isHighlighted) 24f * density else 20f * density

        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, borderPaint)
        val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText("✕", cx, textY, textPaint)
    }
}

/**
 * Frameless 100% transparent Floating Overlay Pet Service with full Phase 4 interactions & AI:
 * - Drag freely anywhere on screen (`jump` / `climb` animation while dragging) + bottom `✕` circle to dismiss.
 * - Single Tap: wakes from `sleep` or celebrates with 1 cycle of `happy` then returns to `idle`.
 * - Double Tap: re-opens `MainActivity` (Character Creator) and hides overlay.
 * - Autonomous AI: periodic `blink`, spontaneous `walk` with horizontal flip (`scaleX = -1f` left),
 *   and auto `sleep` (14-frame pillow & blanket sequence + breathing loop) after 60s of inactivity.
 * - Screen-off aware: pauses autonomous timers & WindowManager layout updates when screen is off.
 */
class FloatingPetService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var powerManager: PowerManager
    private lateinit var spriteRepo: SpriteRepository
    private lateinit var prefsStore: CharacterPreferencesStore

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Uncaught coroutine error in FloatingPetService", throwable)
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
    private val petState = MutableStateFlow(FloatingPetUiState())

    private var overlayView: ComposeView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    private var dismissView: DismissTargetView? = null

    private var animLoadJob: Job? = null
    private var autonomousJob: Job? = null
    private var walkJob: Job? = null
    private var pendingSingleTapJob: Job? = null

    private var isDragging = false
    private var overDismissZone = false
    private var lastInteractionMs = 0L
    private var lastTapUpMs = 0L

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        powerManager = getSystemService(POWER_SERVICE) as PowerManager
        spriteRepo = SpriteRepository(applicationContext)
        prefsStore = CharacterPreferencesStore(applicationContext)
        lastInteractionMs = SystemClock.elapsedRealtime()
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

        lastInteractionMs = SystemClock.elapsedRealtime()
        startForegroundCompat()
        attachOverlayIfNeeded()
        reloadSavedCharacter()
        startAutonomousBehaviorLoop()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        pendingSingleTapJob?.cancel()
        walkJob?.cancel()
        autonomousJob?.cancel()
        animLoadJob?.cancel()
        hideDismissTarget()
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

    @SuppressLint("ClickableViewAccessibility")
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

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var downRawX = 0f
        var downRawY = 0f
        var startWinX = 0
        var startWinY = 0
        var dragAnimType = AnimType.DRAGGED

        val composeView = ComposeView(this).apply {
            setBackgroundColor(AndroidColor.TRANSPARENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                FramelessFloatingPetContent()
            }
            setOnTouchListener { _, event ->
                val curParams = overlayParams ?: return@setOnTouchListener false
                val dm = resources.displayMetrics
                val maxX = (dm.widthPixels - curParams.width).coerceAtLeast(0)
                val maxY = (dm.heightPixels - curParams.height).coerceAtLeast(0)

                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        lastInteractionMs = SystemClock.elapsedRealtime()
                        downRawX = event.rawX
                        downRawY = event.rawY
                        startWinX = curParams.x
                        startWinY = curParams.y
                        isDragging = false
                        overDismissZone = false
                        true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downRawX
                        val dy = event.rawY - downRawY
                        if (!isDragging && hypot(dx.toDouble(), dy.toDouble()) > touchSlop) {
                            isDragging = true
                            pendingSingleTapJob?.cancel()
                            walkJob?.cancel()
                            showDismissTarget()
                            dragAnimType = if (startWinX <= 24 || startWinX >= maxX - 24) {
                                AnimType.CLIMB
                            } else {
                                AnimType.DRAGGED
                            }
                            loadAnim(dragAnimType, oneShot = false)
                        }
                        if (isDragging) {
                            lastInteractionMs = SystemClock.elapsedRealtime()
                            val nextX = (startWinX + dx).roundToInt().coerceIn(0, maxX)
                            val nextY = (startWinY + dy).roundToInt().coerceIn(0, maxY)
                            curParams.x = nextX
                            curParams.y = nextY
                            updateOverlayLayoutSafe()

                            val edgeThreshold = (18 * dm.density).roundToInt()
                            val nearEdge = nextX <= edgeThreshold || nextX >= maxX - edgeThreshold
                            val desiredDragAnim = if (nearEdge) AnimType.CLIMB else AnimType.DRAGGED
                            if (desiredDragAnim != dragAnimType) {
                                dragAnimType = desiredDragAnim
                                loadAnim(dragAnimType, oneShot = false)
                            }

                            val petCenterX = nextX + curParams.width / 2f
                            val petCenterY = nextY + curParams.height / 2f
                            val dismissCenterX = dm.widthPixels / 2f
                            val dismissCenterY = dm.heightPixels - (DISMISS_BOTTOM_MARGIN_DP + DISMISS_SIZE_DP / 2f) * dm.density
                            val hitRadius = DISMISS_HIT_RADIUS_DP * dm.density
                            val hovering = hypot(
                                (petCenterX - dismissCenterX).toDouble(),
                                (petCenterY - dismissCenterY).toDouble(),
                            ) <= hitRadius
                            overDismissZone = hovering
                            dismissView?.isHighlighted = hovering
                        }
                        true
                    }

                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        lastInteractionMs = SystemClock.elapsedRealtime()
                        if (isDragging) {
                            val shouldDismiss = overDismissZone
                            isDragging = false
                            overDismissZone = false
                            hideDismissTarget()
                            if (shouldDismiss) {
                                stopSelf()
                            } else {
                                loadAnim(AnimType.IDLE, oneShot = false)
                            }
                        } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                            handlePetTap()
                        }
                        true
                    }

                    else -> false
                }
            }
        }
        overlayView = composeView
        try {
            windowManager.addView(composeView, params)
        } catch (e: Exception) {
            Log.e(TAG, "Error adding overlay view", e)
            overlayView = null
            overlayParams = null
            owner.onDestroy()
            lifecycleOwner = null
        }
    }

    private fun handlePetTap() {
        val now = SystemClock.elapsedRealtime()
        lastInteractionMs = now
        if (now - lastTapUpMs <= DOUBLE_TAP_WINDOW_MS) {
            pendingSingleTapJob?.cancel()
            lastTapUpMs = 0L
            openCreatorAndHideOverlay()
        } else {
            lastTapUpMs = now
            pendingSingleTapJob?.cancel()
            pendingSingleTapJob = serviceScope.launch {
                delay(DOUBLE_TAP_WINDOW_MS)
                walkJob?.cancel()
                val curAnim = petState.value.activeAnim
                if (curAnim == AnimType.SLEEP) {
                    loadAnim(AnimType.WAKEUP, oneShot = true)
                } else {
                    loadAnim(AnimType.HAPPY, oneShot = true)
                }
            }
        }
    }

    private fun openCreatorAndHideOverlay() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
        stopSelf()
    }

    private fun showDismissTarget() {
        if (dismissView != null) return
        val density = resources.displayMetrics.density
        val sizePx = ((DISMISS_SIZE_DP + 16) * density).roundToInt()
        val bottomMarginPx = (DISMISS_BOTTOM_MARGIN_DP * density).roundToInt()

        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = bottomMarginPx
        }

        val view = DismissTargetView(this)
        dismissView = view
        try {
            windowManager.addView(view, params)
        } catch (e: Exception) {
            Log.w(TAG, "Error showing dismiss target", e)
            dismissView = null
        }
    }

    private fun hideDismissTarget() {
        dismissView?.let { view ->
            if (view.isAttachedToWindow) {
                try {
                    windowManager.removeView(view)
                } catch (e: Exception) {
                    Log.w(TAG, "Error removing dismiss target", e)
                }
            }
        }
        dismissView = null
    }

    private fun detachOverlay() {
        overlayView?.let { view ->
            if (view.isAttachedToWindow) {
                try {
                    windowManager.removeView(view)
                } catch (e: Exception) {
                    Log.w(TAG, "Error removing overlay view", e)
                }
            }
        }
        overlayView = null
        overlayParams = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
    }

    private fun updateOverlayLayoutSafe() {
        val view = overlayView ?: return
        val params = overlayParams ?: return
        if (!view.isAttachedToWindow) return
        try {
            windowManager.updateViewLayout(view, params)
        } catch (e: Exception) {
            Log.w(TAG, "Error updating overlay layout", e)
        }
    }

    private fun reloadSavedCharacter() {
        serviceScope.launch {
            val saved = prefsStore.loadConfig()
            petState.update { it.copy(config = saved) }
            loadAnim(AnimType.IDLE, oneShot = false)
        }
    }

    private fun loadAnim(anim: AnimType, oneShot: Boolean, flipHorizontal: Boolean? = null) {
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
                    flipHorizontal = flipHorizontal ?: cur.flipHorizontal,
                    bundle = bundle,
                )
            }
        }
    }

    private fun startAutonomousBehaviorLoop() {
        autonomousJob?.cancel()
        autonomousJob = serviceScope.launch {
            while (true) {
                delay(Random.nextLong(4000L, 5200L))
                if (isDragging || !powerManager.isInteractive) continue

                val cur = petState.value
                if (cur.bundle == null) continue

                val idleDurationMs = SystemClock.elapsedRealtime() - lastInteractionMs
                if (idleDurationMs >= AUTO_SLEEP_AFTER_MS) {
                    if (cur.activeAnim != AnimType.SLEEP) {
                        walkJob?.cancel()
                        loadAnim(AnimType.SLEEP, oneShot = false, flipHorizontal = false)
                    }
                    continue
                }

                if (cur.activeAnim == AnimType.IDLE && !cur.isOneShot) {
                    if (idleDurationMs >= SLEEPY_YAWN_AFTER_MS) {
                        // Getting sleepy right before auto-sleep -> yawn!
                        loadAnim(AnimType.YAWN, oneShot = true)
                    } else {
                        val roll = Random.nextFloat()
                        when {
                            roll < WALK_PROBABILITY -> startAutonomousWalk()
                            roll < WALK_PROBABILITY + YAWN_PROBABILITY -> loadAnim(AnimType.YAWN, oneShot = true)
                            else -> loadAnim(AnimType.BLINK, oneShot = true)
                        }
                    }
                }
            }
        }
    }

    private fun startAutonomousWalk() {
        val params = overlayParams ?: return
        val dm = resources.displayMetrics
        val maxX = (dm.widthPixels - params.width).coerceAtLeast(0)
        if (maxX <= 16) return

        val direction = when {
            params.x < maxX * 0.18f -> 1
            params.x > maxX * 0.82f -> -1
            else -> if (Random.nextBoolean()) 1 else -1
        }
        val walkLeft = direction < 0
        val stepPx = (2.4f * dm.density).coerceAtLeast(2f)
        val totalTicks = Random.nextInt(55, 95)

        walkJob?.cancel()
        loadAnim(AnimType.WALK, oneShot = false, flipHorizontal = walkLeft)

        walkJob = serviceScope.launch {
            var floatX = params.x.toFloat()
            for (tick in 0 until totalTicks) {
                if (isDragging || !powerManager.isInteractive) return@launch
                if (SystemClock.elapsedRealtime() - lastInteractionMs >= AUTO_SLEEP_AFTER_MS) {
                    loadAnim(AnimType.SLEEP, oneShot = false, flipHorizontal = false)
                    return@launch
                }
                floatX = (floatX + direction * stepPx).coerceIn(0f, maxX.toFloat())
                params.x = floatX.roundToInt()
                updateOverlayLayoutSafe()
                if ((direction < 0 && params.x <= 0) || (direction > 0 && params.x >= maxX)) {
                    break
                }
                delay(33L)
            }
            if (!isDragging && petState.value.activeAnim == AnimType.WALK) {
                loadAnim(AnimType.IDLE, oneShot = false)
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
                        if (petState.value.isOneShot && !isDragging) {
                            loadAnim(AnimType.IDLE, oneShot = false)
                        }
                    },
                    onCharacterTapped = null,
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
            .setContentText("Chạm đúp vào nhân vật để tùy chỉnh • Kéo xuống X để tắt")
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
        private const val DISMISS_SIZE_DP = 58
        private const val DISMISS_BOTTOM_MARGIN_DP = 44
        private const val DISMISS_HIT_RADIUS_DP = 72
        private const val DOUBLE_TAP_WINDOW_MS = 260L
        private const val SLEEPY_YAWN_AFTER_MS = 45_000L
        private const val AUTO_SLEEP_AFTER_MS = 60_000L
        private const val WALK_PROBABILITY = 0.35f
        private const val YAWN_PROBABILITY = 0.15f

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

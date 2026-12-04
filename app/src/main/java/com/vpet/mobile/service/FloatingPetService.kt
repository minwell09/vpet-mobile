package com.vpet.mobile.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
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
import com.vpet.mobile.data.AtlasSpriteRepository
import com.vpet.mobile.data.CharacterPreferencesStore
import com.vpet.mobile.engine.ModularCharacterCanvas
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.AtlasThumbnail
import com.vpet.mobile.model.GameSaveData
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.model.PetActivity
import com.vpet.mobile.model.PetNote
import com.vpet.mobile.model.PropStyle
import com.vpet.mobile.model.ShopConsumableItem
import com.vpet.mobile.ui.theme.VPetMobileTheme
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private enum class DismissZoneState {
    IDLE,
    WARNING,
    DISMISS,
}

private data class FloatingPetUiState(
    val config: ModularCharacterConfig = ModularCharacterConfig(),
    val saveData: GameSaveData = GameSaveData(),
    val notes: List<PetNote> = emptyList(),
    val activeReminderNote: PetNote? = null,
    val activeAnim: AnimType = AnimType.IDLE,
    val activeProp: PropStyle? = null,
    val isOneShot: Boolean = false,
    val playbackNonce: Int = 0,
    val flipHorizontal: Boolean = false,
    val bundle: ModularRenderBundle? = null,
    val activePanelTab: FloatingPanelTab = FloatingPanelTab.STATS,
    val panelThumbnails: Map<String, AtlasThumbnail> = emptyMap(),
    val panelFeedback: String? = null,
    val isScreenOn: Boolean = true,
)

/**
 * Lightweight native View for the bottom-center circular `✕` dismiss target.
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

    var zoneState: DismissZoneState = DismissZoneState.IDLE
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
        val baseRadius = 27f * density
        val radius = when (zoneState) {
            DismissZoneState.IDLE -> baseRadius
            DismissZoneState.WARNING -> baseRadius * 1.15f
            DismissZoneState.DISMISS -> baseRadius * 1.22f
        }

        bgPaint.color = when (zoneState) {
            DismissZoneState.IDLE -> 0xAA2E221BL.toInt()
            DismissZoneState.WARNING -> 0xCC5A1E1EL.toInt()
            DismissZoneState.DISMISS -> 0xE6D32F2FL.toInt()
        }
        borderPaint.color = when (zoneState) {
            DismissZoneState.IDLE -> 0xFFF6E2B3L.toInt()
            DismissZoneState.WARNING -> 0xFFFF4D4DL.toInt()
            DismissZoneState.DISMISS -> 0xFFFFE066L.toInt()
        }
        borderPaint.strokeWidth = when (zoneState) {
            DismissZoneState.IDLE -> 2.5f * density
            DismissZoneState.WARNING -> 3.5f * density
            DismissZoneState.DISMISS -> 4.0f * density
        }
        textPaint.textSize = when (zoneState) {
            DismissZoneState.IDLE -> 20f * density
            DismissZoneState.WARNING -> 23f * density
            DismissZoneState.DISMISS -> 25f * density
        }

        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, borderPaint)
        val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText("✕", cx, textY, textPaint)
    }
}

/**
 * 100% Frameless Floating Pet Overlay Service with:
 * - Throw & Mattress-Landing Physics (`VelocityTracker`: fling >= 800 px/s -> `thrown` 12 FPS
 *   inertial flight with edge bounces -> `land_mattress` 8 FPS one-shot -> `idle`).
 * - 100% On-Screen Floating Pill Bar (`Stats` | `Play` | `Shop` | `Bag` | `Notes`) + Cozy Floating
 *   Card (`276.dp x 320.dp`) right beside the pet — zero redirection to `MainActivity`.
 * - Proactive Pet Speech-Bubble Reminders with `wakeup -> talk` animation & `+15 Coins` completion.
 * - Rock-solid `cleanupAllOverlayViews()` removing all overlay windows via `removeViewImmediate`
 *   BEFORE `stopForeground` & `stopSelf`.
 */
class FloatingPetService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var powerManager: PowerManager
    private lateinit var spriteRepo: AtlasSpriteRepository
    private lateinit var prefsStore: CharacterPreferencesStore

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e(TAG, "Uncaught coroutine error in FloatingPetService", throwable)
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)
    private val petState = MutableStateFlow(FloatingPetUiState())

    private var petOverlayView: ComposeView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null

    private var closeTargetView: DismissTargetView? = null
    private var actionBarView: ComposeView? = null
    private var miniPanelView: ComposeView? = null
    private var miniPanelParams: WindowManager.LayoutParams? = null
    private var speechBubbleView: ComposeView? = null

    private var velocityTracker: VelocityTracker? = null

    private var animLoadJob: Job? = null
    private var autonomousJob: Job? = null
    private var walkJob: Job? = null
    private var throwJob: Job? = null
    private var activityTimerJob: Job? = null
    private var actionBarTimeoutJob: Job? = null
    private var panelFeedbackJob: Job? = null
    private var dismissJob: Job? = null
    private var reminderTickerJob: Job? = null

    private var isDragging = false
    private var isDismissing = false
    private var isScreenReceiverRegistered = false
    private var dismissZoneState = DismissZoneState.IDLE
    private var lastInteractionMs = 0L

    private val lastUrgentRemindedAt = mutableMapOf<String, Long>()
    private val triggeredScheduledAt = mutableMapOf<String, Long>()

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> onScreenTurnedOff()
                Intent.ACTION_SCREEN_ON -> onScreenTurnedOn()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        powerManager = getSystemService(POWER_SERVICE) as PowerManager
        spriteRepo = AtlasSpriteRepository(applicationContext)
        prefsStore = CharacterPreferencesStore(applicationContext)
        lastInteractionMs = SystemClock.elapsedRealtime()
        petState.update { it.copy(isScreenOn = powerManager.isInteractive) }
        registerScreenStateReceiver()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            if (petOverlayView != null && !isDismissing) {
                startFarewellDismissSequence()
            } else if (!isDismissing) {
                dismissServiceCleanly()
            }
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission not granted; stopping FloatingPetService.")
            dismissServiceCleanly()
            return START_NOT_STICKY
        }

        isDismissing = false
        lastInteractionMs = SystemClock.elapsedRealtime()
        startForegroundCompat()
        attachOverlayIfNeeded()
        reloadSavedState()
        startAutonomousBehaviorLoop()
        startReminderTickerLoop()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        unregisterScreenStateReceiver()
        cancelAllJobs()
        recycleVelocityTracker()
        cleanupAllOverlayViews()
        spriteRepo.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun registerScreenStateReceiver() {
        if (isScreenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(
            this,
            screenStateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        isScreenReceiverRegistered = true
    }

    private fun unregisterScreenStateReceiver() {
        if (!isScreenReceiverRegistered) return
        runCatching { unregisterReceiver(screenStateReceiver) }
        isScreenReceiverRegistered = false
    }

    /**
     * Immediately pauses animation tickers, 2D roaming loops, and reminder polling when
     * the device screen turns off for zero background battery drain.
     */
    private fun onScreenTurnedOff() {
        Log.d(TAG, "Screen OFF: pausing pet animation, 2D roaming, and reminder polling")
        petState.update { it.copy(isScreenOn = false) }
        walkJob?.cancel()
        walkJob = null
        throwJob?.cancel()
        throwJob = null
        autonomousJob?.cancel()
        autonomousJob = null
        reminderTickerJob?.cancel()
        reminderTickerJob = null
        activityTimerJob?.cancel()
        activityTimerJob = null
    }

    /**
     * Cleanly resumes animation tickers, autonomous roaming, and reminder polling when
     * the device screen turns back on.
     */
    private fun onScreenTurnedOn() {
        Log.d(TAG, "Screen ON: resuming pet animation, 2D roaming, and reminder polling")
        petState.update { it.copy(isScreenOn = true) }
        if (!isDismissing && petOverlayView != null) {
            startAutonomousBehaviorLoop()
            startReminderTickerLoop()
        }
    }

    private fun cancelAllJobs() {
        dismissJob?.cancel()
        dismissJob = null
        reminderTickerJob?.cancel()
        reminderTickerJob = null
        actionBarTimeoutJob?.cancel()
        panelFeedbackJob?.cancel()
        activityTimerJob?.cancel()
        walkJob?.cancel()
        throwJob?.cancel()
        autonomousJob?.cancel()
        animLoadJob?.cancel()
    }

    private fun recycleVelocityTracker() {
        velocityTracker?.recycle()
        velocityTracker = null
    }

    /**
     * Immediately removes ALL overlay windows (`speechBubbleView`, `miniPanelView`, `actionBarView`,
     * `closeTargetView`, `petOverlayView`) via `removeViewImmediate` and resets dragging state
     * BEFORE stopping the service.
     */
    private fun cleanupAllOverlayViews() {
        isDragging = false
        isDismissing = false
        dismissZoneState = DismissZoneState.IDLE

        actionBarTimeoutJob?.cancel()
        actionBarTimeoutJob = null

        speechBubbleView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        speechBubbleView = null

        miniPanelView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        miniPanelView = null
        miniPanelParams = null

        actionBarView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        actionBarView = null

        closeTargetView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        closeTargetView = null

        petOverlayView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        petOverlayView = null
        overlayParams = null

        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
    }

    /**
     * Stage 2 & Stage 3 of Dismiss Flow:
     * - Immediately removes the bottom `X` target, action bar, and mini panel; locks dragging (`isDismissing = true`).
     * - Evaluates pet stats (`mood < 50 || hunger < 40 || health < 40`):
     *   - Poor state -> 1 full 8-frame cycle of `dismiss_lonely` (`6 FPS`, `~1350ms`) with `door_lonely_dismiss`.
     *   - Good state -> 1 full 8-frame cycle of `dismiss_happy` (`6 FPS`, `~1350ms`) with `door_happy_dismiss`.
     * - Immediately after Frame 8 completes (with a safety timeout fallback), calls `dismissServiceCleanly()`.
     */
    private fun startFarewellDismissSequence() {
        if (isDismissing) return
        isDismissing = true
        isDragging = false
        dismissZoneState = DismissZoneState.IDLE

        recycleVelocityTracker()
        actionBarTimeoutJob?.cancel()
        panelFeedbackJob?.cancel()
        activityTimerJob?.cancel()
        walkJob?.cancel()
        throwJob?.cancel()
        autonomousJob?.cancel()

        hideDismissTarget()
        hideActionBar()
        hideMiniPanel()
        hideSpeechBubble()

        if (petOverlayView == null) {
            dismissServiceCleanly()
            return
        }

        val stats = petState.value.saveData.stats
        val isPoorState = stats.mood < 50 || stats.hunger < 40 || stats.health < 40
        val farewellAnim = if (isPoorState) AnimType.CRY else AnimType.WAVE

        loadAnim(
            anim = farewellAnim,
            oneShot = true,
            flipHorizontal = false,
            propOverride = PropStyle.NONE,
        )

        dismissJob?.cancel()
        dismissJob = serviceScope.launch {
            delay(DISMISS_SAFETY_TIMEOUT_MS)
            if (isDismissing) {
                dismissServiceCleanly()
            }
        }
    }

    private fun dismissServiceCleanly() {
        cancelAllJobs()
        recycleVelocityTracker()
        cleanupAllOverlayViews()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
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
        if (petOverlayView != null) return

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
        var dragAnimType = AnimType.DRAG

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
                if (isDismissing) return@setOnTouchListener true
                val curParams = overlayParams ?: return@setOnTouchListener false
                val dm = resources.displayMetrics
                val maxX = (dm.widthPixels - curParams.width).coerceAtLeast(0)
                val maxY = (dm.heightPixels - curParams.height).coerceAtLeast(0)

                // Convert event to screen coordinates for accurate VelocityTracker readings
                val screenEvent = MotionEvent.obtain(event)
                screenEvent.setLocation(event.rawX, event.rawY)

                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        lastInteractionMs = SystemClock.elapsedRealtime()
                        downRawX = event.rawX
                        downRawY = event.rawY
                        startWinX = curParams.x
                        startWinY = curParams.y
                        isDragging = false
                        dismissZoneState = DismissZoneState.IDLE
                        throwJob?.cancel()
                        recycleVelocityTracker()
                        velocityTracker = VelocityTracker.obtain().also { it.addMovement(screenEvent) }
                        screenEvent.recycle()
                        true
                    }

                    MotionEvent.ACTION_MOVE -> {
                        velocityTracker?.addMovement(screenEvent)
                        screenEvent.recycle()

                        val dx = event.rawX - downRawX
                        val dy = event.rawY - downRawY
                        if (!isDragging && hypot(dx.toDouble(), dy.toDouble()) > touchSlop) {
                            isDragging = true
                            walkJob?.cancel()
                            throwJob?.cancel()
                            activityTimerJob?.cancel()
                            hideActionBar()
                            hideMiniPanel()
                            hideSpeechBubble()
                            showDismissTarget()
                            dragAnimType = AnimType.DRAG
                            loadAnim(dragAnimType, oneShot = false, propOverride = PropStyle.NONE)
                        }
                        if (isDragging) {
                            lastInteractionMs = SystemClock.elapsedRealtime()
                            val rawNextX = (startWinX + dx).coerceIn(0f, maxX.toFloat())
                            val rawNextY = (startWinY + dy).coerceIn(0f, maxY.toFloat())

                            val petCenterX = rawNextX + curParams.width / 2f
                            val petCenterY = rawNextY + curParams.height / 2f
                            val dismissCenterX = dm.widthPixels / 2f
                            val dismissCenterY = dm.heightPixels - (DISMISS_BOTTOM_MARGIN_DP + DISMISS_SIZE_DP / 2f) * dm.density
                            val vecX = petCenterX - dismissCenterX
                            val vecY = petCenterY - dismissCenterY
                            val distToClose = hypot(vecX.toDouble(), vecY.toDouble()).toFloat()

                            val dismissRadiusPx = DISMISS_ACTIVATION_RADIUS_DP * dm.density
                            val warningRadiusPx = RESIST_WARNING_RADIUS_DP * dm.density

                            val newZone = when {
                                distToClose <= dismissRadiusPx -> DismissZoneState.DISMISS
                                distToClose <= warningRadiusPx -> DismissZoneState.WARNING
                                else -> DismissZoneState.IDLE
                            }
                            dismissZoneState = newZone
                            closeTargetView?.zoneState = newZone

                            var displayX = rawNextX
                            var displayY = rawNextY
                            if (newZone == DismissZoneState.WARNING) {
                                // Physical resistance pushing 14dp away from X + rapid micro-shake
                                val safeDist = distToClose.coerceAtLeast(1f)
                                val resistPx = RESIST_PUSH_OFFSET_DP * dm.density
                                val shakePx = (sin(SystemClock.elapsedRealtime() * 0.09) * 3.5f * dm.density).toFloat()
                                displayX = (rawNextX + (vecX / safeDist) * resistPx + shakePx).coerceIn(0f, maxX.toFloat())
                                displayY = (rawNextY + (vecY / safeDist) * resistPx).coerceIn(0f, maxY.toFloat())
                            } else if (newZone == DismissZoneState.DISMISS) {
                                val shakePx = (sin(SystemClock.elapsedRealtime() * 0.11) * 2.5f * dm.density).toFloat()
                                displayX = (rawNextX + shakePx).coerceIn(0f, maxX.toFloat())
                            }

                            curParams.x = displayX.roundToInt()
                            curParams.y = displayY.roundToInt()
                            updateOverlayLayoutSafe()

                            val desiredDragAnim = if (newZone != DismissZoneState.IDLE) {
                                AnimType.CRY
                            } else {
                                AnimType.DRAG
                            }
                            if (desiredDragAnim != dragAnimType) {
                                dragAnimType = desiredDragAnim
                                loadAnim(dragAnimType, oneShot = false, propOverride = PropStyle.NONE)
                            }
                        }
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        velocityTracker?.addMovement(screenEvent)
                        screenEvent.recycle()
                        velocityTracker?.computeCurrentVelocity(1000, MAX_THROW_SPEED_PX_S)
                        val vx = velocityTracker?.xVelocity ?: 0f
                        val vy = velocityTracker?.yVelocity ?: 0f
                        val speed = hypot(vx.toDouble(), vy.toDouble()).toFloat()
                        recycleVelocityTracker()

                        lastInteractionMs = SystemClock.elapsedRealtime()
                        if (isDragging) {
                            val releaseZone = dismissZoneState
                            isDragging = false
                            dismissZoneState = DismissZoneState.IDLE
                            hideDismissTarget()
                            when {
                                releaseZone == DismissZoneState.DISMISS -> startFarewellDismissSequence()
                                releaseZone == DismissZoneState.WARNING -> startEscapeJumpToCenter()
                                speed >= THROW_VELOCITY_THRESHOLD_PX_S -> startThrowPhysics(vx, vy)
                                else -> loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
                            }
                        } else {
                            hideDismissTarget()
                            handleSingleTap()
                        }
                        true
                    }

                    MotionEvent.ACTION_CANCEL -> {
                        screenEvent.recycle()
                        recycleVelocityTracker()
                        lastInteractionMs = SystemClock.elapsedRealtime()
                        val wasDragging = isDragging
                        isDragging = false
                        dismissZoneState = DismissZoneState.IDLE
                        hideDismissTarget()
                        if (wasDragging) {
                            loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
                        }
                        true
                    }

                    else -> {
                        screenEvent.recycle()
                        false
                    }
                }
            }
        }
        petOverlayView = composeView
        try {
            windowManager.addView(composeView, params)
        } catch (e: Exception) {
            Log.e(TAG, "Error adding overlay view", e)
            petOverlayView = null
            overlayParams = null
            owner.onDestroy()
            lifecycleOwner = null
        }
    }

    /**
     * Triggered when the user releases the pet inside the Warning Zone (sparing it from dismissal):
     * Spring-bounces upward toward the center of the screen while playing `jump` (0.6s),
     * followed by 1 full cycle of `happy`, then returns to `idle`.
     */
    private fun startEscapeJumpToCenter() {
        val params = overlayParams ?: return
        val dm = resources.displayMetrics
        val startX = params.x.toFloat()
        val startY = params.y.toFloat()
        val targetX = ((dm.widthPixels - params.width) / 2f).coerceAtLeast(0f)
        val targetY = (dm.heightPixels * 0.45f).coerceIn(0f, (dm.heightPixels - params.height).coerceAtLeast(0).toFloat())

        walkJob?.cancel()
        activityTimerJob?.cancel()
        throwJob?.cancel()

        loadAnim(
            anim = AnimType.JUMP,
            oneShot = false,
            flipHorizontal = targetX < startX,
            propOverride = PropStyle.NONE,
        )

        throwJob = serviceScope.launch {
            val steps = 36 // ~600ms at 16ms/step
            val arcLiftPx = 72f * dm.density
            for (step in 1..steps) {
                if (isDragging) return@launch
                val t = step.toFloat() / steps.toFloat()
                // Smooth ease-out spring arc
                val ease = 1f - (1f - t) * (1f - t)
                val arc = sin(t * Math.PI).toFloat() * arcLiftPx
                params.x = (startX + (targetX - startX) * ease).roundToInt()
                params.y = (startY + (targetY - startY) * ease - arc).roundToInt().coerceAtLeast(0)
                updateOverlayLayoutSafe()
                delay(16L)
            }
            if (!isDragging) {
                loadAnim(
                    anim = AnimType.HAPPY,
                    oneShot = true,
                    flipHorizontal = false,
                    propOverride = PropStyle.NONE,
                )
            }
        }
    }

    /**
     * Inertial throw physics:
     * - Plays `thrown` (12 FPS loop + wind trail prop), flipped horizontally by `vx < 0`.
     * - Slides across screen with gravity & air friction, gently bouncing off left/right/top edges.
     * - Immediately on bottom-edge contact or coming to rest, plays 1 cycle of `land_mattress`
     *   (8 FPS one-shot + crash mattress prop) then returns to `idle`.
     */
    private fun startThrowPhysics(initialVx: Float, initialVy: Float) {
        val params = overlayParams ?: return
        val dm = resources.displayMetrics
        val maxX = (dm.widthPixels - params.width).coerceAtLeast(0).toFloat()
        val maxY = (dm.heightPixels - params.height).coerceAtLeast(0).toFloat()

        walkJob?.cancel()
        activityTimerJob?.cancel()
        throwJob?.cancel()

        var posX = params.x.toFloat()
        var posY = params.y.toFloat()
        var vx = initialVx.coerceIn(-MAX_THROW_SPEED_PX_S, MAX_THROW_SPEED_PX_S)
        var vy = initialVy.coerceIn(-MAX_THROW_SPEED_PX_S, MAX_THROW_SPEED_PX_S)
        var facingLeft = vx < 0f

        loadAnim(
            anim = AnimType.DRAG,
            oneShot = false,
            flipHorizontal = facingLeft,
            propOverride = PropStyle.NONE,
        )

        throwJob = serviceScope.launch {
            val dtSec = 0.016f
            var elapsedMs = 0L
            while (elapsedMs < MAX_THROW_DURATION_MS) {
                if (isDragging) return@launch

                vy += GRAVITY_PX_S2 * dtSec
                vx *= AIR_DRAG_PER_TICK
                vy *= AIR_DRAG_PER_TICK

                posX += vx * dtSec
                posY += vy * dtSec

                // Gentle bounce on left / right screen edges
                if (posX <= 0f) {
                    posX = 0f
                    if (vx < 0f) {
                        vx = -vx * EDGE_BOUNCE_RESTITUTION
                        if (facingLeft) {
                            facingLeft = false
                            petState.update { it.copy(flipHorizontal = false) }
                        }
                    }
                } else if (posX >= maxX) {
                    posX = maxX
                    if (vx > 0f) {
                        vx = -vx * EDGE_BOUNCE_RESTITUTION
                        if (!facingLeft) {
                            facingLeft = true
                            petState.update { it.copy(flipHorizontal = true) }
                        }
                    }
                }

                // Gentle bounce on top screen edge
                if (posY <= 0f) {
                    posY = 0f
                    if (vy < 0f) {
                        vy = -vy * TOP_BOUNCE_RESTITUTION
                    }
                }

                // Landing condition: hit bottom edge OR slowed to rest after initial arc
                val hitBottom = posY >= maxY
                if (hitBottom) {
                    posY = maxY
                }

                params.x = posX.roundToInt()
                params.y = posY.roundToInt()
                updateOverlayLayoutSafe()

                val curSpeed = hypot(vx.toDouble(), vy.toDouble()).toFloat()
                if (hitBottom || (elapsedMs >= 260L && curSpeed < 160f && abs(vy) < 140f)) {
                    break
                }

                delay(16L)
                elapsedMs += 16L
            }

            if (!isDragging) {
                loadAnim(
                    anim = AnimType.JUMP,
                    oneShot = true,
                    flipHorizontal = false,
                    propOverride = PropStyle.NONE,
                )
            }
        }
    }

    private fun handleSingleTap() {
        if (isDismissing) return
        lastInteractionMs = SystemClock.elapsedRealtime()
        walkJob?.cancel()
        throwJob?.cancel()

        if (miniPanelView != null) {
            hideMiniPanel()
            return
        }

        if (actionBarView != null) {
            hideActionBar()
        } else {
            if (petState.value.activeAnim == AnimType.IDLE) {
                loadAnim(AnimType.WAVE, oneShot = true, flipHorizontal = false, propOverride = PropStyle.NONE)
            }
            showActionBar()
        }
    }

    private fun showActionBar() {
        hideActionBar()
        val petParams = overlayParams ?: return
        val owner = lifecycleOwner ?: return
        val dm = resources.displayMetrics
        val density = dm.density

        val maxBarW = (dm.widthPixels - (16 * density).roundToInt()).coerceAtLeast(220)
        val barW = (ACTION_BAR_WIDTH_DP * density).roundToInt().coerceAtMost(maxBarW)
        val estimatedBarH = (ACTION_BAR_HEIGHT_DP * density).roundToInt()
        val gapPx = (4 * density).roundToInt()
        val marginPx = (8 * density).roundToInt()

        val petCenterX = petParams.x + petParams.width / 2
        val barX = (petCenterX - barW / 2).coerceIn(marginPx, (dm.widthPixels - barW - marginPx).coerceAtLeast(marginPx))
        val aboveY = petParams.y - estimatedBarH - gapPx
        val belowY = petParams.y + petParams.height + gapPx
        val barY = if (aboveY >= marginPx) {
            aboveY
        } else {
            belowY.coerceAtMost((dm.heightPixels - estimatedBarH - marginPx).coerceAtLeast(marginPx))
        }

        val barParams = WindowManager.LayoutParams(
            barW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = barX
            y = barY
        }

        val view = ComposeView(this).apply {
            setBackgroundColor(AndroidColor.TRANSPARENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                VPetMobileTheme {
                    FloatingActionPillBar(
                        onTabSelected = { selectedTab ->
                            hideActionBar()
                            showMiniPanel(selectedTab)
                        },
                    )
                }
            }
        }
        actionBarView = view
        try {
            windowManager.addView(view, barParams)
            actionBarTimeoutJob?.cancel()
            actionBarTimeoutJob = serviceScope.launch {
                delay(ACTION_BAR_TIMEOUT_MS)
                hideActionBar()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error showing floating action pill bar", e)
            actionBarView = null
        }
    }

    private fun hideActionBar() {
        actionBarTimeoutJob?.cancel()
        actionBarTimeoutJob = null
        actionBarView?.let { view ->
            runCatching {
                if (view.isAttachedToWindow) windowManager.removeViewImmediate(view)
            }
        }
        actionBarView = null
    }

    private fun showMiniPanel(initialTab: FloatingPanelTab) {
        hideMiniPanel()
        hideSpeechBubble()
        val petParams = overlayParams ?: return
        val owner = lifecycleOwner ?: return
        val dm = resources.displayMetrics
        val density = dm.density

        petState.update { it.copy(activePanelTab = initialTab, panelFeedback = null) }

        val maxPanelW = (dm.widthPixels - (16 * density).roundToInt()).coerceAtLeast(240)
        val panelW = (MINI_PANEL_WIDTH_DP * density).roundToInt().coerceAtMost(maxPanelW)
        val panelH = (MINI_PANEL_HEIGHT_DP * density).roundToInt()
        val gapPx = (6 * density).roundToInt()
        val marginPx = (8 * density).roundToInt()

        // Position beside/above/below the pet cleanly within screen bounds
        val petCenterX = petParams.x + petParams.width / 2
        val panelX = (petCenterX - panelW / 2).coerceIn(
            marginPx,
            (dm.widthPixels - panelW - marginPx).coerceAtLeast(marginPx),
        )
        val aboveY = petParams.y - panelH - gapPx
        val belowY = petParams.y + petParams.height + gapPx
        val panelY = when {
            aboveY >= marginPx -> aboveY
            belowY + panelH <= dm.heightPixels - marginPx -> belowY
            else -> ((dm.heightPixels - panelH) / 2).coerceAtLeast(marginPx)
        }

        val panelParams = WindowManager.LayoutParams(
            panelW,
            panelH,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = panelX
            y = panelY
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
        }
        miniPanelParams = panelParams

        val view = ComposeView(this).apply {
            setBackgroundColor(AndroidColor.TRANSPARENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                VPetMobileTheme {
                    val state by petState.collectAsState()
                    FloatingMiniPanelContent(
                        activeTab = state.activePanelTab,
                        saveData = state.saveData,
                        notes = state.notes,
                        feedbackMessage = state.panelFeedback,
                        onSelectTab = { tab ->
                            petState.update { it.copy(activePanelTab = tab) }
                        },
                        onClose = { hideMiniPanel() },
                        onActivityClick = ::triggerFloatingActivity,
                        onBuyConsumable = ::buyFloatingConsumable,
                        onUseConsumable = ::useFloatingConsumable,
                        onAddNote = ::addFloatingNote,
                        onCompleteNote = ::completeFloatingNote,
                        onDeleteNote = ::deleteFloatingNote,
                        onInputFocusChanged = ::setMiniPanelFocusable,
                    )
                }
            }
        }
        miniPanelView = view
        try {
            windowManager.addView(view, panelParams)
        } catch (e: Exception) {
            Log.w(TAG, "Error showing floating mini panel", e)
            miniPanelView = null
            miniPanelParams = null
        }
    }

    /**
     * Dynamically toggles `FLAG_NOT_FOCUSABLE` on the HUD overlay window so the Android soft
     * keyboard opens smoothly while typing in the `Notes` input bar and immediately releases focus
     * back to background apps when saving or closing.
     */
    private fun setMiniPanelFocusable(focusable: Boolean) {
        val view = miniPanelView ?: return
        val params = miniPanelParams ?: return
        if (!view.isAttachedToWindow) return

        val currentlyFocusable = (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE) == 0
        if (currentlyFocusable == focusable) return

        if (focusable) {
            params.flags = (params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()) or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
            runCatching { windowManager.updateViewLayout(view, params) }
            view.post {
                val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
            }
        } else {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(view.windowToken, 0)
            params.flags = params.flags or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            params.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun hideMiniPanel() {
        setMiniPanelFocusable(false)
        miniPanelView?.let { view ->
            runCatching {
                if (view.isAttachedToWindow) windowManager.removeViewImmediate(view)
            }
        }
        miniPanelView = null
        miniPanelParams = null
    }

    private fun addFloatingNote(
        content: String,
        remindDelayMinutes: Int?,
        isUrgent: Boolean,
    ) {
        val trimmed = content.trim().take(PetNote.MAX_CONTENT_LENGTH)
        if (trimmed.isEmpty()) return
        val now = System.currentTimeMillis()
        val remindAt = remindDelayMinutes?.let { now + it * 60_000L }
        val newNote = PetNote(
            id = UUID.randomUUID().toString(),
            content = trimmed,
            remindAtMillis = remindAt,
            isUrgent = isUrgent,
            isCompleted = false,
            createdAtMillis = now,
        )
        val updatedNotes = listOf(newNote) + petState.value.notes
        petState.update { it.copy(notes = updatedNotes) }
        serviceScope.launch { prefsStore.saveNotes(updatedNotes) }
        setMiniPanelFocusable(false)

        val feedback = if (remindAt != null) {
            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            "Reminder set for ${fmt.format(Date(remindAt))}"
        } else if (isUrgent) {
            "Urgent note pinned!"
        } else {
            "Note saved!"
        }
        showPanelFeedback(feedback)
    }

    private fun completeFloatingNote(noteId: String) {
        val currentNotes = petState.value.notes
        val target = currentNotes.firstOrNull { it.id == noteId } ?: return
        if (target.isCompleted) return

        val updatedNotes = currentNotes.map { note ->
            if (note.id == noteId) note.copy(isCompleted = true) else note
        }
        lastUrgentRemindedAt.remove(noteId)
        triggeredScheduledAt.remove(noteId)

        petState.update { it.copy(notes = updatedNotes) }
        serviceScope.launch {
            prefsStore.saveNotes(updatedNotes)
        }
        if (petState.value.activeReminderNote?.id == noteId) {
            hideSpeechBubble()
        }
        showPanelFeedback("Task completed!")
        loadAnim(AnimType.HAPPY, oneShot = true, flipHorizontal = false, propOverride = PropStyle.NONE)
    }

    private fun deleteFloatingNote(noteId: String) {
        val updatedNotes = petState.value.notes.filterNot { it.id == noteId }
        lastUrgentRemindedAt.remove(noteId)
        triggeredScheduledAt.remove(noteId)
        petState.update { it.copy(notes = updatedNotes) }
        serviceScope.launch { prefsStore.saveNotes(updatedNotes) }
        if (petState.value.activeReminderNote?.id == noteId) {
            hideSpeechBubble()
            if (!isDragging && !isDismissing) {
                loadAnim(AnimType.IDLE, oneShot = false, flipHorizontal = false, propOverride = PropStyle.NONE)
            }
        }
    }

    private fun startReminderTickerLoop() {
        reminderTickerJob?.cancel()
        reminderTickerJob = serviceScope.launch {
            while (true) {
                delay(REMINDER_TICK_INTERVAL_MS)
                if (isDismissing || isDragging || speechBubbleView != null) continue
                val now = System.currentTimeMillis()
                val notes = petState.value.notes

                val dueScheduled = notes.firstOrNull { note ->
                    !note.isCompleted &&
                        note.remindAtMillis != null &&
                        now >= note.remindAtMillis &&
                        triggeredScheduledAt[note.id] != note.remindAtMillis
                }
                if (dueScheduled != null) {
                    dueScheduled.remindAtMillis?.let { triggeredScheduledAt[dueScheduled.id] = it }
                    triggerNoteReminder(dueScheduled)
                    continue
                }

                val dueUrgent = notes.firstOrNull { note ->
                    if (note.isCompleted || !note.isUrgent) return@firstOrNull false
                    val lastAt = lastUrgentRemindedAt[note.id] ?: note.createdAtMillis
                    now - lastAt >= URGENT_REMIND_INTERVAL_MS
                }
                if (dueUrgent != null) {
                    triggerNoteReminder(dueUrgent)
                }
            }
        }
    }

    private fun triggerNoteReminder(note: PetNote) {
        if (isDismissing || isDragging) return
        val now = System.currentTimeMillis()
        lastUrgentRemindedAt[note.id] = now
        lastInteractionMs = SystemClock.elapsedRealtime()

        // Deduct 10 Coins reminder service fee
        val curSave = petState.value.saveData
        val chargedSave = curSave.copy(
            coins = (curSave.coins - PetNote.REMINDER_FEE_COINS).coerceAtLeast(0),
        )
        petState.update { it.copy(saveData = chargedSave) }
        serviceScope.launch { prefsStore.saveGameSave(chargedSave) }

        walkJob?.cancel()
        throwJob?.cancel()
        activityTimerJob?.cancel()
        hideActionBar()
        hideMiniPanel()

        loadAnim(AnimType.TALK, oneShot = false, flipHorizontal = false, propOverride = PropStyle.NONE)
        showSpeechBubble(note)
    }

    private fun showSpeechBubble(note: PetNote) {
        hideSpeechBubble()
        val petParams = overlayParams ?: return
        val owner = lifecycleOwner ?: return
        val dm = resources.displayMetrics
        val density = dm.density

        petState.update { it.copy(activeReminderNote = note) }

        val maxBubbleW = (dm.widthPixels - (20 * density).roundToInt()).coerceAtLeast(200)
        val bubbleW = (SPEECH_BUBBLE_WIDTH_DP * density).roundToInt().coerceAtMost(maxBubbleW)
        val estimatedBubbleH = (124 * density).roundToInt()
        val marginPx = (8 * density).roundToInt()

        val petCenterX = petParams.x + petParams.width / 2
        val bubbleX = (petCenterX - bubbleW / 2).coerceIn(
            marginPx,
            (dm.widthPixels - bubbleW - marginPx).coerceAtLeast(marginPx),
        )
        val aboveY = petParams.y - estimatedBubbleH - (4 * density).roundToInt()
        val bubbleY = aboveY.coerceAtLeast(marginPx)

        val bubbleParams = WindowManager.LayoutParams(
            bubbleW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = bubbleX
            y = bubbleY
        }

        val view = ComposeView(this).apply {
            setBackgroundColor(AndroidColor.TRANSPARENT)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                VPetMobileTheme {
                    val state by petState.collectAsState()
                    val activeNote = state.activeReminderNote ?: note
                    PetReminderSpeechBubble(
                        note = activeNote,
                        currentCoins = state.saveData.coins,
                        onDone = { completeReminderNote(activeNote.id) },
                        onFreeze = { freezeReminderNote(activeNote.id) },
                    )
                }
            }
        }
        speechBubbleView = view
        try {
            windowManager.addView(view, bubbleParams)
        } catch (e: Exception) {
            Log.w(TAG, "Error showing reminder speech bubble", e)
            speechBubbleView = null
            petState.update { it.copy(activeReminderNote = null) }
        }
    }

    private fun hideSpeechBubble() {
        speechBubbleView?.let { view ->
            runCatching {
                if (view.isAttachedToWindow) windowManager.removeViewImmediate(view)
            }
        }
        speechBubbleView = null
        petState.update { it.copy(activeReminderNote = null) }
    }

    private fun completeReminderNote(noteId: String) {
        hideSpeechBubble()
        completeFloatingNote(noteId)
    }

    private fun freezeReminderNote(noteId: String) {
        val curSave = petState.value.saveData
        if (curSave.coins < PetNote.FREEZE_FEE_COINS) {
            showPanelFeedback("Not enough Coins")
            return
        }
        val now = System.currentTimeMillis()
        val snoozedUntil = now + SNOOZE_DURATION_MS
        val updatedSave = curSave.copy(coins = (curSave.coins - PetNote.FREEZE_FEE_COINS).coerceAtLeast(0))
        val updatedNotes = petState.value.notes.map { note ->
            if (note.id == noteId) note.copy(remindAtMillis = snoozedUntil) else note
        }
        lastUrgentRemindedAt[noteId] = now
        triggeredScheduledAt.remove(noteId)
        petState.update { it.copy(notes = updatedNotes, saveData = updatedSave) }
        serviceScope.launch {
            prefsStore.saveGameSave(updatedSave)
            prefsStore.saveNotes(updatedNotes)
        }
        hideSpeechBubble()
        if (!isDragging && !isDismissing) {
            loadAnim(AnimType.IDLE, oneShot = false, flipHorizontal = false, propOverride = PropStyle.NONE)
        }
    }

    private fun showPanelFeedback(message: String) {
        panelFeedbackJob?.cancel()
        petState.update { it.copy(panelFeedback = message) }
        panelFeedbackJob = serviceScope.launch {
            delay(2_200L)
            petState.update { it.copy(panelFeedback = null) }
        }
    }

    private fun triggerFloatingActivity(activity: PetActivity) {
        if (isDismissing) return
        lastInteractionMs = SystemClock.elapsedRealtime()
        walkJob?.cancel()
        throwJob?.cancel()
        hideMiniPanel()

        val save = petState.value.saveData
        val nextStats = save.stats.copy(
            energy = save.stats.energy + activity.energyDelta,
            hunger = save.stats.hunger + activity.hungerDelta,
            mood = save.stats.mood + activity.moodDelta,
            health = save.stats.health + activity.healthDelta,
        ).clamped()
        val updatedSave = save.copy(
            coins = (save.coins + activity.coinsDelta).coerceAtLeast(0),
            stats = nextStats,
        )
        petState.update { it.copy(saveData = updatedSave) }
        serviceScope.launch { prefsStore.saveGameSave(updatedSave) }

        if (activity.isOneShot) {
            loadAnim(activity.anim, oneShot = true, flipHorizontal = false, propOverride = PropStyle.NONE)
        } else if (activity.anim == AnimType.IDLE) {
            activityTimerJob?.cancel()
            loadAnim(AnimType.IDLE, oneShot = false, flipHorizontal = false, propOverride = PropStyle.NONE)
        } else {
            val durationMs = when (activity) {
                PetActivity.WORK_OFFICE -> WORK_DURATION_MS
                PetActivity.WORK_COOK -> COOK_DURATION_MS
                PetActivity.WORK_DISHES -> DISHES_DURATION_MS
                PetActivity.SWIM -> SWIM_DURATION_MS
                PetActivity.DANCE -> DANCE_DURATION_MS
                else -> WORK_DURATION_MS
            }
            startTimedActivity(activity.anim, PropStyle.NONE, durationMs)
        }
    }

    private fun buyFloatingConsumable(item: ShopConsumableItem) {
        val save = petState.value.saveData
        if (save.coins < item.price) {
            showPanelFeedback("Need ${item.price} Coins!")
            loadAnim(AnimType.CRY, oneShot = true, flipHorizontal = false, propOverride = PropStyle.NONE)
            return
        }
        val nextInv = save.inventory.toMutableMap()
        nextInv[item.id] = (nextInv[item.id] ?: 0) + 1
        val updatedSave = save.copy(
            coins = save.coins - item.price,
            inventory = nextInv,
        )
        petState.update { it.copy(saveData = updatedSave) }
        serviceScope.launch { prefsStore.saveGameSave(updatedSave) }
        showPanelFeedback("Bought ${item.name} (+1)")
        loadAnim(AnimType.HAPPY, oneShot = true, flipHorizontal = false, propOverride = PropStyle.NONE)
    }

    private fun useFloatingConsumable(item: ShopConsumableItem) {
        lastInteractionMs = SystemClock.elapsedRealtime()
        val save = petState.value.saveData
        val qty = save.quantityOf(item.id)
        if (qty <= 0) {
            showPanelFeedback("Out of ${item.name}!")
            return
        }
        val nextInv = save.inventory.toMutableMap()
        if (qty <= 1) nextInv.remove(item.id) else nextInv[item.id] = qty - 1
        val nextStats = save.stats.copy(
            hunger = save.stats.hunger + item.hungerDelta,
            mood = save.stats.mood + item.moodDelta,
            health = save.stats.health + item.healthDelta,
            energy = save.stats.energy + item.energyDelta,
        ).clamped()
        val updatedSave = save.copy(stats = nextStats, inventory = nextInv)
        petState.update { it.copy(saveData = updatedSave) }
        serviceScope.launch { prefsStore.saveGameSave(updatedSave) }
        showPanelFeedback("Used ${item.name}!")
        loadAnim(anim = item.animType, oneShot = true, flipHorizontal = false, propOverride = PropStyle.NONE)
    }

    private fun startTimedActivity(
        anim: AnimType,
        prop: PropStyle?,
        durationMs: Long,
        customVnPropId: String? = null,
    ) {
        activityTimerJob?.cancel()
        loadAnim(
            anim = anim,
            oneShot = false,
            flipHorizontal = false,
            propOverride = prop,
            customVnPropId = customVnPropId,
        )
        if (anim == AnimType.SWIM) startSwimRoam(durationMs)
        activityTimerJob = serviceScope.launch {
            delay(durationMs)
            if (!isDragging && petState.value.activeAnim == anim) {
                loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
            }
        }
    }

    /**
     * Swim around the screen: glide between random waypoints with a gentle sine bob,
     * flipping horizontally to face the swim direction, for the activity duration.
     */
    private fun startSwimRoam(durationMs: Long) {
        val params = overlayParams ?: return
        walkJob?.cancel()
        walkJob = serviceScope.launch {
            val dm = resources.displayMetrics
            val speed = (1.8f * dm.density).coerceAtLeast(2f)
            val bobAmp = 6f * dm.density
            val endAt = SystemClock.elapsedRealtime() + durationMs
            var x = params.x.toFloat()
            var baseY = params.y.toFloat()
            var t = 0f
            while (SystemClock.elapsedRealtime() < endAt) {
                val (xb, yb) = getSafeScreenBounds(params)
                val tx = Random.nextFloat() * xb.endInclusive
                val ty = yb.start + Random.nextFloat() * (yb.endInclusive - yb.start).coerceAtLeast(1f)
                val faceLeft = tx < x
                petState.update { it.copy(flipHorizontal = faceLeft) }
                while (SystemClock.elapsedRealtime() < endAt) {
                    if (isDismissing || isDragging || petState.value.activeAnim != AnimType.SWIM ||
                        actionBarView != null || miniPanelView != null
                    ) return@launch
                    val dx = tx - x
                    val dy = ty - baseY
                    val d = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                    if (d <= speed * 1.5f) break
                    x = (x + dx / d * speed).coerceIn(xb.start, xb.endInclusive)
                    baseY = (baseY + dy / d * speed).coerceIn(yb.start, yb.endInclusive)
                    t += 0.12f
                    params.x = x.roundToInt()
                    params.y = (baseY + kotlin.math.sin(t) * bobAmp)
                        .coerceIn(yb.start, yb.endInclusive).roundToInt()
                    updateOverlayLayoutSafe()
                    delay(33L)
                }
            }
            petState.update { it.copy(flipHorizontal = false) }
        }
    }

    private fun showDismissTarget() {
        if (closeTargetView != null) return
        val density = resources.displayMetrics.density
        val sizePx = ((DISMISS_SIZE_DP + 24) * density).roundToInt()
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
        closeTargetView = view
        try {
            windowManager.addView(view, params)
        } catch (e: Exception) {
            Log.w(TAG, "Error showing dismiss target", e)
            closeTargetView = null
        }
    }

    private fun hideDismissTarget() {
        closeTargetView?.let { view ->
            runCatching { windowManager.removeViewImmediate(view) }
        }
        closeTargetView = null
    }

    private fun updateOverlayLayoutSafe() {
        val view = petOverlayView ?: return
        val params = overlayParams ?: return
        if (!view.isAttachedToWindow) return
        try {
            windowManager.updateViewLayout(view, params)
        } catch (e: Exception) {
            Log.w(TAG, "Error updating overlay layout", e)
        }
    }

    private fun reloadSavedState() {
        serviceScope.launch {
            val savedCfg = prefsStore.loadConfig()
            val savedGame = prefsStore.loadGameSave()
            val savedNotes = prefsStore.loadNotes()
            petState.update { it.copy(config = savedCfg, saveData = savedGame, notes = savedNotes) }
            loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
        }
    }

    private fun loadAnim(
        anim: AnimType,
        oneShot: Boolean,
        flipHorizontal: Boolean? = null,
        propOverride: PropStyle? = null,
        customVnPropId: String? = null,
    ) {
        animLoadJob?.cancel()
        animLoadJob = serviceScope.launch {
            val bundle = spriteRepo.loadCatgirlBundle(anim)
                ?: spriteRepo.loadCatgirlBundle(AnimType.IDLE)
            petState.update { cur ->
                cur.copy(
                    activeAnim = anim,
                    activeProp = propOverride,
                    isOneShot = oneShot,
                    playbackNonce = cur.playbackNonce + 1,
                    flipHorizontal = flipHorizontal ?: cur.flipHorizontal,
                    bundle = bundle,
                )
            }
        }
    }

    private fun getSafeScreenBounds(params: WindowManager.LayoutParams): Pair<ClosedFloatingPointRange<Float>, ClosedFloatingPointRange<Float>> {
        val dm = resources.displayMetrics
        val statusResId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBarPx = if (statusResId > 0) resources.getDimensionPixelSize(statusResId) else (28 * dm.density).roundToInt()
        val navResId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        val navBarPx = if (navResId > 0) resources.getDimensionPixelSize(navResId) else (48 * dm.density).roundToInt()

        val maxX = (dm.widthPixels - params.width).coerceAtLeast(0).toFloat()
        val minY = statusBarPx.toFloat().coerceAtMost((dm.heightPixels - params.height).coerceAtLeast(0).toFloat())
        val maxY = (dm.heightPixels - navBarPx - params.height).coerceAtLeast(minY.roundToInt()).toFloat()
        return (0f..maxX) to (minY..maxY)
    }

    private fun startAutonomousBehaviorLoop() {
        autonomousJob?.cancel()
        autonomousJob = serviceScope.launch {
            while (true) {
                // Organic 4–8s idle/pause cycle between autonomous roaming actions
                delay(Random.nextLong(4_000L, 8_000L))
                if (isDismissing || isDragging || !powerManager.isInteractive || actionBarView != null || miniPanelView != null || speechBubbleView != null) continue

                val cur = petState.value
                if (cur.bundle == null) continue
                if (cur.activeAnim == AnimType.DRAG) continue

                val cal = Calendar.getInstance()
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                val minute = cal.get(Calendar.MINUTE)
                val isEvening = hour in 20..22 || (hour == 23 && minute < 30)

                if (cur.activeAnim == AnimType.IDLE && !cur.isOneShot) {
                    val roll = Random.nextFloat()
                    val lowMoodOrHunger = cur.saveData.stats.mood < 35 || cur.saveData.stats.hunger < 35
                    when {
                        lowMoodOrHunger && roll < 0.22f -> loadAnim(AnimType.CRY, oneShot = true, propOverride = PropStyle.NONE)

                        (hour in 11..13 || hour in 18..20) && roll < 0.22f -> {
                            val kitchenAnim = if (Random.nextBoolean()) AnimType.WORK_COOK else AnimType.WORK_DISHES
                            startTimedActivity(kitchenAnim, PropStyle.NONE, COOK_DURATION_MS)
                        }

                        (hour in 9..11 || hour in 14..17) && roll < 0.22f -> {
                            startTimedActivity(AnimType.WORK_OFFICE, PropStyle.NONE, WORK_DURATION_MS)
                        }

                        isEvening && roll < 0.22f -> {
                            val funAnim = if (Random.nextBoolean()) AnimType.DANCE else AnimType.SWIM
                            startTimedActivity(funAnim, PropStyle.NONE, DANCE_DURATION_MS)
                        }

                        roll < 0.58f -> startAutonomous2DRoam()
                        roll < 0.72f -> startPlayfulHop()
                        roll < 0.82f -> startTimedActivity(AnimType.DANCE, PropStyle.NONE, DANCE_DURATION_MS)
                        roll < 0.91f -> loadAnim(AnimType.WAVE, oneShot = true, propOverride = PropStyle.NONE)
                        else -> loadAnim(AnimType.HAPPY, oneShot = true, propOverride = PropStyle.NONE)
                    }
                }
            }
        }
    }

    /**
     * 2D Diagonal & Free-Plane Roaming (`walk` 10 FPS + `dust_step` on push-off frames):
     * Moves smoothly toward a random 2D waypoint `(targetX, targetY)` within safe screen bounds
     * at `~1.3 dp` per tick (`3–6 seconds`), with a 35% chance to latch onto left/right edges
     * for vertical climbing (`climb` 8 FPS).
     */
    private fun startAutonomous2DRoam() {
        val params = overlayParams ?: return
        val dm = resources.displayMetrics
        val (xBounds, yBounds) = getSafeScreenBounds(params)
        val maxX = xBounds.endInclusive
        val minY = yBounds.start
        val maxY = yBounds.endInclusive
        if (maxX <= 16f && (maxY - minY) <= 16f) return

        val startX = params.x.toFloat().coerceIn(0f, maxX)
        val startY = params.y.toFloat().coerceIn(minY, maxY)
        val edgeThresholdPx = 8f * dm.density

        val targetX = Random.nextFloat() * maxX
        val targetY = minY + Random.nextFloat() * (maxY - minY).coerceAtLeast(1f)
        val dx = targetX - startX
        val dy = targetY - startY
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val speedPerTickPx = (1.3f * dm.density).coerceAtLeast(1.5f)
        val vx = (dx / dist) * speedPerTickPx
        val vy = (dy / dist) * speedPerTickPx
        val walkLeft = vx < 0f

        val maxTicks = Random.nextInt(90, 180) // ~3–6 seconds at 33ms/tick

        walkJob?.cancel()
        val walkAnim = when {
            vy < 0f && kotlin.math.abs(vy) > kotlin.math.abs(vx) * 1.5f -> AnimType.WALK_BACK
            walkLeft -> AnimType.WALK_LEFT
            else -> AnimType.WALK_RIGHT
        }
        loadAnim(walkAnim, oneShot = false, flipHorizontal = false, propOverride = PropStyle.NONE)

        walkJob = serviceScope.launch {
            var floatX = startX
            var floatY = startY
            for (tick in 0 until maxTicks) {
                if (isDismissing || isDragging || !powerManager.isInteractive || actionBarView != null || miniPanelView != null || speechBubbleView != null) {
                    return@launch
                }

                floatX = (floatX + vx).coerceIn(0f, maxX)
                floatY = (floatY + vy).coerceIn(minY, maxY)
                params.x = floatX.roundToInt()
                params.y = floatY.roundToInt()
                updateOverlayLayoutSafe()

                val remDist = hypot((targetX - floatX).toDouble(), (targetY - floatY).toDouble()).toFloat()
                if (remDist <= speedPerTickPx * 1.5f) break

                val hitLeft = floatX <= edgeThresholdPx && vx < 0f
                val hitRight = floatX >= maxX - edgeThresholdPx && vx > 0f
                if (hitLeft || hitRight) {
                    break
                }
                delay(33L)
            }
            if (!isDragging && !isDismissing && (petState.value.activeAnim == AnimType.WALK_LEFT || petState.value.activeAnim == AnimType.WALK_RIGHT || petState.value.activeAnim == AnimType.WALK_BACK)) {
                loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
            }
        }
    }

    /**
     * Playful Parabolic Arc Hop (`jump` 10 FPS) when changing direction, moving between upper
     * and lower screen zones, or hopping back off a screen edge.
     */
    private fun startPlayfulHop(
        forcedTargetX: Float? = null,
        forcedTargetY: Float? = null,
    ) {
        val params = overlayParams ?: return
        val dm = resources.displayMetrics
        val (xBounds, yBounds) = getSafeScreenBounds(params)
        val maxX = xBounds.endInclusive
        val minY = yBounds.start
        val maxY = yBounds.endInclusive

        val startX = params.x.toFloat().coerceIn(0f, maxX)
        val startY = params.y.toFloat().coerceIn(minY, maxY)
        val targetX = (forcedTargetX ?: (startX + Random.nextFloat() * 140f * dm.density - 70f * dm.density))
            .coerceIn(0f, maxX)
        val targetY = (forcedTargetY ?: (minY + Random.nextFloat() * (maxY - minY).coerceAtLeast(1f)))
            .coerceIn(minY, maxY)

        walkJob?.cancel()
        loadAnim(
            anim = AnimType.JUMP,
            oneShot = false,
            flipHorizontal = targetX < startX,
            propOverride = PropStyle.NONE,
        )

        walkJob = serviceScope.launch {
            val steps = 28 // ~560ms smooth hop
            val arcLiftPx = 46f * dm.density
            for (step in 1..steps) {
                if (isDismissing || isDragging || !powerManager.isInteractive || actionBarView != null || miniPanelView != null || speechBubbleView != null) {
                    return@launch
                }
                val t = step.toFloat() / steps.toFloat()
                val arc = sin(t * Math.PI).toFloat() * arcLiftPx
                params.x = (startX + (targetX - startX) * t).roundToInt().coerceIn(0, maxX.roundToInt())
                params.y = (startY + (targetY - startY) * t - arc).roundToInt().coerceIn(minY.roundToInt(), maxY.roundToInt())
                updateOverlayLayoutSafe()
                delay(20L)
            }
            if (!isDragging && !isDismissing && petState.value.activeAnim == AnimType.JUMP) {
                loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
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
                        val cur = petState.value
                        if (isDismissing && (cur.activeAnim == AnimType.CRY || cur.activeAnim == AnimType.WAVE)) {
                            dismissServiceCleanly()
                        } else if (cur.isOneShot && !isDragging && !isDismissing) {
                            loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
                        }
                    },
                    onCharacterTapped = null,
                    showBackdrop = false,
                    flipHorizontal = state.flipHorizontal,
                    isPaused = !state.isScreenOn,
                    modifier = Modifier.size(PET_SIZE_DP.dp),
                )
            }
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pixel Companion Overlay",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Displays your frameless Pixel Companion on screen"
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
            .setContentTitle("Pixel Companion is active")
            .setContentText("Tap pet for Stats, Play, Shop, Bag & Notes • Drag to X to dismiss")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .addAction(0, "Dismiss Pet", stopPending)
            .build()
    }

    companion object {
        private const val TAG = "FloatingPetService"
        private const val CHANNEL_ID = "vpet_overlay_channel"
        private const val NOTIFICATION_ID = 1048
        private const val PET_SIZE_DP = 116
        private const val ACTION_BAR_WIDTH_DP = 296
        private const val ACTION_BAR_HEIGHT_DP = 68
        private const val ACTION_BAR_TIMEOUT_MS = 5_500L
        private const val MINI_PANEL_WIDTH_DP = 276
        private const val MINI_PANEL_HEIGHT_DP = 320
        private const val SPEECH_BUBBLE_WIDTH_DP = 236
        private const val REMINDER_TICK_INTERVAL_MS = 15_000L
        private const val URGENT_REMIND_INTERVAL_MS = 30 * 60_000L
        private const val SNOOZE_DURATION_MS = 10 * 60_000L
        private const val DISMISS_SAFETY_TIMEOUT_MS = 1_900L
        private const val WORK_DURATION_MS = 14_000L
        private const val COOK_DURATION_MS = 12_000L
        private const val DISHES_DURATION_MS = 12_000L
        private const val SWIM_DURATION_MS = 12_000L
        private const val DANCE_DURATION_MS = 10_000L
        private const val DISMISS_SIZE_DP = 58
        private const val DISMISS_BOTTOM_MARGIN_DP = 44
        private const val DISMISS_ACTIVATION_RADIUS_DP = 56f
        private const val RESIST_WARNING_RADIUS_DP = 150f
        private const val RESIST_PUSH_OFFSET_DP = 14f
        private const val THROW_VELOCITY_THRESHOLD_PX_S = 800f
        private const val MAX_THROW_SPEED_PX_S = 3200f
        private const val GRAVITY_PX_S2 = 2200f
        private const val AIR_DRAG_PER_TICK = 0.988f
        private const val EDGE_BOUNCE_RESTITUTION = 0.68f
        private const val TOP_BOUNCE_RESTITUTION = 0.55f
        private const val MAX_THROW_DURATION_MS = 3_000L
        private const val LATE_NIGHT_SLEEP_GRACE_MS = 15_000L
        private const val AUTO_SLEEP_AFTER_MS = 60_000L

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

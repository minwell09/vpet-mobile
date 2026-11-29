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
import android.graphics.RectF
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
import com.vpet.mobile.data.AtlasSpriteRepository
import com.vpet.mobile.data.CharacterPreferencesStore
import com.vpet.mobile.engine.ModularCharacterCanvas
import com.vpet.mobile.model.AnimType
import com.vpet.mobile.model.ModularCharacterConfig
import com.vpet.mobile.model.ModularRenderBundle
import com.vpet.mobile.model.PetActivity
import com.vpet.mobile.model.PropStyle
import com.vpet.mobile.model.ShopCatalog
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
import java.util.Calendar
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class PetQuickAction(val icon: String, val label: String) {
    BAG("🎒", "Bag"),
    WORK("💻", "Work"),
    GAMING("🎮", "Gaming"),
    MOVIE("🍿", "Movie"),
    SHOP("🛍", "Shop"),
}

private data class FloatingPetUiState(
    val config: ModularCharacterConfig = ModularCharacterConfig(),
    val activeAnim: AnimType = AnimType.IDLE,
    val activeProp: PropStyle? = null,
    val isOneShot: Boolean = false,
    val playbackNonce: Int = 0,
    val flipHorizontal: Boolean = false,
    val bundle: ModularRenderBundle? = null,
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
 * Compact 5-bubble English pixel-art quick-action menu (`Bag`, `Work`, `Gaming`, `Movie`, `Shop`)
 * displayed above/around the pet for 4 seconds on single tap.
 */
@SuppressLint("ViewConstructor")
private class ActionBubbleMenuView(
    context: Context,
    private val onActionSelected: (PetQuickAction) -> Unit,
) : View(context) {
    private val density = context.resources.displayMetrics.density
    private val actions = PetQuickAction.entries
    private val bubbleRects = Array(actions.size) { RectF() }

    private val outerBorderPaint = Paint().apply {
        style = Paint.Style.FILL
        color = 0xFF3B1E0E.toInt()
        isAntiAlias = false
    }
    private val bevelPaint = Paint().apply {
        style = Paint.Style.FILL
        color = 0xFFFFD86B.toInt()
        isAntiAlias = false
    }
    private val fillPaint = Paint().apply {
        style = Paint.Style.FILL
        color = 0xFFF6E2B3.toInt()
        isAntiAlias = false
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        textSize = 15f * density
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF3B1E0E.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 9.5f * density
        typeface = Typeface.DEFAULT_BOLD
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val gap = 4f * density
        val bubbleW = 48f * density
        val bubbleH = 44f * density
        val totalW = actions.size * bubbleW + (actions.size - 1) * gap
        val startX = (w - totalW) / 2f
        val topY = (h - bubbleH) / 2f
        for (i in actions.indices) {
            val left = startX + i * (bubbleW + gap)
            bubbleRects[i].set(left, topY, left + bubbleW, topY + bubbleH)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val border = 2f * density
        val bevel = 1.5f * density
        for (i in actions.indices) {
            val r = bubbleRects[i]
            canvas.drawRect(r, outerBorderPaint)
            canvas.drawRect(
                r.left + border,
                r.top + border,
                r.right - border,
                r.bottom - border,
                bevelPaint,
            )
            canvas.drawRect(
                r.left + border + bevel,
                r.top + border + bevel,
                r.right - border - bevel,
                r.bottom - border - bevel,
                fillPaint,
            )
            val cx = r.centerX()
            canvas.drawText(actions[i].icon, cx, r.top + 20f * density, iconPaint)
            canvas.drawText(actions[i].label, cx, r.bottom - 6f * density, labelPaint)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            val tx = event.x
            val ty = event.y
            for (i in actions.indices) {
                if (bubbleRects[i].contains(tx, ty)) {
                    onActionSelected(actions[i])
                    return true
                }
            }
        }
        return true
    }
}

/**
 * 100% Frameless & Transparent Floating Pet Overlay Service:
 * - Zero borders/cards/backgrounds around the `104.dp` character.
 * - Bug-free dismiss: `cleanupOverlayViews()` removes all views with `removeViewImmediate`
 *   before calling `stopForeground(STOP_FOREGROUND_REMOVE)` and `stopSelf()`, and handles
 *   both `ACTION_UP` and `ACTION_CANCEL` so the `✕` close circle never gets stuck.
 * - Single Tap: wakes up if sleeping; otherwise opens 5 English pixel bubbles (`Bag`, `Work`,
 *   `Gaming`, `Movie`, `Shop`) for 4 seconds.
 * - Double Tap: re-opens `MainActivity`.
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

    private var closeButtonView: DismissTargetView? = null
    private var actionMenuView: ActionBubbleMenuView? = null

    private var animLoadJob: Job? = null
    private var autonomousJob: Job? = null
    private var walkJob: Job? = null
    private var activityTimerJob: Job? = null
    private var actionMenuTimeoutJob: Job? = null
    private var pendingSingleTapJob: Job? = null

    private var isDragging = false
    private var overDismissZone = false
    private var pendingSleepAfterYawn = false
    private var lastInteractionMs = 0L
    private var lastTapUpMs = 0L

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        powerManager = getSystemService(POWER_SERVICE) as PowerManager
        spriteRepo = AtlasSpriteRepository(applicationContext)
        prefsStore = CharacterPreferencesStore(applicationContext)
        lastInteractionMs = SystemClock.elapsedRealtime()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            dismissServiceCleanly()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission not granted; stopping FloatingPetService.")
            dismissServiceCleanly()
            return START_NOT_STICKY
        }

        lastInteractionMs = SystemClock.elapsedRealtime()
        pendingSleepAfterYawn = false
        startForegroundCompat()
        attachOverlayIfNeeded()
        reloadSavedCharacter()
        startAutonomousBehaviorLoop()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        cancelAllJobs()
        cleanupOverlayViews()
        spriteRepo.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun cancelAllJobs() {
        pendingSingleTapJob?.cancel()
        actionMenuTimeoutJob?.cancel()
        activityTimerJob?.cancel()
        walkJob?.cancel()
        autonomousJob?.cancel()
        animLoadJob?.cancel()
    }

    /**
     * Immediately removes all overlay windows (`actionMenuView`, `closeButtonView`, `petOverlayView`)
     * using `removeViewImmediate` so no lingering `✕` circle or ghost pet ever remains on screen.
     */
    private fun cleanupOverlayViews() {
        isDragging = false
        overDismissZone = false

        actionMenuTimeoutJob?.cancel()
        actionMenuTimeoutJob = null
        actionMenuView?.let { view ->
            safeRemoveViewImmediate(view)
        }
        actionMenuView = null

        closeButtonView?.let { view ->
            safeRemoveViewImmediate(view)
        }
        closeButtonView = null

        petOverlayView?.let { view ->
            safeRemoveViewImmediate(view)
        }
        petOverlayView = null
        overlayParams = null

        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
    }

    private fun safeRemoveViewImmediate(view: View) {
        if (!view.isAttachedToWindow) return
        try {
            windowManager.removeViewImmediate(view)
        } catch (e: Exception) {
            Log.w(TAG, "removeViewImmediate fallback for ${view.javaClass.simpleName}", e)
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
        }
    }

    private fun dismissServiceCleanly() {
        cancelAllJobs()
        cleanupOverlayViews()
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
                            pendingSleepAfterYawn = false
                            pendingSingleTapJob?.cancel()
                            walkJob?.cancel()
                            activityTimerJob?.cancel()
                            hideActionMenu()
                            showDismissTarget()
                            dragAnimType = AnimType.DRAGGED
                            loadAnim(dragAnimType, oneShot = false, propOverride = PropStyle.NONE)
                        }
                        if (isDragging) {
                            lastInteractionMs = SystemClock.elapsedRealtime()
                            val nextX = (startWinX + dx).roundToInt().coerceIn(0, maxX)
                            val nextY = (startWinY + dy).roundToInt().coerceIn(0, maxY)
                            curParams.x = nextX
                            curParams.y = nextY
                            updateOverlayLayoutSafe()

                            val edgeThreshold = (10 * dm.density).roundToInt()
                            val nearEdge = nextX <= edgeThreshold || nextX >= maxX - edgeThreshold
                            val desiredDragAnim = if (nearEdge) AnimType.CLIMB else AnimType.DRAGGED
                            if (desiredDragAnim != dragAnimType) {
                                dragAnimType = desiredDragAnim
                                loadAnim(dragAnimType, oneShot = false, propOverride = PropStyle.NONE)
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
                            closeButtonView?.isHighlighted = hovering
                        }
                        true
                    }

                    MotionEvent.ACTION_UP -> {
                        lastInteractionMs = SystemClock.elapsedRealtime()
                        if (isDragging) {
                            val shouldDismiss = overDismissZone
                            isDragging = false
                            overDismissZone = false
                            hideDismissTarget()
                            if (shouldDismiss) {
                                dismissServiceCleanly()
                            } else {
                                loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
                            }
                        } else {
                            hideDismissTarget()
                            handlePetTap()
                        }
                        true
                    }

                    MotionEvent.ACTION_CANCEL -> {
                        lastInteractionMs = SystemClock.elapsedRealtime()
                        val wasDragging = isDragging
                        isDragging = false
                        overDismissZone = false
                        hideDismissTarget()
                        if (wasDragging) {
                            loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
                        }
                        true
                    }

                    else -> false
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

    private fun handlePetTap() {
        val now = SystemClock.elapsedRealtime()
        lastInteractionMs = now
        if (now - lastTapUpMs <= DOUBLE_TAP_WINDOW_MS) {
            pendingSingleTapJob?.cancel()
            lastTapUpMs = 0L
            hideActionMenu()
            openMainAppAndDismiss(MainActivity.SECTION_WARDROBE)
        } else {
            lastTapUpMs = now
            pendingSingleTapJob?.cancel()
            pendingSingleTapJob = serviceScope.launch {
                delay(DOUBLE_TAP_WINDOW_MS)
                pendingSleepAfterYawn = false
                walkJob?.cancel()
                val curAnim = petState.value.activeAnim
                if (curAnim == AnimType.SLEEP) {
                    hideActionMenu()
                    activityTimerJob?.cancel()
                    loadAnim(AnimType.WAKEUP, oneShot = true, flipHorizontal = false, propOverride = PropStyle.NONE)
                } else if (actionMenuView != null) {
                    hideActionMenu()
                } else {
                    showActionMenu()
                }
            }
        }
    }

    private fun showActionMenu() {
        hideActionMenu()
        val petParams = overlayParams ?: return
        val dm = resources.displayMetrics
        val density = dm.density

        val menuW = (ACTION_MENU_WIDTH_DP * density).roundToInt()
        val menuH = (ACTION_MENU_HEIGHT_DP * density).roundToInt()
        val gapPx = (4 * density).roundToInt()
        val marginPx = (6 * density).roundToInt()

        val petCenterX = petParams.x + petParams.width / 2
        val menuX = (petCenterX - menuW / 2).coerceIn(marginPx, (dm.widthPixels - menuW - marginPx).coerceAtLeast(marginPx))
        val aboveY = petParams.y - menuH - gapPx
        val belowY = petParams.y + petParams.height + gapPx
        val menuY = if (aboveY >= marginPx) {
            aboveY
        } else {
            belowY.coerceAtMost((dm.heightPixels - menuH - marginPx).coerceAtLeast(marginPx))
        }

        val menuParams = WindowManager.LayoutParams(
            menuW,
            menuH,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = menuX
            y = menuY
        }

        val view = ActionBubbleMenuView(this) { action ->
            onQuickActionSelected(action)
        }
        actionMenuView = view
        try {
            windowManager.addView(view, menuParams)
            actionMenuTimeoutJob?.cancel()
            actionMenuTimeoutJob = serviceScope.launch {
                delay(ACTION_MENU_TIMEOUT_MS)
                hideActionMenu()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error showing action bubble menu", e)
            actionMenuView = null
        }
    }

    private fun hideActionMenu() {
        actionMenuTimeoutJob?.cancel()
        actionMenuTimeoutJob = null
        actionMenuView?.let { view ->
            safeRemoveViewImmediate(view)
        }
        actionMenuView = null
    }

    private fun onQuickActionSelected(action: PetQuickAction) {
        lastInteractionMs = SystemClock.elapsedRealtime()
        pendingSleepAfterYawn = false
        hideActionMenu()
        walkJob?.cancel()

        when (action) {
            PetQuickAction.BAG -> {
                serviceScope.launch {
                    val save = prefsStore.loadGameSave()
                    val firstOwned = save.inventory.entries
                        .firstOrNull { it.value > 0 && ShopCatalog.consumablesById.containsKey(it.key) }
                    if (firstOwned == null) {
                        openMainAppAndDismiss(MainActivity.SECTION_SHOP)
                    } else {
                        val item = ShopCatalog.consumablesById.getValue(firstOwned.key)
                        val nextInv = save.inventory.toMutableMap()
                        if (firstOwned.value <= 1) nextInv.remove(item.id) else nextInv[item.id] = firstOwned.value - 1
                        val nextStats = save.stats.copy(
                            hunger = save.stats.hunger + item.hungerDelta,
                            mood = save.stats.mood + item.moodDelta,
                            health = save.stats.health + item.healthDelta,
                            energy = save.stats.energy + item.energyDelta,
                        ).clamped()
                        prefsStore.saveGameSave(save.copy(stats = nextStats, inventory = nextInv))
                        startTimedActivity(
                            anim = item.animType,
                            prop = null,
                            durationMs = EAT_DURATION_MS,
                            customVnPropId = item.id,
                        )
                    }
                }
            }

            PetQuickAction.WORK -> {
                applyActivityReward(PetActivity.WORK)
                startTimedActivity(AnimType.WORK, PropStyle.DESK_LAPTOP, WORK_DURATION_MS)
            }

            PetQuickAction.GAMING -> {
                applyActivityReward(PetActivity.PC_GAMING)
                startTimedActivity(AnimType.CHILL, PropStyle.PC_GAMING, CHILL_DURATION_MS)
            }

            PetQuickAction.MOVIE -> {
                applyActivityReward(PetActivity.WATCH_MOVIE)
                startTimedActivity(AnimType.WATCH_MOVIE, PropStyle.CINEMA_SEAT, WATCH_MOVIE_DURATION_MS)
            }

            PetQuickAction.SHOP -> {
                openMainAppAndDismiss(MainActivity.SECTION_SHOP)
            }
        }
    }

    private fun applyActivityReward(activity: PetActivity) {
        serviceScope.launch {
            val save = prefsStore.loadGameSave()
            val nextStats = save.stats.copy(
                energy = save.stats.energy + activity.energyDelta,
                hunger = save.stats.hunger + activity.hungerDelta,
                mood = save.stats.mood + activity.moodDelta,
                health = save.stats.health + activity.healthDelta,
            ).clamped()
            prefsStore.saveGameSave(
                save.copy(
                    coins = (save.coins + activity.coinsDelta).coerceAtLeast(0),
                    stats = nextStats,
                ),
            )
        }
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
        activityTimerJob = serviceScope.launch {
            delay(durationMs)
            if (!isDragging && petState.value.activeAnim == anim) {
                loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
            }
        }
    }

    private fun openMainAppAndDismiss(section: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_INITIAL_SECTION, section)
        }
        startActivity(intent)
        dismissServiceCleanly()
    }

    private fun showDismissTarget() {
        if (closeButtonView != null) return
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
        closeButtonView = view
        try {
            windowManager.addView(view, params)
        } catch (e: Exception) {
            Log.w(TAG, "Error showing dismiss target", e)
            closeButtonView = null
        }
    }

    private fun hideDismissTarget() {
        closeButtonView?.let { view ->
            safeRemoveViewImmediate(view)
        }
        closeButtonView = null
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

    private fun reloadSavedCharacter() {
        serviceScope.launch {
            val saved = prefsStore.loadConfig()
            petState.update { it.copy(config = saved) }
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
        val cfg = petState.value.config
        animLoadJob = serviceScope.launch {
            val bundle = spriteRepo.loadModularBundle(cfg, anim, propOverride, customVnPropId)
                ?: spriteRepo.loadModularBundle(cfg, AnimType.IDLE, PropStyle.NONE)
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

    private fun triggerYawnThenSleep() {
        if (petState.value.activeAnim == AnimType.SLEEP || pendingSleepAfterYawn) return
        walkJob?.cancel()
        activityTimerJob?.cancel()
        hideActionMenu()
        pendingSleepAfterYawn = true
        loadAnim(AnimType.YAWN, oneShot = true, flipHorizontal = false, propOverride = PropStyle.NONE)
    }

    private fun startAutonomousBehaviorLoop() {
        autonomousJob?.cancel()
        autonomousJob = serviceScope.launch {
            while (true) {
                delay(Random.nextLong(4200L, 5600L))
                if (isDragging || !powerManager.isInteractive || actionMenuView != null) continue

                val cur = petState.value
                if (cur.bundle == null) continue

                val idleDurationMs = SystemClock.elapsedRealtime() - lastInteractionMs
                val cal = Calendar.getInstance()
                val hour = cal.get(Calendar.HOUR_OF_DAY)
                val minute = cal.get(Calendar.MINUTE)
                val isLateNight = (hour == 23 && minute >= 30) || hour < 6
                val isEvening = hour in 20..22 || (hour == 23 && minute < 30)

                if (idleDurationMs >= AUTO_SLEEP_AFTER_MS || (isLateNight && idleDurationMs >= LATE_NIGHT_SLEEP_GRACE_MS)) {
                    if (cur.activeAnim != AnimType.SLEEP && !pendingSleepAfterYawn) {
                        triggerYawnThenSleep()
                    }
                    continue
                }

                if (cur.activeAnim == AnimType.IDLE && !cur.isOneShot) {
                    val roll = Random.nextFloat()
                    when {
                        (hour in 11..13 || hour in 18..20) && roll < 0.35f -> {
                            val prop = if (Random.nextBoolean()) PropStyle.FOOD_BURGER else PropStyle.DRINK_BOBA
                            startTimedActivity(AnimType.EAT, prop, EAT_DURATION_MS)
                        }

                        (hour in 9..11 || hour in 14..17) && roll < 0.35f -> {
                            val prop = if (Random.nextFloat() < 0.7f) PropStyle.DESK_LAPTOP else PropStyle.DESK_BOOK
                            startTimedActivity(AnimType.WORK, prop, WORK_DURATION_MS)
                        }

                        isEvening && roll < 0.35f -> {
                            if (Random.nextBoolean()) {
                                startTimedActivity(AnimType.CHILL, PropStyle.PC_GAMING, CHILL_DURATION_MS)
                            } else {
                                startTimedActivity(AnimType.WATCH_MOVIE, PropStyle.CINEMA_SEAT, WATCH_MOVIE_DURATION_MS)
                            }
                        }

                        roll < 0.55f -> startAutonomousWalk()
                        roll < 0.65f -> loadAnim(AnimType.YAWN, oneShot = true, propOverride = PropStyle.NONE)
                        else -> loadAnim(AnimType.BLINK, oneShot = true, propOverride = PropStyle.NONE)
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
        loadAnim(AnimType.WALK, oneShot = false, flipHorizontal = walkLeft, propOverride = PropStyle.NONE)

        walkJob = serviceScope.launch {
            var floatX = params.x.toFloat()
            for (tick in 0 until totalTicks) {
                if (isDragging || !powerManager.isInteractive || actionMenuView != null) return@launch
                if (SystemClock.elapsedRealtime() - lastInteractionMs >= AUTO_SLEEP_AFTER_MS) {
                    triggerYawnThenSleep()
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
                        if (petState.value.isOneShot && !isDragging) {
                            if (pendingSleepAfterYawn && petState.value.activeAnim == AnimType.YAWN) {
                                pendingSleepAfterYawn = false
                                loadAnim(AnimType.SLEEP, oneShot = false, flipHorizontal = false, propOverride = PropStyle.NONE)
                            } else {
                                loadAnim(AnimType.IDLE, oneShot = false, propOverride = PropStyle.NONE)
                            }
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
            .setContentText("Tap to interact • Double tap for Wardrobe & Shop")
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
        private const val PET_SIZE_DP = 104
        private const val ACTION_MENU_WIDTH_DP = 264
        private const val ACTION_MENU_HEIGHT_DP = 50
        private const val ACTION_MENU_TIMEOUT_MS = 4_000L
        private const val EAT_DURATION_MS = 10_000L
        private const val WORK_DURATION_MS = 14_000L
        private const val CHILL_DURATION_MS = 14_000L
        private const val WATCH_MOVIE_DURATION_MS = 16_000L
        private const val DISMISS_SIZE_DP = 58
        private const val DISMISS_BOTTOM_MARGIN_DP = 44
        private const val DISMISS_HIT_RADIUS_DP = 72
        private const val DOUBLE_TAP_WINDOW_MS = 260L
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

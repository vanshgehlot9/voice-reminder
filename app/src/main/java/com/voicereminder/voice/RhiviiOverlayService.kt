package com.voicereminder.voice

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/**
 * System-wide floating WindowManager overlay hosting [RhiviiFloatingAssistantPill].
 * Displays over the Android home screen and third-party apps when SYSTEM_ALERT_WINDOW is granted.
 */
class RhiviiOverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    companion object {
        private const val TAG = "RhiviiOverlayService"

        fun start(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                return
            }
            try {
                context.startService(Intent(context, RhiviiOverlayService::class.java))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start RhiviiOverlayService", e)
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, RhiviiOverlayService::class.java))
            } catch (_: Exception) {}
        }
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        try {
            savedStateController.performAttach()
            savedStateController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                stopSelf()
                return
            }

            showOverlay()
        } catch (e: Throwable) {
            Log.e(TAG, "Overlay service failed safely", e)
            stopSelf()
        }
    }

    private fun showOverlay() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm
        val displayMetrics = resources.displayMetrics
        val screenWidth = displayMetrics.widthPixels

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            x = 0
            y = (72 * displayMetrics.density).toInt()
        }
        layoutParams = params

        val composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@RhiviiOverlayService)
            setViewTreeSavedStateRegistryOwner(this@RhiviiOverlayService)
            setContent {
                val manager = VoiceSessionManager.instance
                if (manager != null) {
                    val uiState by manager.uiState.collectAsState()
                    Box(
                        modifier = Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = {
                                    // Snap horizontally to nearest edge or center
                                    this@RhiviiOverlayService.layoutParams?.let { lp ->
                                        val edgeLimit = (screenWidth * 0.25f).toInt()
                                        lp.x = when {
                                            lp.x > edgeLimit / 2 -> edgeLimit
                                            lp.x < -edgeLimit / 2 -> -edgeLimit
                                            else -> 0
                                        }
                                        runCatching { wm.updateViewLayout(this@apply, lp) }
                                    }
                                },
                            ) { change, dragAmount ->
                                change.consume()
                                this@RhiviiOverlayService.layoutParams?.let { lp ->
                                    lp.x += dragAmount.x.toInt()
                                    lp.y = (lp.y - dragAmount.y.toInt()).coerceIn(24, displayMetrics.heightPixels / 2)
                                    runCatching { wm.updateViewLayout(this@apply, lp) }
                                }
                            }
                        },
                    ) {
                        RhiviiFloatingAssistantPill(
                            uiState = uiState,
                            onMicTap = { manager.manualTrigger() },
                            onConfirmCommand = { text -> manager.confirmRecognizedCommand(text) },
                            onCancel = { manager.cancel() },
                        )
                    }
                }
            }
        }
        overlayView = composeView

        try {
            wm.addView(composeView, params)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to attach overlay view", e)
            stopSelf()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        overlayView?.let { view ->
            runCatching { windowManager?.removeViewImmediate(view) }
        }
        overlayView = null
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

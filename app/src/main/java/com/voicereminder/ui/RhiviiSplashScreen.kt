package com.voicereminder.ui

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.rive.runtime.kotlin.RiveAnimationView
import app.rive.runtime.kotlin.controllers.RiveFileController
import app.rive.runtime.kotlin.core.Alignment as RiveAlignment
import app.rive.runtime.kotlin.core.File
import app.rive.runtime.kotlin.core.Fit
import app.rive.runtime.kotlin.core.Loop
import app.rive.runtime.kotlin.core.PlayableInstance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val TAG = "RhiviiSplashScreen"
private const val RIVE_ASSET_NAME = "rhivii_splash.riv"
private const val FALLBACK_TIMEOUT_MS = 4500L

// RHIVII Official Warm Ivory Background
private val RhiviiIvory = Color(0xFFFFFFFF)

private data class LoadedRiveSplash(
    val file: File,
    val artboardName: String?,
    val stateMachineName: String?,
    val animationName: String?,
)

/**
 * Full-screen, edge-to-edge Rive splash screen for RHIVII.
 *
 * Loads `assets/rhivii_splash.riv` on Dispatchers.IO, inspects its artboard and
 * state machine / animation metadata, binds it to RiveAnimationView with
 * Fit.CONTAIN + Alignment.CENTER on a seamless #F8F5EF warm ivory canvas,
 * and transitions once to the destination when playback finishes (or on error/timeout).
 */
@Composable
fun RhiviiSplashScreen(
    onAnimationComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnComplete by rememberUpdatedState(onAnimationComplete)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var loadedSplash by remember { mutableStateOf<LoadedRiveSplash?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var hasNavigated by remember { mutableStateOf(false) }
    var riveViewRef by remember { mutableStateOf<RiveAnimationView?>(null) }

    fun navigateOnce() {
        val trigger = {
            if (!hasNavigated) {
                hasNavigated = true
                currentOnComplete()
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            trigger()
        } else {
            mainHandler.post(trigger)
        }
    }

    // Load and inspect the Rive file on IO dispatcher so we never block the main thread.
    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = context.assets.open(RIVE_ASSET_NAME).use { it.readBytes() }
                val file = File(bytes)
                val artboardNames = file.artboardNames
                val artboard = file.firstArtboard
                try {
                    val artboardName = artboard.name.takeIf { it.isNotBlank() }
                        ?: artboardNames.firstOrNull()
                    val stateMachineCount = artboard.stateMachineCount
                    val animationCount = artboard.animationCount

                    val stateMachineName = if (stateMachineCount > 0) {
                        artboard.stateMachine(0).name
                    } else {
                        null
                    }
                    val animationName = if (stateMachineName == null && animationCount > 0) {
                        artboard.animation(0).name
                    } else {
                        null
                    }

                    Log.d(
                        TAG,
                        "Loaded $RIVE_ASSET_NAME: artboards=$artboardNames, " +
                            "selectedArtboard=$artboardName, " +
                            "stateMachine=$stateMachineName (count=$stateMachineCount), " +
                            "animation=$animationName (count=$animationCount)"
                    )

                    LoadedRiveSplash(
                        file = file,
                        artboardName = artboardName,
                        stateMachineName = stateMachineName,
                        animationName = animationName,
                    )
                } finally {
                    artboard.release()
                }
            }
        }

        result.onSuccess { loaded ->
            loadedSplash = loaded
        }.onFailure { error ->
            Log.e(TAG, "Failed to load Rive splash asset $RIVE_ASSET_NAME", error)
            loadFailed = true
            navigateOnce()
        }
    }

    // Safety fallback so the user is never stuck on the splash screen.
    LaunchedEffect(loadedSplash, loadFailed) {
        if (loadFailed) {
            navigateOnce()
            return@LaunchedEffect
        }
        if (loadedSplash != null) {
            delay(FALLBACK_TIMEOUT_MS)
            if (!hasNavigated) {
                Log.d(TAG, "Fallback timeout reached; transitioning from splash.")
                navigateOnce()
            }
        }
    }

    // Handle lifecycle pause/resume cleanly.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            val view = riveViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_PAUSE -> view.pause()
                Lifecycle.Event.ON_RESUME -> if (!hasNavigated) view.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RhiviiIvory),
        contentAlignment = Alignment.Center,
    ) {
        val splash = loadedSplash
        if (splash != null) {
            var hasStartedPlaying by remember { mutableStateOf(false) }
            val listener = remember {
                object : RiveFileController.Listener {
                    override fun notifyPlay(animation: PlayableInstance) {
                        Log.d(TAG, "Rive notifyPlay: ${animation.name}")
                        hasStartedPlaying = true
                    }

                    override fun notifyPause(animation: PlayableInstance) {
                        Log.d(TAG, "Rive notifyPause: ${animation.name}")
                    }

                    override fun notifyStop(animation: PlayableInstance) {
                        Log.d(TAG, "Rive notifyStop: ${animation.name}, hasStartedPlaying=$hasStartedPlaying")
                        if (hasStartedPlaying) {
                            navigateOnce()
                        }
                    }

                    override fun notifyLoop(animation: PlayableInstance) {
                        Log.d(TAG, "Rive notifyLoop: ${animation.name}")
                    }

                    override fun notifyStateChanged(stateMachineName: String, stateName: String) {
                        Log.d(TAG, "Rive state changed: $stateMachineName -> $stateName")
                        if (hasStartedPlaying && (
                                stateName.equals("ExitState", ignoreCase = true) ||
                                    stateName.equals("Exit", ignoreCase = true)
                                )
                        ) {
                            navigateOnce()
                        }
                    }
                }
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    RiveAnimationView(ctx).apply {
                        addOnAttachStateChangeListener(object : android.view.View.OnAttachStateChangeListener {
                            override fun onViewAttachedToWindow(v: android.view.View) = Unit
                            override fun onViewDetachedFromWindow(v: android.view.View) {
                                v.removeOnAttachStateChangeListener(this)
                                // Release our File reference only after onDetachedFromWindow completes
                                v.post { runCatching { splash.file.release() } }
                            }
                        })
                        try {
                            setRiveFile(
                                file = splash.file,
                                artboardName = splash.artboardName,
                                animationName = splash.animationName,
                                stateMachineName = splash.stateMachineName,
                                autoplay = true,
                                autoBind = true,
                                fit = Fit.CONTAIN,
                                alignment = RiveAlignment.CENTER,
                                loop = Loop.ONESHOT,
                            )
                            registerListener(listener)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to bind RiveFile to RiveAnimationView", e)
                            navigateOnce()
                        }
                        riveViewRef = this
                    }
                },
                onRelease = { view ->
                    view.unregisterListener(listener)
                    view.stop()
                    if (riveViewRef === view) {
                        riveViewRef = null
                    }
                },
            )
        }
    }
}

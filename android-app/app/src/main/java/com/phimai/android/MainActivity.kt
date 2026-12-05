package com.phimai.android

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.phimai.android.player.PlaybackManager
import com.phimai.android.ui.MainScreen
import com.phimai.android.ui.adaptive.ProvideWidthClass
import com.phimai.android.ui.screens.watch.ExoPlayerView
import com.phimai.android.ui.theme.PhimAiTheme
import com.phimai.android.ui.theme.cinema
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var playbackManager: PlaybackManager

    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode: StateFlow<Boolean> = _isInPipMode

    private val _pipVideoUrl = MutableStateFlow<String?>(null)
    val pipVideoUrl: StateFlow<String?> = _pipVideoUrl

    private val _pipAudioUrl = MutableStateFlow<String?>(null)
    val pipAudioUrl: StateFlow<String?> = _pipAudioUrl

    fun setPipVideo(videoUrl: String, audioUrl: String?) {
        _pipVideoUrl.value = videoUrl
        _pipAudioUrl.value = audioUrl
    }

    private val notificationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    private fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ensureNotificationPermission()
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        window.decorView.setBackgroundColor(if (isNight) AndroidColor.BLACK else AndroidColor.WHITE)

        setContent {
            val isInPip by isInPipMode.collectAsState()
            val pipVideoUrl by pipVideoUrl.collectAsState()
            val pipAudioUrl by pipAudioUrl.collectAsState()
            val keepScreenOn by playbackManager.keepScreenOn.collectAsState()

            DisposableEffect(keepScreenOn) {
                if (keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            PhimAiTheme {
                ProvideWidthClass {
                    Surface(modifier = Modifier.fillMaxSize(), color = cinema.obsidian) {
                        if (isInPip && pipVideoUrl != null) {
                            LaunchedEffect(pipVideoUrl, pipAudioUrl) {
                                val url = pipVideoUrl!!
                                if (!playbackManager.isLoadedFor(url)) {
                                    val id = playbackManager.nowPlaying.value?.filmId?.ifBlank { null } ?: "pip"
                                    playbackManager.playDirect(id, url, pipAudioUrl)
                                }
                            }
                            ExoPlayerView(
                                videoUrl = pipVideoUrl!!,
                                audioUrl = pipAudioUrl,
                                sharedPlayer = playbackManager.player,
                                isFullscreen = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            MainScreen()
                        }
                    }
                }
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        _isInPipMode.value = isInPictureInPictureMode
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

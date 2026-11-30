package com.phimai.android.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSink
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.DefaultDashChunkSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.mediacodec.MediaCodecUtil
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import com.phimai.android.data.model.QualityTier
import com.phimai.android.data.net.PhimAiHttp
import com.phimai.android.data.util.PhimAiUtils
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

data class NowPlaying(
    val filmId: String = "",
    val title: String = "",
    val channelTitle: String = "",
    val thumbnail: String = ""
)

fun shouldKeepScreenOn(
    isPlaying: Boolean,
    playWhenReady: Boolean,
    playbackState: Int,
    hasError: Boolean = false
): Boolean = !hasError && (isPlaying || (playWhenReady && playbackState == Player.STATE_BUFFERING))

fun clampInitialBitrateBps(savedBps: Long): Long =
    if (savedBps >= 500_000L) savedBps.coerceIn(1_500_000L, 60_000_000L) else 8_000_000L

fun preferredMimeTypesForTier(
    tier: QualityTier,
    hardwareAv1: Boolean,
    hardwareVp9: Boolean = true
): Array<String> = when {
    hardwareAv1 -> when (tier) {
        QualityTier.AUTO,
        QualityTier.UHD_4K,
        QualityTier.QHD_2K,
        QualityTier.FHD_1080 -> emptyArray()
        QualityTier.HD_720,
        QualityTier.SD_480,
        QualityTier.LOW_360 -> arrayOf(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_VP9, MimeTypes.VIDEO_AV1)
    }
    hardwareVp9 -> when (tier) {
        QualityTier.AUTO,
        QualityTier.UHD_4K,
        QualityTier.QHD_2K -> arrayOf(MimeTypes.VIDEO_VP9, MimeTypes.VIDEO_H264)
        QualityTier.FHD_1080,
        QualityTier.HD_720,
        QualityTier.SD_480,
        QualityTier.LOW_360 -> arrayOf(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_VP9)
    }
    else -> arrayOf(MimeTypes.VIDEO_H264)
}

fun nextStepDownHeight(activeHeight: Int, currentCap: Int): Int? {
    val effective = when {
        currentCap > 0 && activeHeight > 0 -> minOf(currentCap, activeHeight)
        currentCap > 0 -> currentCap
        activeHeight > 0 -> activeHeight
        else -> 1080
    }
    return when {
        effective > 1440 -> 1440
        effective > 1080 -> 1080
        effective > 720 -> 720
        effective > 480 -> 480
        effective > 360 -> 360
        else -> null
    }
}

fun shouldRecoverAutoCap(currentCap: Int, bitrateBps: Long, elapsedSinceCapMs: Long): Boolean {
    if (currentCap <= 0 || elapsedSinceCapMs < 30_000L) return false
    val threshold = when {
        currentCap >= 1440 -> 18_000_000L
        currentCap >= 1080 -> 10_000_000L
        else -> 5_500_000L
    }
    return bitrateBps >= threshold
}

fun stableMediaCacheKey(rawUrl: String): String {
    if (!rawUrl.contains("videoplayback")) return rawUrl
    val rawQuery = runCatching { URI(rawUrl).rawQuery }.getOrNull() ?: return rawUrl
    var id = ""
    var itag = ""
    var lmt = ""
    for (part in rawQuery.split('&')) {
        val eq = part.indexOf('=')
        if (eq <= 0) continue
        when (part.substring(0, eq)) {
            "id" -> id = part.substring(eq + 1)
            "itag" -> itag = part.substring(eq + 1)
            "lmt" -> lmt = part.substring(eq + 1)
        }
    }
    return if (id.isNotBlank() && itag.isNotBlank() && lmt.isNotBlank()) {
        "yt_vp|$id|$itag|$lmt"
    } else {
        rawUrl
    }
}

@OptIn(UnstableApi::class)
@Singleton
class PlaybackManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "PhimAiPlayback"
        private const val PREFS = "phimai_playback"
        private const val PREF_BANDWIDTH_BPS = "bw_bps"
        private const val BANDWIDTH_PERSIST_INTERVAL_MS = 4_000L
        private const val QUALITY_SWITCH_DEBOUNCE_MS = 350L
        private const val MEDIA_CACHE_MAX_BYTES = 150L * 1024 * 1024
        private const val CACHE_FRAGMENT_BYTES = 2L * 1024 * 1024
    }

    private val prefs by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private var lastBandwidthPersistAt = 0L

    private val mediaCache: SimpleCache by lazy {
        val dir = File(context.cacheDir, "phimai_media_cache")
        SimpleCache(
            dir,
            LeastRecentlyUsedCacheEvictor(MEDIA_CACHE_MAX_BYTES),
            StandaloneDatabaseProvider(context)
        )
    }

    private val bandwidthMeter: DefaultBandwidthMeter by lazy {
        val saved = prefs.getLong(PREF_BANDWIDTH_BPS, 0L)
        DefaultBandwidthMeter.Builder(context)
            .setInitialBitrateEstimate(clampInitialBitrateBps(saved))
            .build()
    }

    private val hardwareAv1: Boolean by lazy {
        runCatching {
            MediaCodecUtil.getDecoderInfos(MimeTypes.VIDEO_AV1, false, false)
                .any { it.hardwareAccelerated }
        }.getOrDefault(false)
    }

    private val hardwareVp9: Boolean by lazy {
        runCatching {
            MediaCodecUtil.getDecoderInfos(MimeTypes.VIDEO_VP9, false, false)
                .any { it.hardwareAccelerated }
        }.getOrDefault(true)
    }

    private val trackSelector: DefaultTrackSelector by lazy {
        DefaultTrackSelector(
            context,
            AdaptiveTrackSelection.Factory(
                2_500,
                15_000,
                10_000,
                0.85f
            )
        ).also { applyTier(it, QualityTier.AUTO) }
    }

    private val _activeHeight = MutableStateFlow(0)
    val activeHeight: StateFlow<Int> = _activeHeight.asStateFlow()

    private val _bandwidthMbps = MutableStateFlow(0f)
    val bandwidthMbps: StateFlow<Float> = _bandwidthMbps.asStateFlow()

    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(false)
    val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private fun refreshKeepScreenOn(p: Player) {
        _keepScreenOn.value = shouldKeepScreenOn(
            isPlaying = p.isPlaying,
            playWhenReady = p.playWhenReady,
            playbackState = p.playbackState
        )
    }

    @Volatile
    var isDashActive: Boolean = false
        private set

    private var currentTier: QualityTier = QualityTier.AUTO
    private var autoMaxHeightCap: Int = 0
    private var autoCapSetAtMs: Long = 0L
    private var loadedKey: String? = null
    private var lastSwitchAt: Long = 0L
    private var mediaServiceRequested = false

    private val httpFactory = OkHttpDataSource.Factory(PhimAiHttp.mediaClient)

    private val loadErrorHandlingPolicy = object : DefaultLoadErrorHandlingPolicy(4) {
        override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
            val ex = loadErrorInfo.exception
            if (ex is HttpDataSource.InvalidResponseCodeException &&
                (ex.responseCode == 403 || ex.responseCode == 404 || ex.responseCode == 410)
            ) {
                return C.TIME_UNSET
            }
            return if (loadErrorInfo.errorCount <= 4) {
                ((loadErrorInfo.errorCount - 1) * 500L).coerceAtMost(2_000L)
            } else {
                C.TIME_UNSET
            }
        }
    }

    private fun buildMediaDataSourceFactories(gatewayHost: String?): Pair<DataSource.Factory, DataSource.Factory> {
        val resolvingHttpFactory = ResolvingDataSource.Factory(httpFactory) { dataSpec ->
            val original = dataSpec.uri.toString()
            val rewritten = PhimAiUtils.rewriteGatewayUrl(original, gatewayHost)
            if (rewritten == original) dataSpec else dataSpec.withUri(Uri.parse(rewritten))
        }
        val cachedFactory = CacheDataSource.Factory()
            .setCache(mediaCache)
            .setUpstreamDataSourceFactory(resolvingHttpFactory)
            .setCacheWriteDataSinkFactory(
                CacheDataSink.Factory()
                    .setCache(mediaCache)
                    .setFragmentSize(CACHE_FRAGMENT_BYTES)
            )
            .setCacheKeyFactory { dataSpec ->
                dataSpec.key ?: stableMediaCacheKey(dataSpec.uri.toString())
            }
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        return resolvingHttpFactory to cachedFactory
    }

    val player: ExoPlayer by lazy {
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(httpFactory))
            .setBandwidthMeter(bandwidthMeter)
            .setTrackSelector(trackSelector)
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(15_000, 45_000, 500, 1_500)
                    .setBackBuffer(20_000, true)
                    .setPrioritizeTimeOverSizeThresholds(true)
                    .build()
            )
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            .build()
            .apply {
                playWhenReady = true
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        Log.e(TAG, "Player error ${error.errorCodeName}: ${error.message}", error)
                        _keepScreenOn.value = false
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        if (isPlaying) ensureMediaServiceStarted()
                        refreshKeepScreenOn(this@apply)
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        refreshKeepScreenOn(this@apply)
                    }

                    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                        refreshKeepScreenOn(this@apply)
                    }

                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        if (videoSize.height > 0) _activeHeight.value = videoSize.height
                    }
                })
                addAnalyticsListener(object : AnalyticsListener {
                    override fun onBandwidthEstimate(
                        eventTime: AnalyticsListener.EventTime,
                        totalLoadTimeMs: Int,
                        totalBytesLoaded: Long,
                        bitrateEstimate: Long
                    ) {
                        if (bitrateEstimate <= 0) return
                        _bandwidthMbps.value = bitrateEstimate / 1_000_000f
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastBandwidthPersistAt >= BANDWIDTH_PERSIST_INTERVAL_MS) {
                            lastBandwidthPersistAt = now
                            prefs.edit().putLong(PREF_BANDWIDTH_BPS, bitrateEstimate).apply()
                        }
                        if (isDashActive &&
                            currentTier == QualityTier.AUTO &&
                            autoMaxHeightCap > 0 &&
                            shouldRecoverAutoCap(autoMaxHeightCap, bitrateEstimate, now - autoCapSetAtMs)
                        ) {
                            autoMaxHeightCap = 0
                            autoCapSetAtMs = 0L
                            applyTier(this@PlaybackManager.trackSelector, currentTier, 0)
                            Log.i(TAG, "Recovered DASH auto max height cap after sustained bandwidth")
                        }
                    }
                })
            }
    }

    fun setQualityTier(tier: QualityTier) {
        currentTier = tier
        autoMaxHeightCap = 0
        autoCapSetAtMs = 0L
        applyTier(trackSelector, tier, 0)
    }

    fun stepDownDashQuality(): Boolean {
        if (!isDashActive || currentTier != QualityTier.AUTO) return false
        val nextCap = nextStepDownHeight(_activeHeight.value, autoMaxHeightCap) ?: return false
        autoMaxHeightCap = nextCap
        autoCapSetAtMs = SystemClock.elapsedRealtime()
        applyTier(trackSelector, currentTier, nextCap)
        Log.i(TAG, "Stepping down DASH auto max height to ${nextCap}p after stall")
        return true
    }

    private fun applyTier(
        selector: DefaultTrackSelector,
        tier: QualityTier,
        autoCap: Int = autoMaxHeightCap
    ) {
        val mimes = preferredMimeTypesForTier(tier, hardwareAv1, hardwareVp9)
        val isManualTier = tier != QualityTier.AUTO

        val b = selector.buildUponParameters()
            .setAllowVideoMixedMimeTypeAdaptiveness(true)
            .setAllowVideoNonSeamlessAdaptiveness(true)
            .setExceedVideoConstraintsIfNecessary(true)
            .clearVideoSizeConstraints()
            .clearViewportSizeConstraints()
            .setForceHighestSupportedBitrate(isManualTier)
            .setPreferredVideoMimeTypes(*mimes)

        when (tier) {
            QualityTier.AUTO -> if (autoCap > 0) b.setMaxVideoSize(Int.MAX_VALUE, autoCap)
            QualityTier.UHD_4K -> b.setMaxVideoSize(Int.MAX_VALUE, 2160)
            QualityTier.QHD_2K -> b.setMaxVideoSize(Int.MAX_VALUE, 1440)
            QualityTier.FHD_1080 -> b.setMaxVideoSize(Int.MAX_VALUE, 1080)
            QualityTier.HD_720 -> b.setMaxVideoSize(Int.MAX_VALUE, 720)
            QualityTier.SD_480 -> b.setMaxVideoSize(Int.MAX_VALUE, 480)
            QualityTier.LOW_360 -> b.setMaxVideoSize(Int.MAX_VALUE, 360)
        }
        selector.setParameters(b)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.5f)
        _playbackSpeed.value = clamped
        player.playbackParameters = PlaybackParameters(clamped)
    }

    fun setMetadata(filmId: String, title: String, channelTitle: String, thumbnail: String) {
        val current = _nowPlaying.value
        if (current == null || current.filmId != filmId) {
            _nowPlaying.value = NowPlaying(filmId, title, channelTitle, thumbnail)
            loadedKey = null
            ensureMediaServiceStarted()
        } else {
            _nowPlaying.value = current.copy(title = title, channelTitle = channelTitle, thumbnail = thumbnail)
        }
        reflectMetadataIntoPlayer(filmId, title, channelTitle, thumbnail)
    }

    private fun reflectMetadataIntoPlayer(filmId: String, title: String, channelTitle: String, thumbnail: String) {
        if (!isDashActive || player.playbackState != Player.STATE_READY) return
        if (loadedKey?.startsWith("$filmId|") != true || player.mediaItemCount == 0) return
        runCatching {
            val item = player.getMediaItemAt(0)
            val old = item.mediaMetadata
            val updated = old.buildUpon()
                .setTitle(title.ifBlank { old.title })
                .setArtist(channelTitle.ifBlank { old.artist })
                .setArtworkUri(thumbnail.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: old.artworkUri)
                .build()
            player.replaceMediaItem(0, item.buildUpon().setMediaMetadata(updated).build())
        }
    }

    fun playDash(filmId: String, manifestUrl: String, gatewayHost: String?, startPositionMs: Long = 0L) {
        if (manifestUrl.isBlank()) return
        try {
            val key = "$filmId|$manifestUrl"
            if (key == loadedKey && player.mediaItemCount > 0) {
                player.playWhenReady = true
                return
            }
            if (loadedKey?.startsWith("$filmId|") != true && autoMaxHeightCap != 0) {
                autoMaxHeightCap = 0
                autoCapSetAtMs = 0L
                applyTier(trackSelector, currentTier, 0)
            }
            val (manifestFactory, chunkFactory) = buildMediaDataSourceFactories(gatewayHost)
            val meta = _nowPlaying.value
            val item = MediaItem.Builder()
                .setUri(Uri.parse(manifestUrl))
                .setMimeType(MimeTypes.APPLICATION_MPD)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(meta?.title.orEmpty())
                        .setArtist(meta?.channelTitle.orEmpty())
                        .setArtworkUri(meta?.thumbnail?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
                        .build()
                )
                .build()
            val source = DashMediaSource.Factory(
                DefaultDashChunkSource.Factory(chunkFactory),
                manifestFactory
            )
                .setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
                .createMediaSource(item)

            loadedKey = key
            isDashActive = true
            _activeHeight.value = 0
            lastSwitchAt = SystemClock.elapsedRealtime()
            if (startPositionMs > 3_000L) {
                player.setMediaSource(source, startPositionMs)
            } else {
                player.setMediaSource(source)
            }
            player.prepare()
            player.playWhenReady = true
        } catch (t: Throwable) {
            Log.e(TAG, "playDash($filmId) failed: ${t.message}", t)
            isDashActive = false
        }
    }

    fun playHls(filmId: String, hlsUrl: String, startPositionMs: Long = 0L) {
        if (hlsUrl.isBlank()) return
        try {
            val key = "$filmId|$hlsUrl"
            if (key == loadedKey && player.mediaItemCount > 0) {
                player.playWhenReady = true
                return
            }
            val (manifestFactory, _) = buildMediaDataSourceFactories(null)
            val meta = _nowPlaying.value
            val item = MediaItem.Builder()
                .setUri(Uri.parse(hlsUrl))
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(meta?.title.orEmpty())
                        .setArtist(meta?.channelTitle.orEmpty())
                        .setArtworkUri(meta?.thumbnail?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
                        .build()
                )
                .build()
            val source = HlsMediaSource.Factory(manifestFactory)
                .setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
                .createMediaSource(item)
            loadedKey = key
            isDashActive = true
            lastSwitchAt = SystemClock.elapsedRealtime()
            if (startPositionMs > 3_000L) player.setMediaSource(source, startPositionMs) else player.setMediaSource(source)
            player.prepare()
            player.playWhenReady = true
        } catch (t: Throwable) {
            Log.e(TAG, "playHls($filmId) failed: ${t.message}", t)
        }
    }

    fun playDirect(filmId: String, videoUrl: String, audioUrl: String?, startPositionMs: Long = 0L) {
        if (videoUrl.isBlank()) return
        try {
            val key = "$filmId|$videoUrl"
            if (key == loadedKey && player.mediaItemCount > 0) {
                player.playWhenReady = true
                return
            }
            val now = SystemClock.elapsedRealtime()
            val isSameVideo = loadedKey?.startsWith("$filmId|") == true
            if (isSameVideo && now - lastSwitchAt < QUALITY_SWITCH_DEBOUNCE_MS) return

            val currentPos = if (isSameVideo && player.currentPosition > 0L) player.currentPosition else startPositionMs
            val dur = runCatching { player.duration }.getOrDefault(0L)
            val resumePos = if (currentPos > 0L && dur > 0L) {
                currentPos.coerceAtMost((dur - 5_000L).coerceAtLeast(0L))
            } else currentPos

            val (_, chunkFactory) = buildMediaDataSourceFactories(null)
            val progressiveFactory = ProgressiveMediaSource.Factory(chunkFactory)
                .setContinueLoadingCheckIntervalBytes(256 * 1024)
                .setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)

            val meta = _nowPlaying.value
            val mediaMetadata = MediaMetadata.Builder()
                .setTitle(meta?.title.orEmpty())
                .setArtist(meta?.channelTitle.orEmpty())
                .setArtworkUri(meta?.thumbnail?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
                .build()
            val videoItem = MediaItem.Builder()
                .setUri(Uri.parse(videoUrl))
                .setMediaMetadata(mediaMetadata)
                .build()
            val videoSource = progressiveFactory.createMediaSource(videoItem)
            val source = if (!audioUrl.isNullOrBlank()) {
                val audioSource = progressiveFactory
                    .createMediaSource(MediaItem.fromUri(Uri.parse(audioUrl)))
                MergingMediaSource(videoSource, audioSource)
            } else {
                videoSource
            }

            loadedKey = key
            isDashActive = false
            lastSwitchAt = now
            if (resumePos > 0L) player.setMediaSource(source, resumePos) else player.setMediaSource(source)
            player.prepare()
            player.playWhenReady = true
        } catch (t: Throwable) {
            Log.e(TAG, "playDirect($filmId) failed: ${t.message}", t)
        }
    }

    fun isLoadedFor(url: String): Boolean =
        loadedKey?.endsWith("|$url") == true && player.mediaItemCount > 0

    fun togglePlayPause() {
        if (player.isPlaying) player.pause() else player.play()
    }

    fun pause() = player.pause()

    fun stopAndClear() {
        runCatching {
            player.stop()
            player.clearMediaItems()
        }
        loadedKey = null
        isDashActive = false
        autoMaxHeightCap = 0
        autoCapSetAtMs = 0L
        _activeHeight.value = 0
        lastSwitchAt = 0L
        mediaServiceRequested = false
        _keepScreenOn.value = false
        _nowPlaying.value = null
    }

    private fun ensureMediaServiceStarted() {
        if (mediaServiceRequested) return
        mediaServiceRequested = true
        try {
            ContextCompat.startForegroundService(context, Intent(context, PlaybackService::class.java))
        } catch (_: Throwable) {
            mediaServiceRequested = false
        }
    }
}

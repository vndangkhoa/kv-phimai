package com.phimai.android

import androidx.media3.common.MimeTypes
import com.phimai.android.data.model.QualityTier
import com.phimai.android.player.clampInitialBitrateBps
import com.phimai.android.player.nextStepDownHeight
import com.phimai.android.player.preferredMimeTypesForTier
import com.phimai.android.player.stableMediaCacheKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackOptimizationTest {

    @Test
    fun stableMediaCacheKeyNormalizesVideoplaybackAcrossEphemeralParams() {
        val urlA = "https://phimai.khoavo.myds.me/api/invidious/companion/videoplayback?expire=111&id=o-ABC123&itag=137&lmt=999888&sig=AAA&pot=PPP&host=rr1---sn.googlevideo.com"
        val urlB = "https://phimai.khoavo.myds.me/api/invidious/companion/videoplayback?expire=222&id=o-ABC123&itag=137&lmt=999888&sig=BBB&pot=QQQ&host=rr3---sn.googlevideo.com"
        val urlDiffItag = "https://phimai.khoavo.myds.me/api/invidious/companion/videoplayback?expire=222&id=o-ABC123&itag=136&lmt=999888&sig=BBB&pot=QQQ"

        val keyA = stableMediaCacheKey(urlA)
        val keyB = stableMediaCacheKey(urlB)
        assertEquals("yt_vp|o-ABC123|137|999888", keyA)
        assertEquals(keyA, keyB)
        assertNotEquals(keyA, stableMediaCacheKey(urlDiffItag))
    }

    @Test
    fun stableMediaCacheKeyLeavesManifestsAndLatestVersionUntouched() {
        val mpd = "https://phimai.khoavo.myds.me/api/invidious/api/manifest/dash/id/nAvKqT6xJ0A?local=true"
        val latest = "https://phimai.khoavo.myds.me/api/invidious/latest_version?id=nAvKqT6xJ0A&itag=18&local=true"
        assertEquals(mpd, stableMediaCacheKey(mpd))
        assertEquals(latest, stableMediaCacheKey(latest))
    }

    @Test
    fun preferredMimeTypesForTierPrioritizesH264OnAutoEvenWithHardwareAv1() {
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_VP9, MimeTypes.VIDEO_AV1),
            preferredMimeTypesForTier(QualityTier.AUTO, hardwareAv1 = true)
        )
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_VP9),
            preferredMimeTypesForTier(QualityTier.AUTO, hardwareAv1 = false)
        )
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_AV1, MimeTypes.VIDEO_VP9, MimeTypes.VIDEO_H264),
            preferredMimeTypesForTier(QualityTier.UHD_4K, hardwareAv1 = true)
        )
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_VP9, MimeTypes.VIDEO_H264),
            preferredMimeTypesForTier(QualityTier.QHD_2K, hardwareAv1 = false)
        )
        for (tier in listOf(QualityTier.FHD_1080, QualityTier.HD_720, QualityTier.SD_480, QualityTier.LOW_360)) {
            assertArrayEquals(
                arrayOf(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_VP9),
                preferredMimeTypesForTier(tier, hardwareAv1 = true)
            )
        }
    }

    @Test
    fun nextStepDownHeightStepsDownProgressivelyAndStopsAt360p() {
        assertEquals(720, nextStepDownHeight(activeHeight = 1080, currentCap = 0))
        assertEquals(720, nextStepDownHeight(activeHeight = 0, currentCap = 0))
        assertEquals(480, nextStepDownHeight(activeHeight = 720, currentCap = 720))
        assertEquals(360, nextStepDownHeight(activeHeight = 480, currentCap = 480))
        assertNull(nextStepDownHeight(activeHeight = 360, currentCap = 360))
    }

    @Test
    fun clampInitialBitrateBpsAvoidsCold1080pOvershoot() {
        assertEquals(1_800_000L, clampInitialBitrateBps(0L))
        assertEquals(1_800_000L, clampInitialBitrateBps(400_000L))
        assertEquals(700_000L, clampInitialBitrateBps(600_000L))
        assertEquals(1_500_000L, clampInitialBitrateBps(1_500_000L))
        assertEquals(2_500_000L, clampInitialBitrateBps(80_000_000L))
    }
}

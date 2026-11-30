package com.phimai.android

import androidx.media3.common.MimeTypes
import com.phimai.android.data.model.QualityTier
import com.phimai.android.player.clampInitialBitrateBps
import com.phimai.android.player.nextStepDownHeight
import com.phimai.android.player.preferredMimeTypesForTier
import com.phimai.android.player.shouldRecoverAutoCap
import com.phimai.android.player.stableMediaCacheKey
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    fun preferredMimeTypesForTierUnlocksMaxResolutionForHardwareDecoders() {
        // Hardware AV1 + VP9: high tiers remain uncapped by codec so 4K/2K/1080p all compete cleanly
        for (tier in listOf(QualityTier.AUTO, QualityTier.UHD_4K, QualityTier.QHD_2K, QualityTier.FHD_1080)) {
            assertArrayEquals(
                emptyArray<String>(),
                preferredMimeTypesForTier(tier, hardwareAv1 = true, hardwareVp9 = true)
            )
        }
        // Hardware VP9 only (no hardware AV1): AUTO/4K/2K prefer VP9 -> H264 (enabling 2K/4K without software AV1)
        for (tier in listOf(QualityTier.AUTO, QualityTier.UHD_4K, QualityTier.QHD_2K)) {
            assertArrayEquals(
                arrayOf(MimeTypes.VIDEO_VP9, MimeTypes.VIDEO_H264),
                preferredMimeTypesForTier(tier, hardwareAv1 = false, hardwareVp9 = true)
            )
        }
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_H264, MimeTypes.VIDEO_VP9),
            preferredMimeTypesForTier(QualityTier.FHD_1080, hardwareAv1 = false, hardwareVp9 = true)
        )
        // H264-only hardware: avoid software VP9/AV1
        assertArrayEquals(
            arrayOf(MimeTypes.VIDEO_H264),
            preferredMimeTypesForTier(QualityTier.AUTO, hardwareAv1 = false, hardwareVp9 = false)
        )
    }

    @Test
    fun nextStepDownHeightStepsDownThrough4kAnd2kBefore720p() {
        assertEquals(1440, nextStepDownHeight(activeHeight = 2160, currentCap = 0))
        assertEquals(1080, nextStepDownHeight(activeHeight = 1440, currentCap = 1440))
        assertEquals(720, nextStepDownHeight(activeHeight = 1080, currentCap = 0))
        assertEquals(720, nextStepDownHeight(activeHeight = 0, currentCap = 0))
        assertEquals(480, nextStepDownHeight(activeHeight = 720, currentCap = 720))
        assertEquals(360, nextStepDownHeight(activeHeight = 480, currentCap = 480))
        assertNull(nextStepDownHeight(activeHeight = 360, currentCap = 360))
    }

    @Test
    fun clampInitialBitrateBpsStartsHighEnoughForFullHdAndAllows60Mbps() {
        assertEquals(8_000_000L, clampInitialBitrateBps(0L))
        assertEquals(8_000_000L, clampInitialBitrateBps(400_000L))
        assertEquals(1_500_000L, clampInitialBitrateBps(600_000L))
        assertEquals(12_000_000L, clampInitialBitrateBps(12_000_000L))
        assertEquals(60_000_000L, clampInitialBitrateBps(80_000_000L))
    }

    @Test
    fun shouldRecoverAutoCapReleasesCapAfterSustainedHighBandwidth() {
        assertFalse(shouldRecoverAutoCap(currentCap = 0, bitrateBps = 20_000_000L, elapsedSinceCapMs = 60_000L))
        assertFalse(shouldRecoverAutoCap(currentCap = 720, bitrateBps = 10_000_000L, elapsedSinceCapMs = 15_000L))
        assertFalse(shouldRecoverAutoCap(currentCap = 720, bitrateBps = 4_000_000L, elapsedSinceCapMs = 45_000L))
        assertTrue(shouldRecoverAutoCap(currentCap = 720, bitrateBps = 6_000_000L, elapsedSinceCapMs = 35_000L))
        assertFalse(shouldRecoverAutoCap(currentCap = 1080, bitrateBps = 8_000_000L, elapsedSinceCapMs = 40_000L))
        assertTrue(shouldRecoverAutoCap(currentCap = 1080, bitrateBps = 11_000_000L, elapsedSinceCapMs = 40_000L))
        assertTrue(shouldRecoverAutoCap(currentCap = 1440, bitrateBps = 19_000_000L, elapsedSinceCapMs = 40_000L))
    }
}

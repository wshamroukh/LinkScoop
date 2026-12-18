package com.junkfood.seal.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransferProgressTest {
    @Test
    fun nativeProgressReportsEstimatedSizeAndSpeedEvenWithoutAnEta() {
        val transfer =
            TransferProgress().withOutput("[download]  37.5% of ~ 8.00MiB at 896.00KiB/s")

        assertEquals(0.375f, transfer.fraction)
        assertEquals("~8.00MiB", transfer.totalSize)
        assertEquals("896.00KiB/s", transfer.speed)
    }

    @Test
    fun aria2ReportsDownloadedBytesTotalAndSpeed() {
        val transfer =
            TransferProgress().withOutput("[#ad370f 4.0MiB/10MiB(40%) CN:8 DL:1.2MiB ETA:5s]")

        assertEquals(0.4f, transfer.fraction)
        assertEquals("4.0MiB", transfer.downloadedSize)
        assertEquals("10MiB", transfer.totalSize)
        assertEquals("1.2MiB/s", transfer.speed)
    }

    @Test
    fun switchingFromVideoToAudioDoesNotReusePreviousFileMetrics() {
        val transfer =
            TransferProgress()
                .withOutput("[download] Destination: /download/My clip video.mp4")
                .withOutput("[download] 55.0% of 10.00MiB at 2.00MiB/s ETA 00:02")
                .withOutput("[download] Destination: /download/My clip audio.m4a")

        assertEquals("My clip audio.m4a", transfer.fileName)
        assertNull(transfer.totalSize)
        assertNull(transfer.speed)
        assertNull(transfer.fraction)
    }

    @Test
    fun finishedOrPostprocessingOutputDoesNotDisplayAStaleTransferSpeed() {
        val transfer = TransferProgress().withOutput("[download] 75.0% of 10MiB at 1MiB/s")

        val finished = transfer.withOutput("[download] 100% of 10MiB in 00:08 at 1.25MiB/s")
        val merging = transfer.withOutput("[Merger] Merging formats into \"My clip.mp4\"")

        assertEquals(1f, finished.fraction)
        assertEquals("10MiB", finished.totalSize)
        assertNull(finished.speed)
        assertNull(merging.speed)
    }
}

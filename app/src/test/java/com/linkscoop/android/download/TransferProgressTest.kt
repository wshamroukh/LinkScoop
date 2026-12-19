package com.linkscoop.android.download

import com.linkscoop.android.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferProgressTest {
    @Test
    fun preparingRemainsVisibleUntilTheTransferStarts() {
        val preparing =
            Task.DownloadState.Running(taskId = "clip")
                .withProgress(-1f, "[youtube] clip: Downloading webpage")

        assertEquals(R.string.status_preparing_download, preparing.statusLabel)
        assertTrue(preparing.progress < 0f)

        val started = preparing.withProgress(-1f, "[download] Destination: /download/clip.mp4")
        assertEquals(R.string.status_downloading, started.statusLabel)
        assertEquals("clip.mp4", started.transfer.fileName)
    }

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
        assertEquals(ProcessingStage.Finalizing, finished.stage)
        assertEquals(ProcessingStage.Merging, merging.stage)
        assertNull(transfer.withOutput("[download] 100.0% of 10MiB at 1MiB/s ETA 00:00").stage)
        val next =
            merging
                .withOutput("[download] Destination: /download/next.m4a")
                .withOutput("[download] 25.0% of 4MiB at 2MiB/s ETA 00:02")
        assertNull(next.stage)
        assertEquals(0.25f, next.fraction)
        assertEquals("2MiB/s", next.speed)
    }

    @Test
    fun postProcessorChangesUpdateTheStageWithoutInventingProgress() {
        var running =
            Task.DownloadState.Running(taskId = "clip")
                .withProgress(100f, "[download] 100% of 10MiB in 00:08 at 1.25MiB/s")
        val operations =
            listOf(
                "[ExtractAudio] Destination: /download/clip.mp3" to ProcessingStage.ExtractingAudio,
                "[VideoConvertor] Converting video to mp4" to ProcessingStage.Converting,
                "[Metadata] Adding metadata to \"clip.mp4\"" to ProcessingStage.WritingMetadata,
                "[EmbedThumbnail] Adding thumbnail to \"clip.mp4\"" to
                    ProcessingStage.EmbeddingCoverArt,
                "[SplitChapters] Splitting video by chapters" to ProcessingStage.SplittingChapters,
                "[MoveFiles] Moving file \"clip.mp4\" to \"/download/clip.mp4\"" to
                    ProcessingStage.Saving,
            )
        for ((output, stage) in operations) {
            running = running.withProgress(100f, output)
            assertEquals(stage, running.transfer.stage)
            assertTrue(running.progress < 0f)
        }
        assertEquals(
            ProcessingStage.Saving,
            running.withProgress(100f, "Deleting original file clip.webm").transfer.stage,
        )
    }
}

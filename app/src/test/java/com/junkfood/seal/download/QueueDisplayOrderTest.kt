package com.junkfood.seal.download

import com.junkfood.seal.download.Task.DownloadState.Completed
import com.junkfood.seal.download.Task.DownloadState.Error
import com.junkfood.seal.download.Task.DownloadState.Idle
import com.junkfood.seal.download.Task.DownloadState.Running
import com.junkfood.seal.download.Task.RestartableAction.Download
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueDisplayOrderTest {
    @Test
    fun completedDownloadsAppearFirstInReverseCompletionOrder() {
        val older = Completed("older.m4a", completedAt = 10L)
        val latest = Completed("latest.mp4", completedAt = 20L)
        val running = Running(taskId = "running")
        val failed = Error(action = Download)
        val queue = listOf(Idle, older, running, latest, failed)

        assertEquals(
            listOf(latest, older, running, Idle, failed),
            queue.sortedWith(queueDisplayOrder),
        )
    }
}

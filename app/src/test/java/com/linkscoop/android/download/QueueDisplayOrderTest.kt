package com.linkscoop.android.download

import com.linkscoop.android.download.Task.DownloadState.Completed
import com.linkscoop.android.download.Task.DownloadState.Error
import com.linkscoop.android.download.Task.DownloadState.Idle
import com.linkscoop.android.download.Task.DownloadState.Running
import com.linkscoop.android.download.Task.RestartableAction.Download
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

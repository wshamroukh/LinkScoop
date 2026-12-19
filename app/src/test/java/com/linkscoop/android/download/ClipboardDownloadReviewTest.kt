package com.linkscoop.android.download

import com.linkscoop.android.ui.page.downloadv2.configure.DownloadDialogViewModel
import com.linkscoop.android.util.DownloadUtil
import org.junit.Assert.assertEquals
import org.junit.Test

class ClipboardDownloadReviewTest {
    @Test
    fun confirmingACopiedLinkQueuesTheSelectedMediaTypeAndClosesReview() {
        val queued = mutableListOf<Task>()
        val downloader =
            object : DownloaderV2 by FakeDownloaderV2 {
                override fun enqueue(task: Task) {
                    queued += task
                }
            }
        val review = DownloadDialogViewModel(downloader)
        val url = "https://vm.tiktok.com/Example/"

        listOf(true, false).forEachIndexed { index, audio ->
            review.offerClipboardDownload(index.toLong() + 1, url)

            assertEquals(index, queued.size)
            assertEquals(DownloadDialogViewModel.SheetValue.Expanded, review.sheetValueFlow.value)
            val sheet = review.sheetStateFlow.value as DownloadDialogViewModel.SheetState.Configure
            assertEquals(listOf(url), sheet.urlList)

            review.postAction(
                DownloadDialogViewModel.Action.DownloadWithPreset(
                    urlList = sheet.urlList,
                    preferences = DownloadUtil.DownloadPreferences.EMPTY.copy(extractAudio = audio),
                )
            )
            assertEquals(index + 1, queued.size)
            assertEquals(url, queued.last().url)
            assertEquals(audio, queued.last().preferences.extractAudio)
            assertEquals(DownloadDialogViewModel.SheetValue.Hidden, review.sheetValueFlow.value)
        }
    }

    @Test
    fun leavingLinkScoopClearsAnOldClipboardReviewButKeepsAnExplicitReview() {
        val review = DownloadDialogViewModel(FakeDownloaderV2)
        val url = "https://vm.tiktok.com/Example/"
        review.offerClipboardDownload(1L, url)

        review.dismissClipboardReview()
        review.offerClipboardDownload(2L, "A plain text note")

        assertEquals(DownloadDialogViewModel.SheetValue.Hidden, review.sheetValueFlow.value)

        review.postAction(DownloadDialogViewModel.Action.ShowSheet(listOf(url)))
        review.dismissClipboardReview()

        assertEquals(DownloadDialogViewModel.SheetValue.Expanded, review.sheetValueFlow.value)
    }
}

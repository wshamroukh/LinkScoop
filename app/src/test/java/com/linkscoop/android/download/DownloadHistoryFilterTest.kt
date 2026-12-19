package com.linkscoop.android.download

import com.linkscoop.android.database.objects.DownloadedVideoInfo
import com.linkscoop.android.ui.page.videolist.VideoListViewModel.VideoListViewState
import com.linkscoop.android.ui.page.videolist.filterHistory
import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadHistoryFilterTest {
    @Test
    fun filteredHistoryContainsOnlyMatchingRowsInTheirOriginalOrder() {
        val history =
            (1..1_000).map { id ->
                val ext = if (id % 4 == 0) "m4a" else "mp4"
                DownloadedVideoInfo()
                    .copy(
                        id = id,
                        videoPath = "/downloads/$id.$ext",
                        extractor = if (id % 8 == 0) "YouTube" else "TikTok",
                    )
            }
        val filters = linkedSetOf("TikTok", "YouTube")

        assertEquals(
            (8..1_000 step 8).toList(),
            history
                .filterHistory(
                    VideoListViewState(audioFilter = true, activeFilterIndex = 1),
                    filters,
                )
                .map { it.id },
        )
        assertEquals(
            emptyList<DownloadedVideoInfo>(),
            history.filterHistory(
                VideoListViewState(videoFilter = true, activeFilterIndex = 1),
                filters,
            ),
        )
    }
}

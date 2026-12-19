package com.linkscoop.android.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardDownloadPromptTest {
    @Test
    fun extractsMediaLinksFromSharedTextAndDirectUrls() {
        val prompt = ClipboardDownloadPrompt()
        val tiktok = "https://vm.tiktok.com/Example/"
        val youtube = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=Playlist"
        val audio = "https://media.example.org/episode.mp3?download=1"

        assertEquals(tiktok, prompt.newLink(1L, "Watch this: $tiktok"))
        assertEquals(youtube, prompt.newLink(2L, youtube))
        assertEquals(audio, prompt.newLink(3L, audio))
        assertNull(prompt.newLink(4L, "Just a note, not a link"))
        assertNull(prompt.newLink(5L, "file:///storage/episode.mp3"))
        assertEquals("https://vimeo.com/123456", prompt.newLink(6L, "https://vimeo.com/123456"))
        assertEquals(
            "https://soundcloud.com/artist/track-title",
            prompt.newLink(7L, "https://soundcloud.com/artist/track-title"),
        )
    }

    @Test
    fun autoPromptRejectsAdsUnrelatedPagesAndMultipleLineClips() {
        val prompt = ClipboardDownloadPrompt()
        val whatsapp = "https://wa.me/message/M43BJYA55RTVM1"
        val video = "https://youtu.be/dQw4w9WgXcQ"
        val ignoredClips =
            listOf(
                "BLACK FRIDAY\n\nللاشتراك عبر واتساب:\n$whatsapp\n\nMAVEN TV",
                whatsapp,
                "https://example.org/about",
                "https://www.youtube.com/about",
                "https://www.tiktok.com/@account",
                "https://youtube.com.example.org/watch?v=dQw4w9WgXcQ",
                "https://youtube.com@example.org/watch?v=dQw4w9WgXcQ",
                "Watch this:\n$video",
                "$video $whatsapp",
            )

        ignoredClips.forEachIndexed { index, text ->
            assertNull(text, prompt.newLink(index.toLong(), text))
        }
    }

    @Test
    fun skipsAnUnchangedClipButAllowsAnExplicitRecopy() {
        val prompt = ClipboardDownloadPrompt()
        val url = "https://youtu.be/dQw4w9WgXcQ"

        assertEquals(url, prompt.newLink(1L, url))
        assertNull(prompt.newLink(1L, url))
        assertEquals(url, prompt.newLink(2L, url))
    }

    @Test
    fun latestTextWinsEvenWhenTheTimestampIsReused() {
        val prompt = ClipboardDownloadPrompt()
        val url = "https://youtu.be/dQw4w9WgXcQ"

        assertEquals(url, prompt.newLink(1L, url))
        assertNull(prompt.newLink(1L, "A plain text note"))
        assertEquals(url, prompt.newLink(1L, url))
    }

    @Test
    fun fallsBackToComparingTheLinkWhenTimestampsAreUnavailable() {
        val prompt = ClipboardDownloadPrompt()
        val url = "https://youtu.be/dQw4w9WgXcQ"

        assertEquals(url, prompt.newLink(null, url))
        assertNull(prompt.newLink(null, url))
        assertNull(prompt.newLink(null, "No link"))
        assertEquals(url, prompt.newLink(null, url))
    }
}

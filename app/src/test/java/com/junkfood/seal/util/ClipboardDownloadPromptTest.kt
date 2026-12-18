package com.junkfood.seal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClipboardDownloadPromptTest {
    @Test
    fun extractsMediaLinksFromSharedTextAndDirectUrls() {
        val prompt = ClipboardDownloadPrompt()
        val tiktok = "https://vm.tiktok.com/Example/"
        val youtube = "https://www.youtube.com/watch?v=Example&list=Playlist"
        val audio = "https://media.example.org/episode.mp3?download=1"

        assertEquals(tiktok, prompt.newLink(1L) { "Watch this: $tiktok\nShared via TikTok" })
        assertEquals(youtube, prompt.newLink(2L) { youtube })
        assertEquals(audio, prompt.newLink(3L) { audio })
        assertNull(prompt.newLink(4L) { "Just a note, not a link" })
        assertNull(prompt.newLink(5L) { "file:///storage/episode.mp3" })
    }

    @Test
    fun doesNotReadAnUnchangedClipButAllowsAnExplicitRecopy() {
        val prompt = ClipboardDownloadPrompt()
        val url = "https://youtu.be/Example"

        assertEquals(url, prompt.newLink(1L) { url })
        assertNull(prompt.newLink(1L) { error("Unchanged clipboard should not be read again") })
        assertEquals(url, prompt.newLink(2L) { url })
    }

    @Test
    fun fallsBackToComparingTheLinkWhenTimestampsAreUnavailable() {
        val prompt = ClipboardDownloadPrompt()
        val url = "https://youtu.be/Example"

        assertEquals(url, prompt.newLink(null) { url })
        assertNull(prompt.newLink(null) { url })
        assertNull(prompt.newLink(null) { "No link" })
        assertEquals(url, prompt.newLink(null) { url })
    }
}

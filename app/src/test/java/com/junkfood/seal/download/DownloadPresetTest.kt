package com.junkfood.seal.download

import com.junkfood.seal.util.DownloadUtil.DownloadPreferences
import com.junkfood.seal.util.DownloadUtil.audioMetadataOptions
import com.junkfood.seal.util.DownloadUtil.toMediaFormatSorter
import com.junkfood.seal.util.FORMAT_COMPATIBILITY
import com.junkfood.seal.util.LOW
import com.junkfood.seal.util.OPUS
import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadPresetTest {
    @Test
    fun audioTagsDoNotRequireCoverArt() {
        val preferences = DownloadPreferences.EMPTY.copy(embedMetadata = true)

        assertEquals(listOf("--embed-metadata"), preferences.audioMetadataOptions())
        assertEquals(
            listOf("--embed-thumbnail", "--convert-thumbnails", "jpg"),
            preferences.copy(embedMetadata = false, embedAudioArtwork = true).audioMetadataOptions(),
        )
    }

    @Test
    fun eachMediaTypeAppliesOnlyItsOwnPreset() {
        val preferences =
            DownloadPreferences.EMPTY.copy(
                useCustomAudioPreset = true,
                audioFormat = OPUS,
                audioQuality = LOW,
                videoFormat = FORMAT_COMPATIBILITY,
                videoResolution = 4,
            )

        assertEquals(
            "acodec:opus,abr~64",
            preferences.copy(extractAudio = true).toMediaFormatSorter(),
        )
        assertEquals("proto,vcodec:h264,ext,res:720", preferences.toMediaFormatSorter())
    }
}

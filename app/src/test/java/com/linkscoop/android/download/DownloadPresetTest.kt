package com.linkscoop.android.download

import com.linkscoop.android.util.DownloadUtil.DownloadPreferences
import com.linkscoop.android.util.DownloadUtil.audioMetadataOptions
import com.linkscoop.android.util.DownloadUtil.toMediaFormatSorter
import com.linkscoop.android.util.FORMAT_COMPATIBILITY
import com.linkscoop.android.util.LOW
import com.linkscoop.android.util.OPUS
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

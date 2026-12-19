package com.linkscoop.android.download

import com.linkscoop.android.util.readDownloadOutputs
import java.io.IOException
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadOutputTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun readsFinalConvertedPathInsteadOfGuessingFromTitle() {
        val finalFile = temp.newFile("escaped \"name\"\nconverted.mp3").apply { writeText("audio") }
        val report = temp.newFile()
        report.writeText("""{"filepath":${JsonPrimitive(finalFile.path)}}""")

        assertEquals(listOf(finalFile), report.readDownloadOutputs(false, "Missing output"))
    }

    @Test
    fun includesReportedChapterOutputsWithoutDuplicates() {
        val main = temp.newFile("audio.m4a").apply { writeText("main") }
        val chapter = temp.newFile("01 - Intro.m4a").apply { writeText("chapter") }
        val report = temp.newFile()
        val record =
            """
            {"filepath":${JsonPrimitive(main.path)},"chapters":[{"filepath":${JsonPrimitive(chapter.path)},"title":"Intro"}]}
            """
                .trimIndent()
        report.writeText("$record\n$record\n")

        assertEquals(listOf(main, chapter), report.readDownloadOutputs(true, "Missing output"))
    }

    @Test
    fun rejectsAnEmptyReportOrAnUnusableFile() {
        val report = temp.newFile()
        val emptyMedia = temp.newFile("empty.mp3")
        val missingMedia = temp.root.resolve("missing.mp3")
        for (record in
            listOf(
                "",
                """{"filepath":${JsonPrimitive(emptyMedia.path)}}""",
                """{"filepath":${JsonPrimitive(missingMedia.path)}}""",
            )) {
            report.writeText(record)
            val error =
                assertThrows(IOException::class.java) {
                    report.readDownloadOutputs(false, "Missing output")
                }
            assertEquals("Missing output", error.message)
        }
    }
}

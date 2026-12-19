package com.linkscoop.android.util

import java.io.File
import java.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal const val DOWNLOAD_OUTPUT_TEMPLATE = "after_move:%(.{filepath,chapters})j"

private val outputJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class DownloadOutput(
    val filepath: String? = null,
    val chapters: List<Chapter>? = null,
) {
    @Serializable data class Chapter(val filepath: String? = null)
}

internal fun File.readDownloadOutputs(
    includeChapters: Boolean,
    missingOutputMessage: String,
): List<File> = useLines { lines ->
    lines
        .filter(String::isNotBlank)
        .flatMap { line ->
            val output = outputJson.decodeFromString<DownloadOutput>(line)
            sequenceOf(output.filepath) +
                if (includeChapters) output.chapters.orEmpty().asSequence().map { it.filepath }
                else emptySequence()
        }
        .filterNotNull()
        .map { File(it).absoluteFile.normalize() }
        .distinct()
        .toList()
        .also { files ->
            if (files.isEmpty() || files.any { !it.isFile || it.length() == 0L }) {
                throw IOException(missingOutputMessage)
            }
        }
}

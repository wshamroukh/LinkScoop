package com.linkscoop.android.download

import androidx.annotation.StringRes
import com.linkscoop.android.R
import java.io.File

data class TransferProgress(
    val fileName: String? = null,
    val fraction: Float? = null,
    val downloadedSize: String? = null,
    val totalSize: String? = null,
    val speed: String? = null,
    val stage: ProcessingStage? = null,
)

enum class ProcessingStage(@StringRes val label: Int) {
    Finalizing(R.string.status_finalizing),
    ExtractingAudio(R.string.status_extracting_audio),
    Converting(R.string.status_converting),
    Merging(R.string.status_merging),
    WritingMetadata(R.string.status_writing_metadata),
    EmbeddingCoverArt(R.string.status_embedding_cover_art),
    SplittingChapters(R.string.status_splitting_chapters),
    Saving(R.string.status_saving),
}

private const val DESTINATION = "[download] Destination:"
private const val SIZE = """\d+(?:\.\d+)?\s*(?:[KMGTPE]i?B|B)"""
private val NativeProgress = Regex("""^\[download]\s+(\d+(?:\.\d+)?)%""")
private val NativeTransferFinished =
    Regex("""^\[download]\s+100(?:\.0+)?%\s+(?:of\s+.+\s+)?in\s+\d+:""")
private val NativeSize = Regex("""\bof\s+(~\s*)?($SIZE)(?=\s|$)""")
private val NativeSpeed = Regex("""\bat\s+($SIZE/s)(?=\s|$)""")
private val Aria2Progress = Regex("""\[#\w+\s+($SIZE)/($SIZE)\((\d+(?:\.\d+)?)%\)""")
private val Aria2Speed = Regex("""\bDL:($SIZE)(?=\s|])""")
private val PostProcessor =
    Regex(
        """^\[(Merger|ExtractAudio|VideoRemuxer|VideoConvertor|Fixup\w*|Metadata|EmbedThumbnail|SplitChapters|MoveFiles)]"""
    )

internal fun TransferProgress.withOutput(line: String): TransferProgress {
    val output = line.trim()
    if (output.startsWith(DESTINATION)) {
        val name = File(output.removePrefix(DESTINATION).trim()).name
        if (name.isNotEmpty()) return TransferProgress(fileName = name)
    }

    Aria2Progress.find(output)?.let { match ->
        val (downloaded, total, percent) = match.destructured
        val progress = percent.toFraction()
        return copy(
            fraction = progress,
            downloadedSize = downloaded,
            totalSize = total,
            stage = ProcessingStage.Finalizing.takeIf { progress == 1f },
            speed =
                Aria2Speed.find(output)
                    ?.groupValues
                    ?.get(1)
                    ?.takeIf { progress < 1f }
                    ?.let { "$it/s" },
        )
    }

    NativeProgress.find(output)?.let { match ->
        val progress = match.groupValues[1].toFraction()
        val size =
            NativeSize.find(output)?.let {
                val (estimate, total) = it.destructured
                if (estimate.isEmpty()) total else "~$total"
            }
        return copy(
            fraction = progress,
            downloadedSize = null,
            totalSize = size ?: totalSize,
            stage =
                ProcessingStage.Finalizing.takeIf {
                    NativeTransferFinished.containsMatchIn(output)
                },
            speed = NativeSpeed.find(output)?.groupValues?.get(1)?.takeIf { progress < 1f },
        )
    }

    val processor = PostProcessor.find(output)?.groupValues?.get(1) ?: return this
    val stage =
        when (processor) {
            "ExtractAudio" -> ProcessingStage.ExtractingAudio
            "VideoRemuxer",
            "VideoConvertor" -> ProcessingStage.Converting
            "Merger" -> ProcessingStage.Merging
            "Metadata" -> ProcessingStage.WritingMetadata
            "EmbedThumbnail" -> ProcessingStage.EmbeddingCoverArt
            "SplitChapters" -> ProcessingStage.SplittingChapters
            "MoveFiles" -> ProcessingStage.Saving
            else -> ProcessingStage.Finalizing
        }
    return copy(speed = null, stage = stage)
}

private fun String.toFraction(): Float = (toFloat() / 100f).coerceIn(0f, 1f)

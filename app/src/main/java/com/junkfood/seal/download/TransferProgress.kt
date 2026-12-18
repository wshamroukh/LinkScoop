package com.junkfood.seal.download

import java.io.File

data class TransferProgress(
    val fileName: String? = null,
    val fraction: Float? = null,
    val downloadedSize: String? = null,
    val totalSize: String? = null,
    val speed: String? = null,
)

private const val DESTINATION = "[download] Destination:"
private const val SIZE = """\d+(?:\.\d+)?\s*(?:[KMGTPE]i?B|B)"""
private val NativeProgress = Regex("""^\[download]\s+(\d+(?:\.\d+)?)%""")
private val NativeSize = Regex("""\bof\s+(~\s*)?($SIZE)(?=\s|$)""")
private val NativeSpeed = Regex("""\bat\s+($SIZE/s)(?=\s|$)""")
private val Aria2Progress = Regex("""\[#\w+\s+($SIZE)/($SIZE)\((\d+(?:\.\d+)?)%\)""")
private val Aria2Speed = Regex("""\bDL:($SIZE)(?=\s|])""")
private val PostProcessor =
    Regex(
        """^\[(?:Merger|ExtractAudio|VideoRemuxer|VideoConvertor|Fixup\w*|Metadata|SplitChapters|MoveFiles)]"""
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
            speed = NativeSpeed.find(output)?.groupValues?.get(1)?.takeIf { progress < 1f },
        )
    }

    return if (speed != null && PostProcessor.containsMatchIn(output)) copy(speed = null) else this
}

private fun String.toFraction(): Float = (toFloat() / 100f).coerceIn(0f, 1f)

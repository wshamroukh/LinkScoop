package com.linkscoop.android.util

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

private val lineBreak = Regex("\\R")
private val mediaExtension =
    Regex(
        "\\.(?:aac|flac|m4a|m4v|mkv|mov|mp3|mp4|ogg|ogv|oga|opus|wav|webm|m3u8|mpd)$",
        RegexOption.IGNORE_CASE,
    )
private val youtubeVideoId = Regex("[A-Za-z0-9_-]{11}")
private val tiktokVideoPath = Regex("^/@[^/]+/video/[0-9]+/?$")

internal class ClipboardDownloadPrompt {
    private var lastTimestamp: Long? = null
    private var lastLink: String? = null

    fun newLink(timestamp: Long?, text: CharSequence?): String? {
        val line = text?.toString()?.trim()
        val link =
            line
                ?.takeUnless(lineBreak::containsMatchIn)
                ?.let { findURLsFromString(it) }
                ?.singleOrNull()
                ?.takeIf(::isRecognizableMediaLink)
        val isDuplicate = link == lastLink && (timestamp == null || timestamp == lastTimestamp)
        lastTimestamp = timestamp
        lastLink = link
        return link.takeUnless { isDuplicate }
    }
}

private fun isRecognizableMediaLink(link: String): Boolean {
    val uri =
        try {
            URI(link)
        } catch (_: URISyntaxException) {
            return false
        }
    val host = uri.host?.lowercase(Locale.ROOT) ?: return false
    if (uri.rawUserInfo != null) return false
    val parts = uri.path.trim('/').split('/')
    val first = parts.first()
    val second = parts.getOrNull(1).orEmpty()
    val third = parts.getOrNull(2).orEmpty()

    return when {
        host == "youtu.be" -> youtubeVideoId.matches(first)
        host.isDomain("youtube.com") || host.isDomain("youtube-nocookie.com") ->
            when (first) {
                "watch" -> uri.rawQuery.hasValue("v") || uri.rawQuery.hasValue("list")
                "playlist" -> uri.rawQuery.hasValue("list")
                "shorts",
                "live",
                "embed",
                "v" -> youtubeVideoId.matches(second)
                "clip" -> second.isNotEmpty()
                else -> false
            }
        host == "vm.tiktok.com" || host == "vt.tiktok.com" -> first.isNotEmpty()
        host.isDomain("tiktok.com") ->
            tiktokVideoPath.matches(uri.path) ||
                (first == "t" && second.isNotEmpty()) ||
                (first == "share" && second == "video" && third.isNotEmpty())
        host == "dai.ly" || host == "fb.watch" -> first.isNotEmpty()
        host.isDomain("dailymotion.com") -> first == "video" && second.isNotEmpty()
        host.isDomain("vimeo.com") ->
            first.isVideoNumber() ||
                (first == "video" && second.isVideoNumber()) ||
                (first == "channels" && third.isVideoNumber())
        host == "clips.twitch.tv" -> first.isNotEmpty()
        host.isDomain("twitch.tv") ->
            (first == "videos" && second.isNotEmpty()) || (second == "clip" && third.isNotEmpty())
        host == "on.soundcloud.com" || host == "snd.sc" -> first.isNotEmpty()
        host.isDomain("soundcloud.com") -> first.isNotEmpty() && second.isNotEmpty()
        host.isDomain("bandcamp.com") -> first in setOf("track", "album") && second.isNotEmpty()
        host.isDomain("instagram.com") -> first in setOf("p", "reel", "tv") && second.isNotEmpty()
        host.isDomain("x.com") || host.isDomain("twitter.com") ->
            second == "status" && third.isNotEmpty()
        host.isDomain("facebook.com") ->
            (first in setOf("watch", "video.php") && uri.rawQuery.hasValue("v")) ||
                (first in setOf("reel", "videos") && second.isNotEmpty()) ||
                (second == "videos" && third.isNotEmpty()) ||
                (first == "share" && second in setOf("v", "r") && third.isNotEmpty())
        host == "v.redd.it" -> first.isNotEmpty()
        host.isDomain("bilibili.com") -> first == "video" && second.isNotEmpty()
        host == "b23.tv" || host == "streamable.com" -> first.isNotEmpty()
        else -> mediaExtension.containsMatchIn(uri.path)
    }
}

private fun String.isDomain(domain: String): Boolean = this == domain || endsWith(".$domain")

private fun String.isVideoNumber(): Boolean = isNotEmpty() && all(Char::isDigit)

private fun String?.hasValue(name: String): Boolean =
    this?.split('&')?.any { it.startsWith("$name=") && it.length > name.length + 1 } == true

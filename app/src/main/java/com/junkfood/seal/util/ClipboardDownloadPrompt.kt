package com.junkfood.seal.util

internal class ClipboardDownloadPrompt {
    private var lastTimestamp: Long? = null
    private var lastLink: String? = null

    fun newLink(timestamp: Long?, readText: () -> CharSequence?): String? {
        if (timestamp != null && timestamp == lastTimestamp) return null

        val link =
            readText()?.let {
                findURLsFromString(it.toString(), firstMatchOnly = true).firstOrNull()
            }
        val isDuplicate = timestamp == null && link == lastLink
        lastTimestamp = timestamp
        lastLink = link
        return link.takeUnless { isDuplicate }
    }
}

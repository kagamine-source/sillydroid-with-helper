package com.example.util

sealed interface DialogueSegment {
    data class PlainText(val text: String) : DialogueSegment
    data class HtmlWidget(val html: String, val rawBlock: String) : DialogueSegment
}

/**
 * Splits SillyTavern dialogue output into standard text segments and interactive
 * HTML/CSS/JS frontend status-bar widgets (compatible with Tavern Helper / JS-Slash-Runner cards).
 */
object FrontendBlockParser {

    private val FENCED_HTML_REGEX = Regex(
        """```(?:html|htm)\s*\n([\s\S]*?)```""",
        RegexOption.IGNORE_CASE
    )

    private val FULL_DOC_HTML_REGEX = Regex(
        """(<!DOCTYPE\s+html[\s\S]*?</html>|<html\b[\s\S]*?</html>)""",
        RegexOption.IGNORE_CASE
    )

    private val INLINE_STYLE_START_REGEX = Regex(
        """<style\b[\s\S]*?</style>\s*<(div|section|article|table|details|main|aside)\b""",
        RegexOption.IGNORE_CASE
    )

    fun containsHtmlWidget(text: String): Boolean {
        if (text.isBlank()) return false
        return FENCED_HTML_REGEX.containsMatchIn(text) ||
            FULL_DOC_HTML_REGEX.containsMatchIn(text) ||
            INLINE_STYLE_START_REGEX.containsMatchIn(text)
    }

    fun parse(text: String): List<DialogueSegment> {
        if (text.isBlank()) return emptyList()
        if (!containsHtmlWidget(text)) {
            return listOf(DialogueSegment.PlainText(text))
        }

        val matches = collectNonOverlappingMatches(text)
        if (matches.isEmpty()) {
            return listOf(DialogueSegment.PlainText(text))
        }

        val segments = mutableListOf<DialogueSegment>()
        var cursor = 0
        for (m in matches) {
            if (m.range.first > cursor) {
                val before = text.substring(cursor, m.range.first).trim()
                if (before.isNotEmpty()) {
                    segments.add(DialogueSegment.PlainText(before))
                }
            }
            val htmlBody = m.html.trim()
            if (htmlBody.isNotEmpty()) {
                segments.add(DialogueSegment.HtmlWidget(html = htmlBody, rawBlock = m.raw))
            }
            cursor = m.range.last + 1
        }
        if (cursor < text.length) {
            val tail = text.substring(cursor).trim()
            if (tail.isNotEmpty()) {
                segments.add(DialogueSegment.PlainText(tail))
            }
        }
        return segments
    }

    /**
     * Strips HTML widget blocks for clean plain-text summaries or single-line previews.
     */
    fun stripHtmlWidgets(text: String): String {
        if (!containsHtmlWidget(text)) return text
        return parse(text)
            .filterIsInstance<DialogueSegment.PlainText>()
            .joinToString("\n\n") { it.text }
            .trim()
    }

    private data class WidgetMatch(
        val range: IntRange,
        val html: String,
        val raw: String
    )

    private fun collectNonOverlappingMatches(text: String): List<WidgetMatch> {
        val candidates = mutableListOf<WidgetMatch>()

        FENCED_HTML_REGEX.findAll(text).forEach { m ->
            candidates.add(
                WidgetMatch(
                    range = m.range,
                    html = m.groupValues[1],
                    raw = m.value
                )
            )
        }
        FULL_DOC_HTML_REGEX.findAll(text).forEach { m ->
            candidates.add(
                WidgetMatch(
                    range = m.range,
                    html = m.groupValues[1],
                    raw = m.value
                )
            )
        }
        findBalancedInlineStyledCards(text).forEach { candidates.add(it) }

        val sorted = candidates.sortedWith(
            compareBy<WidgetMatch> { it.range.first }.thenByDescending { it.range.last - it.range.first }
        )

        val accepted = mutableListOf<WidgetMatch>()
        var lastEnd = -1
        for (item in sorted) {
            if (item.range.first > lastEnd) {
                accepted.add(item)
                lastEnd = item.range.last
            }
        }
        return accepted
    }

    /**
     * Matches `<style>...</style><tag>...</tag>` while tracking nested opening/closing tags
     * of the same tag name so complex multi-nested status bars are never truncated early.
     */
    private fun findBalancedInlineStyledCards(text: String): List<WidgetMatch> {
        val results = mutableListOf<WidgetMatch>()
        var searchFrom = 0
        while (searchFrom < text.length) {
            val startMatch = INLINE_STYLE_START_REGEX.find(text, searchFrom) ?: break
            val tagName = startMatch.groupValues[1]
            val blockStart = startMatch.range.first
            val rootTagOpenPos = text.lastIndexOf("<$tagName", startMatch.range.last, ignoreCase = true)
            if (rootTagOpenPos < blockStart) {
                searchFrom = startMatch.range.last + 1
                continue
            }

            val tagRegex = Regex("""<(/?)$tagName(?:\s[^>]*)?>""", RegexOption.IGNORE_CASE)
            var depth = 0
            var endExclusive = -1
            for (tm in tagRegex.findAll(text, rootTagOpenPos)) {
                val isClosing = tm.groupValues[1] == "/"
                val isSelfClosing = tm.value.endsWith("/>")
                if (!isClosing && !isSelfClosing) {
                    depth++
                } else if (isClosing) {
                    depth--
                    if (depth == 0) {
                        endExclusive = tm.range.last + 1
                        break
                    }
                }
            }

            if (endExclusive > blockStart) {
                val fullBlock = text.substring(blockStart, endExclusive)
                results.add(
                    WidgetMatch(
                        range = blockStart until endExclusive,
                        html = fullBlock,
                        raw = fullBlock
                    )
                )
                searchFrom = endExclusive
            } else {
                searchFrom = startMatch.range.last + 1
            }
        }
        return results
    }
}

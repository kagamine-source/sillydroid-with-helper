package com.example.util

/**
 * Result of splitting a reasoning model's output into its internal chain-of-thought
 * (`<think>...</think>` / `<thought>...</thought>`) and its visible roleplay dialogue.
 */
data class ParsedDialogueContent(
    val thinkingText: String,
    val isThinkingInProgress: Boolean,
    val visibleDialogue: String
) {
    val hasThinking: Boolean
        get() = thinkingText.isNotBlank() || isThinkingInProgress
}

object ReasoningTextParser {

    private val CLOSED_THINK_REGEX = Regex(
        pattern = """<(think|thought|reasoning)>([\s\S]*?)</\1>""",
        option = RegexOption.IGNORE_CASE
    )

    private val OPEN_THINK_REGEX = Regex(
        pattern = """<(think|thought|reasoning)>([\s\S]*)$""",
        option = RegexOption.IGNORE_CASE
    )

    /**
     * Separates chain-of-thought blocks from the visible dialogue, gracefully handling
     * unclosed `<think>` tags while the model is actively streaming reasoning tokens.
     */
    fun parse(rawText: String): ParsedDialogueContent {
        if (rawText.isBlank()) {
            return ParsedDialogueContent("", false, "")
        }

        val thoughtParts = mutableListOf<String>()
        var remaining = CLOSED_THINK_REGEX.replace(rawText) { match ->
            val inner = match.groupValues[2].trim()
            if (inner.isNotEmpty()) {
                thoughtParts.add(inner)
            }
            ""
        }

        var isThinkingActive = false
        val openMatch = OPEN_THINK_REGEX.find(remaining)
        if (openMatch != null) {
            isThinkingActive = true
            val openInner = openMatch.groupValues[2].trim()
            if (openInner.isNotEmpty()) {
                thoughtParts.add(openInner)
            }
            remaining = remaining.substring(0, openMatch.range.first)
        }

        val combinedThinking = thoughtParts.joinToString("\n\n").trim()
        val visible = remaining.trim()

        return ParsedDialogueContent(
            thinkingText = combinedThinking,
            isThinkingInProgress = isThinkingActive,
            visibleDialogue = visible
        )
    }

    /**
     * Strips reasoning tags before sending conversation history back to the LLM or scanning World Info,
     * keeping context windows clean and saving tokens.
     */
    fun stripThinkingBlocks(rawText: String): String {
        val parsed = parse(rawText)
        return parsed.visibleDialogue.ifBlank { rawText }
    }
}

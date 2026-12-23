package com.monarch.mat.agents

data class CompressedPromptResult(
    val compressedPrompt: String,
    val originalTokens: Int,
    val compressedTokens: Int,
    val tokensSaved: Int
)

/**
 * In-built Token Saver that strips noise, caps oversized logs, and trims filler
 * before sending prompts to any CLI agent.
 */
class TokenSaver(
    private val maxPromptChars: Int = 3_600
) {
    var totalTokensSaved: Int = 0
        private set

    private val fillerPhrases = listOf(
        Regex("""(?i)\b(please|kindly|could you|can you|i would like you to|hello|hi there)\b"""),
        Regex("""(?i)\b(as soon as possible|thank you|thanks in advance)\b""")
    )

    fun compress(rawPrompt: String, conciseReplyDirective: Boolean = true): CompressedPromptResult {
        val originalTokens = estimateTokens(rawPrompt)

        var text = rawPrompt.trim()
        text = text.replace(Regex("""[ \t]{2,}"""), " ")
        text = text.replace(Regex("""\n{3,}"""), "\n\n")

        fillerPhrases.forEach { regex ->
            text = text.replace(regex, "")
        }
        text = text.replace(Regex("""[ \t]{2,}"""), " ").trim()

        if (text.length > maxPromptChars) {
            val headLen = (maxPromptChars * 0.55).toInt()
            val tailLen = (maxPromptChars * 0.35).toInt()
            val head = text.take(headLen).trimEnd()
            val tail = text.takeLast(tailLen).trimStart()
            text = "$head\n...[trimmed ${text.length - headLen - tailLen} chars by TokenSaver]...\n$tail"
        }

        if (conciseReplyDirective && text.isNotEmpty()) {
            text = "$text [Reply concise: bullet points or diff only]"
        }

        val compressedTokens = estimateTokens(text)
        val saved = (originalTokens - compressedTokens).coerceAtLeast(0)
        totalTokensSaved += saved

        return CompressedPromptResult(
            compressedPrompt = text,
            originalTokens = originalTokens,
            compressedTokens = compressedTokens,
            tokensSaved = saved
        )
    }

    fun resetStats() {
        totalTokensSaved = 0
    }

    private fun estimateTokens(s: String): Int = (s.length / 4).coerceAtLeast(1)
}

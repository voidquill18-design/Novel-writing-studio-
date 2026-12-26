package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TextStats(
    val words: Int,
    val characters: Int,
    val charactersNoSpaces: Int,
    val sentences: Int,
    val paragraphs: Int,
    val estimatedMinutes: Int
)

object TextMetrics {
    private val WORD_REGEX = Regex("[\\p{L}\\p{N}]+(?:['’\\-][\\p{L}\\p{N}]+)*")
    private val SENTENCE_SPLIT_REGEX = Regex("[.!?…]+(?:\\s+|$)")
    private val PARAGRAPH_SPLIT_REGEX = Regex("\\r?\\n\\s*\\r?\\n|\\r?\\n")

    fun countWords(text: String): Int {
        if (text.isBlank()) return 0
        return WORD_REGEX.findAll(text).count()
    }

    fun extractWords(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return WORD_REGEX.findAll(text).map { it.value }.toList()
    }

    fun countParagraphs(text: String): Int {
        if (text.isBlank()) return 0
        return text.split(PARAGRAPH_SPLIT_REGEX).count { it.isNotBlank() }
    }

    fun countSentences(text: String): Int {
        if (text.isBlank()) return 0
        val matches = SENTENCE_SPLIT_REGEX.findAll(text).count()
        return if (matches == 0) 1 else matches
    }

    fun analyze(text: String): TextStats {
        val words = countWords(text)
        val chars = text.length
        val noSpaces = text.count { !it.isWhitespace() }
        val sentences = countSentences(text)
        val paragraphs = countParagraphs(text)
        val minutes = if (words == 0) 0 else maxOf(1, (words + 224) / 225)
        return TextStats(
            words = words,
            characters = chars,
            charactersNoSpaces = noSpaces,
            sentences = sentences,
            paragraphs = paragraphs,
            estimatedMinutes = minutes
        )
    }

    fun countSyllables(word: String): Int {
        val clean = word.lowercase(Locale.ROOT).filter { it in 'a'..'z' }
        if (clean.length <= 3) return if (clean.isEmpty()) 0 else 1
        val trimmed = clean.replace(Regex("(?:[^laeiouy]es|ed|[^laeiouy]e)$"), "")
            .replace(Regex("^y"), "")
        val groups = Regex("[aeiouy]{1,2}").findAll(trimmed).count()
        return maxOf(1, groups)
    }

    fun todayKey(timestamp: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(timestamp))
    }

    fun dateKeyDaysAgo(daysAgo: Int): String {
        val millis = System.currentTimeMillis() - (daysAgo.toLong() * 86_400_000L)
        return todayKey(millis)
    }
}

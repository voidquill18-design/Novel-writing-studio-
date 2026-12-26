package com.example.domain

import com.example.data.db.ChapterEntity
import com.example.data.db.CharacterEntity
import com.example.data.db.OutlineItemEntity
import com.example.data.db.TimelineEventEntity
import java.util.Locale

data class RepeatedTerm(
    val term: String,
    val count: Int,
    val evidenceSnippet: String
)

data class LiteraryReport(
    val chapterTitle: String,
    // 1. Mechanical Measurements
    val wordCount: Int,
    val characterCount: Int,
    val sentenceCount: Int,
    val paragraphCount: Int,
    val avgSentenceLength: Double,
    val longestSentenceWords: Int,
    val avgParagraphWords: Double,
    val dialogueRatioPercent: Int,
    val readabilityGrade: Double,
    val uniqueWordRatioPercent: Int,
    val adverbCount: Int,
    val filterWordCount: Int,
    val repeatedWords: List<RepeatedTerm>,
    val repeatedExpressions: List<RepeatedTerm>,
    // 2. Heuristic Observations
    val pacingIndicator: String,
    val expositionDensityNote: String,
    val descriptionDensityNote: String,
    val observations: List<String>,
    // 3. Editorial Suggestions (clearly labeled as deterministic heuristics)
    val suggestions: List<String>,
    val grammarIndicators: List<String>
)

data class CrossChapterFinding(
    val category: String, // Recurring Character, Unresolved Thread, Foreshadowing, Timeline, Repeated Phrase, Comparison
    val title: String,
    val detail: String,
    val evidenceAnchors: List<String>
)

data class CrossChapterReport(
    val totalWords: Int,
    val chapterCount: Int,
    val avgChapterWords: Int,
    val shortestChapter: String,
    val longestChapter: String,
    val findings: List<CrossChapterFinding>
)

object LiteraryEngine {
    private val STOP_WORDS = setOf(
        "the", "and", "that", "have", "for", "not", "with", "you", "this", "but", "his",
        "from", "they", "say", "her", "she", "will", "one", "all", "would", "there", "their",
        "what", "out", "about", "who", "get", "which", "when", "make", "can", "like", "time",
        "just", "him", "know", "take", "into", "your", "good", "some", "could", "them", "see",
        "other", "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way", "even",
        "new", "want", "because", "any", "these", "give", "day", "most", "was", "were", "are",
        "been", "had", "has", "did", "said", "very", "more", "before", "through", "where", "here"
    )

    private val FILTER_WORDS = setOf(
        "saw", "seen", "heard", "felt", "noticed", "realized", "watched", "seemed",
        "appeared", "wondered", "decided", "thought", "knew", "believed", "watched"
    )

    private val DIALOGUE_REGEX = Regex("[\"“]([^\"”]+)[\"”]")
    private val DOUBLE_SPACE_REGEX = Regex(" {2,}")
    private val REPEATED_WORD_ADJ_REGEX = Regex("\\b([a-zA-Z]{2,})\\s+\\1\\b", RegexOption.IGNORE_CASE)
    private val SENTENCE_SPLIT_REGEX = Regex("(?<=[.!?…])\\s+")

    fun analyzeChapter(title: String, text: String): LiteraryReport {
        val stats = TextMetrics.analyze(text)
        val rawWords = TextMetrics.extractWords(text)
        val lowerWords = rawWords.map { it.lowercase(Locale.ROOT) }

        val sentences = if (text.isBlank()) emptyList() else text.split(SENTENCE_SPLIT_REGEX).map { it.trim() }.filter { it.isNotBlank() }
        val sentenceLengths = sentences.map { TextMetrics.countWords(it) }.filter { it > 0 }
        val avgSentence = if (sentenceLengths.isEmpty()) 0.0 else sentenceLengths.average()
        val longestSentence = sentenceLengths.maxOrNull() ?: 0
        val avgParagraphWords = if (stats.paragraphs == 0) 0.0 else stats.words.toDouble() / stats.paragraphs

        // Dialogue-to-narration ratio
        val dialogueWords = DIALOGUE_REGEX.findAll(text).sumOf { TextMetrics.countWords(it.groupValues[1]) }
        val dialogueRatio = if (stats.words == 0) 0 else ((dialogueWords.toFloat() / stats.words) * 100).toInt().coerceIn(0, 100)

        // Flesch-Kincaid Grade Level (mechanical formula)
        val totalSyllables = rawWords.sumOf { TextMetrics.countSyllables(it) }
        val fkGrade = if (stats.words == 0 || stats.sentences == 0) {
            0.0
        } else {
            val grade = 0.39 * (stats.words.toDouble() / stats.sentences) +
                11.8 * (totalSyllables.toDouble() / stats.words) - 15.59
            grade.coerceIn(0.0, 20.0)
        }

        // Vocabulary diversity
        val uniqueRatio = if (lowerWords.isEmpty()) 0 else ((lowerWords.toSet().size.toFloat() / lowerWords.size) * 100).toInt()

        // Adverbs & filter words
        val adverbCount = lowerWords.count { it.length > 4 && it.endsWith("ly") && it !in setOf("family", "early", "belly", "ally", "rely", "reply", "supply", "apply", "only") }
        val filterCount = lowerWords.count { it in FILTER_WORDS }

        // Repeated content words
        val wordCounts = lowerWords.filter { it.length >= 4 && it !in STOP_WORDS }.groupingBy { it }.eachCount()
        val repeatedWords = wordCounts.entries
            .filter { it.value >= 3 }
            .sortedByDescending { it.value }
            .take(8)
            .map { (term, count) ->
                RepeatedTerm(term, count, extractSnippet(text, term))
            }

        // Repeated 2-word expressions
        val bigramCounts = mutableMapOf<String, Int>()
        for (i in 0 until lowerWords.size - 1) {
            val a = lowerWords[i]
            val b = lowerWords[i + 1]
            if (a.length >= 3 && b.length >= 3 && !(a in STOP_WORDS && b in STOP_WORDS)) {
                val phrase = "$a $b"
                bigramCounts[phrase] = (bigramCounts[phrase] ?: 0) + 1
            }
        }
        val repeatedExpressions = bigramCounts.entries
            .filter { it.value >= 2 }
            .sortedByDescending { it.value }
            .take(6)
            .map { (phrase, count) ->
                RepeatedTerm(phrase, count, extractSnippet(text, phrase))
            }

        // Grammar indicators (deterministic surface checks)
        val grammarIndicators = buildList {
            val adjacentRepeats = REPEATED_WORD_ADJ_REGEX.findAll(text).map { it.groupValues[0] }.toList()
            if (adjacentRepeats.isNotEmpty()) {
                add("Adjacent repeated word(s) detected: ${adjacentRepeats.take(4).joinToString(", ")}")
            }
            val doubleSpaces = DOUBLE_SPACE_REGEX.findAll(text).count()
            if (doubleSpaces > 0) {
                add("$doubleSpaces double-space sequence(s) found.")
            }
            val openQuotes = text.count { it == '"' }
            if (openQuotes % 2 != 0) {
                add("Odd number of straight quotation marks ($openQuotes) — check for an unclosed quote.")
            }
            val longRunOns = sentenceLengths.count { it >= 40 }
            if (longRunOns > 0) {
                add("$longRunOns sentence(s) contain 40+ words — verify comma splices or breathing stops.")
            }
            if (isEmpty() && text.isNotBlank()) {
                add("No mechanical spacing, quote-balance, or adjacent-repeat issues flagged.")
            }
        }

        // Heuristic pacing / exposition / description indicators
        val pacingIndicator = when {
            stats.words == 0 -> "No text"
            avgSentence < 10.0 && dialogueRatio >= 40 -> "Brisk / High-tempo"
            avgSentence <= 17.0 -> "Balanced"
            avgSentence <= 24.0 -> "Measured / Reflective"
            else -> "Slow / Dense"
        }

        val expositionDensityNote = when {
            stats.words == 0 -> "Awaiting manuscript content."
            dialogueRatio < 15 && avgParagraphWords > 65 -> "High narration density (${100 - dialogueRatio}% narration, avg ${"%.1f".format(avgParagraphWords)} words/paragraph)."
            dialogueRatio < 20 -> "Narration-heavy chapter (${100 - dialogueRatio}% narration)."
            else -> "Balanced narrative and spoken beats (${100 - dialogueRatio}% narration / $dialogueRatio% dialogue)."
        }

        val descriptionDensityNote = when {
            stats.words == 0 -> "Awaiting manuscript content."
            adverbCount > maxOf(6, stats.words / 45) -> "Elevated -ly modifier density ($adverbCount occurrences; ${"%.1f".format(adverbCount * 100f / maxOf(1, stats.words))}% of words)."
            filterCount > maxOf(5, stats.words / 70) -> "Elevated viewpoint filter-word density ($filterCount occurrences)."
            else -> "Restrained modifier and filter-word usage."
        }

        val observations = buildList {
            if (stats.words > 0) {
                add("Average sentence length is ${"%.1f".format(avgSentence)} words (longest: $longestSentence).")
                add("Vocabulary diversity: $uniqueRatio% unique word forms across ${stats.words} words.")
                if (dialogueRatio >= 60) {
                    add("Dialogue occupies $dialogueRatio% of the chapter; check grounding cues and blocking.")
                }
                if (stats.words < 800) {
                    add("Short chapter length (${stats.words} words) — useful for interludes or brisk cuts.")
                } else if (stats.words > 5000) {
                    add("Extended chapter (${stats.words} words) — consider whether a natural scene break exists.")
                }
            }
        }

        val suggestions = buildList {
            if (stats.words == 0) {
                add("Draft prose in the Writing Workshop to populate deterministic measurements.")
            } else {
                if (repeatedWords.isNotEmpty() && repeatedWords.first().count >= 5) {
                    add("Review repeated word '${repeatedWords.first().term}' (${repeatedWords.first().count}x) to verify intentional motif vs. habit.")
                }
                if (filterCount >= 6) {
                    add("Inspect $filterCount filter words (saw, heard, felt, noticed) during line editing for closer POV.")
                }
                if (longestSentence >= 42) {
                    add("Check your $longestSentence-word sentence for rhythm clarity and natural pause points.")
                }
                if (avgParagraphWords > 90) {
                    add("Consider splitting dense blocks (avg ${"%.0f".format(avgParagraphWords)} words/paragraph) for mobile readability.")
                }
                if (isEmpty()) {
                    add("Mechanical balance looks steady. Proceed with structural arc and character-voice checks.")
                }
            }
        }

        return LiteraryReport(
            chapterTitle = title,
            wordCount = stats.words,
            characterCount = stats.characters,
            sentenceCount = stats.sentences,
            paragraphCount = stats.paragraphs,
            avgSentenceLength = avgSentence,
            longestSentenceWords = longestSentence,
            avgParagraphWords = avgParagraphWords,
            dialogueRatioPercent = dialogueRatio,
            readabilityGrade = fkGrade,
            uniqueWordRatioPercent = uniqueRatio,
            adverbCount = adverbCount,
            filterWordCount = filterCount,
            repeatedWords = repeatedWords,
            repeatedExpressions = repeatedExpressions,
            pacingIndicator = pacingIndicator,
            expositionDensityNote = expositionDensityNote,
            descriptionDensityNote = descriptionDensityNote,
            observations = observations,
            suggestions = suggestions,
            grammarIndicators = grammarIndicators
        )
    }

    fun analyzeAcrossChapters(
        chapters: List<ChapterEntity>,
        characters: List<CharacterEntity>,
        outlines: List<OutlineItemEntity>,
        timelineEvents: List<TimelineEventEntity>
    ): CrossChapterReport {
        if (chapters.isEmpty()) {
            return CrossChapterReport(0, 0, 0, "—", "—", emptyList())
        }
        val totalWords = chapters.sumOf { it.wordCount }
        val avgWords = totalWords / chapters.size
        val shortest = chapters.minByOrNull { it.wordCount }?.let { "${it.title} (${it.wordCount} w)" } ?: "—"
        val longest = chapters.maxByOrNull { it.wordCount }?.let { "${it.title} (${it.wordCount} w)" } ?: "—"

        val findings = mutableListOf<CrossChapterFinding>()

        // 1. Recurring character appearances across chapters
        characters.forEach { character ->
            val keys = buildList {
                if (character.name.isNotBlank()) add(character.name.trim())
                character.aliases.split(",").map { it.trim() }.filter { it.length >= 3 }.forEach(::add)
            }
            val matchedChapters = chapters.filter { ch ->
                keys.any { k -> ch.content.contains(k, ignoreCase = true) || ch.summary.contains(k, ignoreCase = true) }
            }
            if (matchedChapters.isNotEmpty()) {
                findings.add(
                    CrossChapterFinding(
                        category = "Recurring Character",
                        title = character.name,
                        detail = "Referenced in ${matchedChapters.size} of ${chapters.size} chapters.",
                        evidenceAnchors = matchedChapters.take(6).map { "Ch ${it.sortOrder + 1}: ${it.title}" }
                    )
                )
            } else {
                findings.add(
                    CrossChapterFinding(
                        category = "Character Check",
                        title = "${character.name} (Unmentioned)",
                        detail = "Present in Story Vault but not detected by name/alias in current chapter drafts.",
                        evidenceAnchors = listOf("Story Vault -> Character: ${character.name}")
                    )
                )
            }
        }

        // 2. Unresolved plot threads & foreshadowing
        outlines.filter { !it.isResolved }.forEach { outline ->
            val label = if (outline.category.equals("Foreshadowing", ignoreCase = true)) {
                "Foreshadowing"
            } else {
                "Unresolved Thread"
            }
            val anchors = mutableListOf("Story Vault -> Outline (${outline.category})")
            if (outline.linkedChapterHint.isNotBlank()) anchors.add("Hint: ${outline.linkedChapterHint}")
            if (outline.payoffTarget.isNotBlank()) anchors.add("Payoff target: ${outline.payoffTarget}")
            findings.add(
                CrossChapterFinding(
                    category = label,
                    title = outline.title,
                    detail = outline.description.ifBlank { "Marked unresolved in Outline tracker." },
                    evidenceAnchors = anchors
                )
            )
        }

        // 3. Timeline sequence & chapter reference checks
        val orderedEvents = timelineEvents.sortedBy { it.sequenceIndex }
        for (i in 1 until orderedEvents.size) {
            val prev = orderedEvents[i - 1]
            val curr = orderedEvents[i]
            if (prev.storyDateLabel.isNotBlank() && prev.storyDateLabel == curr.storyDateLabel && prev.location.isNotBlank() && curr.location.isNotBlank() && !prev.location.equals(curr.location, ignoreCase = true)) {
                val sharedParticipants = prev.participants.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }
                    .intersect(curr.participants.split(",").map { it.trim().lowercase(Locale.ROOT) }.filter { it.isNotBlank() }.toSet())
                if (sharedParticipants.isNotEmpty()) {
                    findings.add(
                        CrossChapterFinding(
                            category = "Timeline",
                            title = "Simultaneous location check: ${sharedParticipants.joinToString(", ")}",
                            detail = "Two events share date label '${curr.storyDateLabel}' in different locations (${prev.location} vs ${curr.location}).",
                            evidenceAnchors = listOf("Event: ${prev.title}", "Event: ${curr.title}")
                        )
                    )
                }
            }
        }

        // 4. Repeated chapter opening phrases or cross-chapter duplicates
        val openingSentences = chapters.mapNotNull { ch ->
            val first = ch.content.trim().split(SENTENCE_SPLIT_REGEX).firstOrNull()?.trim().orEmpty()
            if (first.length >= 18) ch to first.lowercase(Locale.ROOT) else null
        }
        openingSentences.groupBy({ it.second }, { it.first }).filter { it.value.size > 1 }.forEach { (sentence, chs) ->
            findings.add(
                CrossChapterFinding(
                    category = "Repeated Phrase",
                    title = "Identical opening sentence",
                    detail = "\"${sentence.take(80)}\" appears at the start of multiple chapters.",
                    evidenceAnchors = chs.map { "Ch ${it.sortOrder + 1}: ${it.title}" }
                )
            )
        }

        return CrossChapterReport(
            totalWords = totalWords,
            chapterCount = chapters.size,
            avgChapterWords = avgWords,
            shortestChapter = shortest,
            longestChapter = longest,
            findings = findings
        )
    }

    private fun extractSnippet(text: String, needle: String): String {
        val idx = text.indexOf(needle, ignoreCase = true)
        if (idx < 0) return ""
        val start = maxOf(0, idx - 24)
        val end = minOf(text.length, idx + needle.length + 24)
        val prefix = if (start > 0) "…" else ""
        val suffix = if (end < text.length) "…" else ""
        return prefix + text.substring(start, end).replace('\n', ' ').trim() + suffix
    }
}

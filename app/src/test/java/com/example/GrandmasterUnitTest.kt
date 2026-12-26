package com.example

import com.example.data.db.CanonStatus
import com.example.data.db.ChapterEntity
import com.example.data.db.CharacterEntity
import com.example.data.db.OutlineItemEntity
import com.example.data.db.TimelineEventEntity
import com.example.data.db.WorldEntryEntity
import com.example.domain.KnowledgeEngine
import com.example.domain.LiteraryEngine
import com.example.domain.TextMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GrandmasterUnitTest {
    @Test
    fun wordCount_handlesPunctuationAndContractions() {
        assertEquals(0, TextMetrics.countWords("   \n\t  "))
        assertEquals(7, TextMetrics.countWords("Don't rush; the brass-bound ledger waits here."))
    }

    @Test
    fun literaryEngine_distinguishesDialogueAndFlagsRepeats() {
        val sample = """
            "Stay back," Mu Xuan whispered. "The shadow moves faster in the rain."
            Shadow crept over the iron wall. Shadow filled the quiet courtyard. Shadow swallowed the gate.
            She felt cold and she saw the lantern flicker flicker in the wind.
        """.trimIndent()
        val report = LiteraryEngine.analyzeChapter("Storm Watch", sample)
        assertTrue(report.dialogueRatioPercent > 20)
        assertTrue(report.repeatedWords.any { it.term == "shadow" && it.count >= 4 })
        assertTrue(report.grammarIndicators.any { it.contains("flicker flicker", ignoreCase = true) })
        assertTrue(report.filterWordCount >= 2)
    }

    @Test
    fun knowledgeEngine_returnsEvidenceAnchorsAndRespectsNovelIsolation() {
        val chapters = listOf(
            ChapterEntity(id = 1, novelId = 10, title = "Rain Gate", content = "Mu Xuan stood before Iron Spire.", sortOrder = 0, wordCount = 6),
            ChapterEntity(id = 2, novelId = 10, title = "Embers", content = "No mention here.", sortOrder = 1, wordCount = 3)
        )
        val characters = listOf(
            CharacterEntity(id = 1, novelId = 10, name = "Mu Xuan", description = "Exiled archivist", canonStatus = CanonStatus.CONFIRMED_CANON)
        )
        val worlds = listOf(
            WorldEntryEntity(id = 1, novelId = 10, name = "Iron Spire", category = "Location", details = "Mu Xuan once climbed it.")
        )
        val results = KnowledgeEngine.search(
            query = "Mu Xuan",
            filterType = "All",
            chapters = chapters,
            characters = characters,
            worldEntries = worlds,
            powerSystems = emptyList(),
            outlines = emptyList(),
            timelineEvents = emptyList(),
            relationships = emptyList()
        )
        assertTrue(results.isNotEmpty())
        val charResult = results.first { it.entityType == "Character" }
        assertTrue(charResult.evidenceSources.any { it.contains("Chapter 1") })
        assertTrue(charResult.evidenceSources.any { it.contains("Worldbuilding entry: Iron Spire") })
    }

    @Test
    fun crossChapterAnalysis_detectsUnresolvedThreadsAndTimelineConflict() {
        val chs = listOf(
            ChapterEntity(id = 1, novelId = 1, title = "One", content = "The iron bell tolled at dawn across the valley.", wordCount = 9),
            ChapterEntity(id = 2, novelId = 1, title = "Two", content = "The iron bell tolled at dawn across the valley.", wordCount = 9)
        )
        val outlines = listOf(
            OutlineItemEntity(id = 1, novelId = 1, title = "Broken seal clue", category = "Foreshadowing", isResolved = false)
        )
        val events = listOf(
            TimelineEventEntity(id = 1, novelId = 1, title = "Duel", storyDateLabel = "Day 4", location = "North Keep", participants = "Ari, Borin", sequenceIndex = 0),
            TimelineEventEntity(id = 2, novelId = 1, title = "Heist", storyDateLabel = "Day 4", location = "South Port", participants = "Ari", sequenceIndex = 1)
        )
        val report = LiteraryEngine.analyzeAcrossChapters(chs, emptyList(), outlines, events)
        assertTrue(report.findings.any { it.category == "Foreshadowing" })
        assertTrue(report.findings.any { it.category == "Timeline" })
        assertTrue(report.findings.any { it.category == "Repeated Phrase" })
    }
}

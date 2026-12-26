package com.example.domain

import com.example.data.db.CanonStatus
import com.example.data.db.ChapterEntity
import com.example.data.db.CharacterEntity
import com.example.data.db.OutlineItemEntity
import com.example.data.db.PowerSystemEntity
import com.example.data.db.StoryRelationshipEntity
import com.example.data.db.TimelineEventEntity
import com.example.data.db.WorldEntryEntity

data class KnowledgeResult(
    val entityType: String, // Character, Location/World, Power System, Outline, Timeline Event, Relationship, Chapter
    val title: String,
    val summary: String,
    val canonStatus: String,
    val evidenceSources: List<String>,
    val matchScore: Int
)

object KnowledgeEngine {
    /**
     * Strictly novel-isolated deterministic knowledge retrieval.
     * Every result cites exact provenance sources and distinguishes canon status.
     * Never fabricates missing facts.
     */
    fun search(
        query: String,
        filterType: String, // All, Characters, World, Power, Outlines, Timeline, Relations, Chapters
        chapters: List<ChapterEntity>,
        characters: List<CharacterEntity>,
        worldEntries: List<WorldEntryEntity>,
        powerSystems: List<PowerSystemEntity>,
        outlines: List<OutlineItemEntity>,
        timelineEvents: List<TimelineEventEntity>,
        relationships: List<StoryRelationshipEntity>
    ): List<KnowledgeResult> {
        val q = query.trim().lowercase()
        val results = mutableListOf<KnowledgeResult>()

        fun score(fields: List<String>): Int {
            if (q.isEmpty()) return 1
            var total = 0
            fields.forEachIndexed { idx, field ->
                val lower = field.lowercase()
                if (lower == q) total += 10
                else if (lower.startsWith(q)) total += if (idx == 0) 8 else 4
                else if (lower.contains(q)) total += if (idx == 0) 5 else 2
            }
            return total
        }

        if (filterType == "All" || filterType == "Characters") {
            characters.forEach { ch ->
                val s = score(listOf(ch.name, ch.aliases, ch.description, ch.abilities, ch.motivation, ch.background, ch.notes))
                if (s > 0) {
                    val sources = mutableListOf("Character reference: ${ch.name}")
                    chapters.filter { chap ->
                        chap.content.contains(ch.name, ignoreCase = true) ||
                            (ch.aliases.isNotBlank() && ch.aliases.split(",").any { it.trim().length >= 3 && chap.content.contains(it.trim(), ignoreCase = true) })
                    }.take(4).forEach { chap -> sources.add("Chapter ${chap.sortOrder + 1}: ${chap.title}") }
                    worldEntries.filter { it.details.contains(ch.name, ignoreCase = true) || it.history.contains(ch.name, ignoreCase = true) }
                        .take(3).forEach { w -> sources.add("Worldbuilding entry: ${w.name}") }
                    relationships.filter { it.sourceName.equals(ch.name, true) || it.targetName.equals(ch.name, true) }
                        .take(3).forEach { r -> sources.add("Relationship: ${r.sourceName} ${r.relationLabel} ${r.targetName}") }
                    results.add(
                        KnowledgeResult(
                            entityType = "Character",
                            title = ch.name + if (ch.aliases.isNotBlank()) " (${ch.aliases})" else "",
                            summary = ch.description.ifBlank { ch.motivation.ifBlank { ch.role } },
                            canonStatus = ch.canonStatus,
                            evidenceSources = sources,
                            matchScore = s
                        )
                    )
                }
            }
        }

        if (filterType == "All" || filterType == "World") {
            worldEntries.forEach { w ->
                val s = score(listOf(w.name, w.category, w.summary, w.details, w.lawsAndCustoms, w.history, w.geography, w.notes))
                if (s > 0) {
                    val sources = mutableListOf("Worldbuilding (${w.category}): ${w.name}")
                    chapters.filter { it.content.contains(w.name, ignoreCase = true) }
                        .take(4).forEach { chap -> sources.add("Chapter ${chap.sortOrder + 1}: ${chap.title}") }
                    results.add(
                        KnowledgeResult(
                            entityType = w.category,
                            title = w.name,
                            summary = w.summary.ifBlank { w.details.take(180) },
                            canonStatus = w.canonStatus,
                            evidenceSources = sources,
                            matchScore = s
                        )
                    )
                }
            }
        }

        if (filterType == "All" || filterType == "Power") {
            powerSystems.forEach { ps ->
                val s = score(listOf(ps.name, ps.systemType, ps.overview, ps.tiersAndRealms, ps.abilitiesAndTechniques, ps.restrictions, ps.advancementRequirements))
                if (s > 0) {
                    val sources = mutableListOf("Power system (${ps.systemType}): ${ps.name}")
                    chapters.filter { it.content.contains(ps.name, ignoreCase = true) }
                        .take(3).forEach { chap -> sources.add("Chapter ${chap.sortOrder + 1}: ${chap.title}") }
                    results.add(
                        KnowledgeResult(
                            entityType = "Power System",
                            title = ps.name,
                            summary = ps.overview.ifBlank { ps.tiersAndRealms.take(180) },
                            canonStatus = ps.canonStatus,
                            evidenceSources = sources,
                            matchScore = s
                        )
                    )
                }
            }
        }

        if (filterType == "All" || filterType == "Outlines") {
            outlines.forEach { out ->
                val s = score(listOf(out.title, out.category, out.description, out.linkedChapterHint, out.payoffTarget))
                if (s > 0) {
                    val sources = mutableListOf("Outline (${out.category}): ${if (out.isResolved) "Resolved" else "Open"}")
                    if (out.linkedChapterHint.isNotBlank()) sources.add("Linked chapter hint: ${out.linkedChapterHint}")
                    results.add(
                        KnowledgeResult(
                            entityType = "Outline • ${out.category}",
                            title = out.title,
                            summary = out.description,
                            canonStatus = out.canonStatus,
                            evidenceSources = sources,
                            matchScore = s
                        )
                    )
                }
            }
        }

        if (filterType == "All" || filterType == "Timeline") {
            timelineEvents.forEach { ev ->
                val s = score(listOf(ev.title, ev.storyDateLabel, ev.description, ev.participants, ev.location, ev.chapterReference))
                if (s > 0) {
                    val sources = mutableListOf("Timeline event #${ev.sequenceIndex + 1}" + if (ev.storyDateLabel.isNotBlank()) " (${ev.storyDateLabel})" else "")
                    if (ev.chapterReference.isNotBlank()) sources.add("Chapter ref: ${ev.chapterReference}")
                    if (ev.location.isNotBlank()) sources.add("Location: ${ev.location}")
                    results.add(
                        KnowledgeResult(
                            entityType = "Timeline",
                            title = ev.title,
                            summary = ev.description,
                            canonStatus = ev.canonStatus,
                            evidenceSources = sources,
                            matchScore = s
                        )
                    )
                }
            }
        }

        if (filterType == "All" || filterType == "Relations") {
            relationships.forEach { rel ->
                val s = score(listOf(rel.sourceName, rel.relationLabel, rel.targetName, rel.description))
                if (s > 0) {
                    results.add(
                        KnowledgeResult(
                            entityType = "Relationship",
                            title = "${rel.sourceName} → ${rel.targetName}",
                            summary = "${rel.relationLabel}${if (rel.description.isNotBlank()) ": ${rel.description}" else ""}",
                            canonStatus = rel.canonStatus,
                            evidenceSources = listOf("${rel.sourceType} -> ${rel.targetType}"),
                            matchScore = s
                        )
                    )
                }
            }
        }

        if (filterType == "All" || filterType == "Chapters") {
            chapters.forEach { chap ->
                val s = score(listOf(chap.title, chap.summary, chap.content, chap.notes))
                if (s > 0) {
                    val snippet = if (q.isNotEmpty()) {
                        val idx = chap.content.indexOf(q, ignoreCase = true)
                        if (idx >= 0) {
                            val start = maxOf(0, idx - 36)
                            val end = minOf(chap.content.length, idx + q.length + 52)
                            "…" + chap.content.substring(start, end).replace('\n', ' ').trim() + "…"
                        } else chap.summary.ifBlank { "${chap.wordCount} words (${chap.status})" }
                    } else chap.summary.ifBlank { "${chap.wordCount} words • ${chap.status}" }
                    results.add(
                        KnowledgeResult(
                            entityType = "Chapter ${chap.sortOrder + 1}",
                            title = chap.title,
                            summary = snippet,
                            canonStatus = if (chap.status == "APPROVED" || chap.status == "COMPLETED") CanonStatus.CONFIRMED_CANON else CanonStatus.DRAFT_IDEA,
                            evidenceSources = listOf("Chapter ${chap.sortOrder + 1}: ${chap.title} (${chap.status})"),
                            matchScore = s
                        )
                    )
                }
            }
        }

        return results.sortedByDescending { it.matchScore }
    }
}

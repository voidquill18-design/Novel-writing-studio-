package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.db.AuthorProfileEntity
import com.example.data.db.BackupHistoryEntity
import com.example.data.db.ChapterEntity
import com.example.data.db.CharacterEntity
import com.example.data.db.GrandmasterDatabase
import com.example.data.db.NovelEntity
import com.example.data.db.OutlineItemEntity
import com.example.data.db.PowerSystemEntity
import com.example.data.db.ReferenceEntryEntity
import com.example.data.db.ResearchEntryEntity
import com.example.data.db.StoryRelationshipEntity
import com.example.data.db.TimelineEventEntity
import com.example.data.db.WorldEntryEntity
import com.example.data.db.WritingSampleEntity
import com.example.data.db.WritingSessionEntity
import com.example.domain.TextMetrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class RestoreConflictStrategy(val label: String, val description: String) {
    KEEP_BOTH("Keep Both", "Import novels alongside existing ones with a restored suffix."),
    SKIP_EXISTING("Skip Existing", "Preserve existing novels untouched and import only new ones."),
    REPLACE_MATCHING("Replace Matching", "Explicitly overwrite novels with identical titles after confirmation.")
}

data class BackupPreview(
    val schemaVersion: Int,
    val createdAt: Long,
    val scope: String,
    val sha256Valid: Boolean,
    val computedSha256: String,
    val novelTitles: List<String>,
    val chapterCount: Int,
    val characterCount: Int,
    val worldEntryCount: Int,
    val outlineCount: Int,
    val hasAuthorProfile: Boolean,
    val conflictingTitles: List<String>,
    val warningMessage: String? = null
)

data class BackupExportResult(
    val fileName: String,
    val sizeBytes: Long,
    val sha256: String,
    val itemCount: Int
)

class BackupRepository(
    private val context: Context,
    private val db: GrandmasterDatabase
) {
    companion object {
        const val SCHEMA_VERSION = 1
        const val MANIFEST_ENTRY = "manifest.json"
        const val DATA_ENTRY = "data.json"
    }

    suspend fun exportToUri(
        uri: Uri,
        fileName: String,
        selectedNovelIds: Set<Long>? = null
    ): BackupExportResult = withContext(Dispatchers.IO) {
        val (zipBytes, result) = buildBackupZip(fileName, selectedNovelIds)
        val out = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open selected destination for writing.")
        out.use { it.write(zipBytes) }
        db.authorDao().insertBackupHistory(
            BackupHistoryEntity(
                fileName = result.fileName,
                scope = if (selectedNovelIds == null) "FULL" else "SELECTIVE",
                includedNovels = if (selectedNovelIds == null) "All" else "${selectedNovelIds.size} novel(s)",
                sizeBytes = result.sizeBytes,
                sha256Checksum = result.sha256,
                itemCount = result.itemCount,
                direction = "EXPORT",
                status = "VERIFIED"
            )
        )
        result
    }

    suspend fun buildBackupZip(
        fileName: String = "grandmaster_backup_${TextMetrics.todayKey()}.zip",
        selectedNovelIds: Set<Long>? = null
    ): Pair<ByteArray, BackupExportResult> = withContext(Dispatchers.IO) {
        val novelDao = db.novelDao()
        val chapterDao = db.chapterDao()
        val vaultDao = db.storyVaultDao()
        val authorDao = db.authorDao()

        val allNovels = novelDao.getAllNovelsOnce()
        val novels = if (selectedNovelIds == null) allNovels else allNovels.filter { it.id in selectedNovelIds }
        val allowedIds = novels.map { it.id }.toSet()

        val chapters = chapterDao.getAllChaptersOnce().filter { it.novelId in allowedIds }
        val characters = vaultDao.getAllCharactersOnce().filter { it.novelId in allowedIds }
        val worldEntries = vaultDao.getAllWorldEntriesOnce().filter { it.novelId in allowedIds }
        val powerSystems = vaultDao.getAllPowerSystemsOnce().filter { it.novelId in allowedIds }
        val outlines = vaultDao.getAllOutlinesOnce().filter { it.novelId in allowedIds }
        val timeline = vaultDao.getAllTimelineEventsOnce().filter { it.novelId in allowedIds }
        val relations = vaultDao.getAllRelationshipsOnce().filter { it.novelId in allowedIds }

        val includeGlobal = selectedNovelIds == null
        val profile = if (includeGlobal) authorDao.getProfileOnce() else null
        val samples = if (includeGlobal) authorDao.getAllWritingSamplesOnce() else emptyList()
        val customRefs = if (includeGlobal) authorDao.getAllReferencesOnce().filter { it.isCustom || it.isBookmarked || it.personalNotes.isNotBlank() } else emptyList()
        val research = authorDao.getAllResearchOnce().filter { includeGlobal || it.novelId in allowedIds }
        val sessions = if (includeGlobal) authorDao.getAllSessionsOnce() else emptyList()

        val coverEntries = mutableListOf<Pair<String, ByteArray>>()
        val novelsJson = JSONArray()
        novels.forEach { n ->
            var packedCover = ""
            if (n.coverUri.isNotBlank()) {
                val f = File(n.coverUri)
                if (f.exists() && f.isFile && f.length() < 4_000_000L) {
                    val entryName = "covers/novel_${n.id}_${f.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")}"
                    runCatching { f.readBytes() }.getOrNull()?.let { bytes ->
                        coverEntries.add(entryName to bytes)
                        packedCover = entryName
                    }
                }
            }
            novelsJson.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("subtitle", n.subtitle)
                    put("genre", n.genre)
                    put("status", n.status)
                    put("synopsis", n.synopsis)
                    put("targetWordCount", n.targetWordCount)
                    put("coverEntry", packedCover)
                    put("tags", n.tags)
                    put("authorNotes", n.authorNotes)
                    put("createdAt", n.createdAt)
                    put("updatedAt", n.updatedAt)
                }
            )
        }

        val dataObj = JSONObject().apply {
            put("novels", novelsJson)
            put("chapters", JSONArray().apply {
                chapters.forEach { c ->
                    put(JSONObject().apply {
                        put("novelId", c.novelId)
                        put("title", c.title)
                        put("content", c.content)
                        put("summary", c.summary)
                        put("status", c.status)
                        put("sortOrder", c.sortOrder)
                        put("wordCount", c.wordCount)
                        put("charCount", c.charCount)
                        put("readingProgress", c.readingProgress.toDouble())
                        put("notes", c.notes)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                    })
                }
            })
            put("characters", JSONArray().apply {
                characters.forEach { ch ->
                    put(JSONObject().apply {
                        put("novelId", ch.novelId)
                        put("name", ch.name)
                        put("aliases", ch.aliases)
                        put("role", ch.role)
                        put("description", ch.description)
                        put("appearance", ch.appearance)
                        put("personality", ch.personality)
                        put("motivation", ch.motivation)
                        put("background", ch.background)
                        put("abilities", ch.abilities)
                        put("strengths", ch.strengths)
                        put("weaknesses", ch.weaknesses)
                        put("developmentArc", ch.developmentArc)
                        put("firstAppearance", ch.firstAppearance)
                        put("importantEvents", ch.importantEvents)
                        put("notes", ch.notes)
                        put("canonStatus", ch.canonStatus)
                    })
                }
            })
            put("worldEntries", JSONArray().apply {
                worldEntries.forEach { w ->
                    put(JSONObject().apply {
                        put("novelId", w.novelId)
                        put("name", w.name)
                        put("category", w.category)
                        put("summary", w.summary)
                        put("details", w.details)
                        put("lawsAndCustoms", w.lawsAndCustoms)
                        put("history", w.history)
                        put("geography", w.geography)
                        put("notes", w.notes)
                        put("canonStatus", w.canonStatus)
                    })
                }
            })
            put("powerSystems", JSONArray().apply {
                powerSystems.forEach { ps ->
                    put(JSONObject().apply {
                        put("novelId", ps.novelId)
                        put("name", ps.name)
                        put("systemType", ps.systemType)
                        put("overview", ps.overview)
                        put("tiersAndRealms", ps.tiersAndRealms)
                        put("abilitiesAndTechniques", ps.abilitiesAndTechniques)
                        put("restrictions", ps.restrictions)
                        put("advancementRequirements", ps.advancementRequirements)
                        put("notes", ps.notes)
                        put("canonStatus", ps.canonStatus)
                    })
                }
            })
            put("outlines", JSONArray().apply {
                outlines.forEach { o ->
                    put(JSONObject().apply {
                        put("novelId", o.novelId)
                        put("title", o.title)
                        put("category", o.category)
                        put("description", o.description)
                        put("linkedChapterHint", o.linkedChapterHint)
                        put("payoffTarget", o.payoffTarget)
                        put("isResolved", o.isResolved)
                        put("sortOrder", o.sortOrder)
                        put("canonStatus", o.canonStatus)
                    })
                }
            })
            put("timelineEvents", JSONArray().apply {
                timeline.forEach { t ->
                    put(JSONObject().apply {
                        put("novelId", t.novelId)
                        put("title", t.title)
                        put("storyDateLabel", t.storyDateLabel)
                        put("description", t.description)
                        put("chapterReference", t.chapterReference)
                        put("sequenceIndex", t.sequenceIndex)
                        put("participants", t.participants)
                        put("location", t.location)
                        put("canonStatus", t.canonStatus)
                    })
                }
            })
            put("relationships", JSONArray().apply {
                relations.forEach { r ->
                    put(JSONObject().apply {
                        put("novelId", r.novelId)
                        put("sourceType", r.sourceType)
                        put("sourceName", r.sourceName)
                        put("relationLabel", r.relationLabel)
                        put("targetType", r.targetType)
                        put("targetName", r.targetName)
                        put("description", r.description)
                        put("canonStatus", r.canonStatus)
                    })
                }
            })
            if (profile != null) {
                put("authorProfile", JSONObject().apply {
                    put("penName", profile.penName)
                    put("bio", profile.bio)
                    put("preferredGenres", profile.preferredGenres)
                    put("writingGoals", profile.writingGoals)
                    put("prosePreferences", profile.prosePreferences)
                    put("craftNotes", profile.craftNotes)
                    put("dailyWordTarget", profile.dailyWordTarget)
                })
            }
            put("writingSamples", JSONArray().apply {
                samples.forEach { s ->
                    put(JSONObject().apply {
                        put("title", s.title)
                        put("excerpt", s.excerpt)
                        put("observation", s.observation)
                        put("styleTags", s.styleTags)
                        put("wordCount", s.wordCount)
                        put("createdAt", s.createdAt)
                    })
                }
            })
            put("customReferences", JSONArray().apply {
                customRefs.forEach { ref ->
                    put(JSONObject().apply {
                        put("title", ref.title)
                        put("category", ref.category)
                        put("content", ref.content)
                        put("examplePrinciple", ref.examplePrinciple)
                        put("personalNotes", ref.personalNotes)
                        put("isBookmarked", ref.isBookmarked)
                        put("isCustom", ref.isCustom)
                    })
                }
            })
            put("research", JSONArray().apply {
                research.forEach { res ->
                    put(JSONObject().apply {
                        put("novelId", res.novelId)
                        put("collection", res.collection)
                        put("title", res.title)
                        put("sourceUrl", res.sourceUrl)
                        put("summary", res.summary)
                        put("tags", res.tags)
                        put("notes", res.notes)
                        put("snapshotText", res.snapshotText)
                        put("isVerified", res.isVerified)
                    })
                }
            })
            put("sessions", JSONArray().apply {
                sessions.forEach { s ->
                    put(JSONObject().apply {
                        put("dateKey", s.dateKey)
                        put("wordsAdded", s.wordsAdded)
                        put("durationSeconds", s.durationSeconds)
                        put("createdAt", s.createdAt)
                    })
                }
            })
        }

        val dataBytes = dataObj.toString(2).toByteArray(Charsets.UTF_8)
        val sha256 = sha256Hex(dataBytes)
        val totalItems = novels.size + chapters.size + characters.size + worldEntries.size +
            powerSystems.size + outlines.size + timeline.size + relations.size +
            (if (profile != null) 1 else 0) +
            samples.size + customRefs.size + research.size + sessions.size

        val manifestObj = JSONObject().apply {
            put("app", "GRANDMASTER STUDIO by VOIDQUILL")
            put("schemaVersion", SCHEMA_VERSION)
            put("createdAt", System.currentTimeMillis())
            put("scope", if (selectedNovelIds == null) "FULL" else "SELECTIVE")
            put("dataSha256", sha256)
            put("itemCount", totalItems)
        }

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry(MANIFEST_ENTRY))
            zos.write(manifestObj.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry(DATA_ENTRY))
            zos.write(dataBytes)
            zos.closeEntry()

            coverEntries.forEach { (name, bytes) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        val zipBytes = baos.toByteArray()
        zipBytes to BackupExportResult(fileName, zipBytes.size.toLong(), sha256, totalItems)
    }

    suspend fun readBytesFromUri(uri: Uri): ByteArray = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Could not open backup archive.")
        input.use { it.readBytes() }
    }

    suspend fun inspectBackup(zipBytes: ByteArray): BackupPreview = withContext(Dispatchers.IO) {
        val extracted = extractZip(zipBytes)
        val manifestBytes = extracted[MANIFEST_ENTRY]
            ?: throw IllegalArgumentException("Invalid backup: missing manifest.json")
        val dataBytes = extracted[DATA_ENTRY]
            ?: throw IllegalArgumentException("Invalid backup: missing data.json")

        val manifest = JSONObject(String(manifestBytes, Charsets.UTF_8))
        val data = JSONObject(String(dataBytes, Charsets.UTF_8))
        val expectedSha = manifest.optString("dataSha256", "")
        val actualSha = sha256Hex(dataBytes)
        val valid = expectedSha.isNotBlank() && expectedSha.equals(actualSha, ignoreCase = true)

        val novelsArr = data.optJSONArray("novels") ?: JSONArray()
        val titles = (0 until novelsArr.length()).map { novelsArr.getJSONObject(it).optString("title", "Untitled") }
        val existingTitles = db.novelDao().getAllNovelsOnce().map { it.title.lowercase() }.toSet()
        val conflicts = titles.filter { it.lowercase() in existingTitles }

        BackupPreview(
            schemaVersion = manifest.optInt("schemaVersion", 0),
            createdAt = manifest.optLong("createdAt", 0L),
            scope = manifest.optString("scope", "FULL"),
            sha256Valid = valid,
            computedSha256 = actualSha,
            novelTitles = titles,
            chapterCount = data.optJSONArray("chapters")?.length() ?: 0,
            characterCount = data.optJSONArray("characters")?.length() ?: 0,
            worldEntryCount = data.optJSONArray("worldEntries")?.length() ?: 0,
            outlineCount = data.optJSONArray("outlines")?.length() ?: 0,
            hasAuthorProfile = data.has("authorProfile"),
            conflictingTitles = conflicts,
            warningMessage = if (!valid) "SHA-256 checksum mismatch! Archive may be corrupted or modified." else null
        )
    }

    suspend fun restoreBackup(
        zipBytes: ByteArray,
        fileName: String,
        strategy: RestoreConflictStrategy
    ): Int = withContext(Dispatchers.IO) {
        val extracted = extractZip(zipBytes)
        val manifestBytes = extracted[MANIFEST_ENTRY] ?: throw IllegalArgumentException("Missing manifest.json")
        val dataBytes = extracted[DATA_ENTRY] ?: throw IllegalArgumentException("Missing data.json")

        val manifest = JSONObject(String(manifestBytes, Charsets.UTF_8))
        val expectedSha = manifest.optString("dataSha256", "")
        val actualSha = sha256Hex(dataBytes)
        if (expectedSha.isNotBlank() && !expectedSha.equals(actualSha, ignoreCase = true)) {
            throw SecurityException("Integrity check failed: SHA-256 checksum does not match manifest.")
        }

        val data = JSONObject(String(dataBytes, Charsets.UTF_8))
        var importedCount = 0

        db.withTransaction {
            val novelDao = db.novelDao()
            val chapterDao = db.chapterDao()
            val vaultDao = db.storyVaultDao()
            val authorDao = db.authorDao()

            val existingByTitle = novelDao.getAllNovelsOnce().associateBy { it.title.lowercase() }
            val novelIdMap = mutableMapOf<Long, Long>()

            val coversDir = File(context.filesDir, "restored_covers").apply { mkdirs() }
            val novelsArr = data.optJSONArray("novels") ?: JSONArray()
            for (i in 0 until novelsArr.length()) {
                val obj = novelsArr.getJSONObject(i)
                val oldId = obj.optLong("id", -1L)
                val originalTitle = obj.optString("title", "Untitled Novel")
                val existing = existingByTitle[originalTitle.lowercase()]

                val finalTitle = when {
                    existing == null -> originalTitle
                    strategy == RestoreConflictStrategy.SKIP_EXISTING -> continue
                    strategy == RestoreConflictStrategy.REPLACE_MATCHING -> {
                        novelDao.deleteNovelById(existing.id)
                        originalTitle
                    }
                    else -> "$originalTitle (Restored)"
                }

                var restoredCoverPath = ""
                val coverEntry = obj.optString("coverEntry", "")
                if (coverEntry.isNotBlank() && extracted.containsKey(coverEntry)) {
                    val safeName = "cover_${System.currentTimeMillis()}_${File(coverEntry).name}"
                    val dest = File(coversDir, safeName)
                    dest.writeBytes(extracted.getValue(coverEntry))
                    restoredCoverPath = dest.absolutePath
                }

                val newId = novelDao.insertNovel(
                    NovelEntity(
                        title = finalTitle,
                        subtitle = obj.optString("subtitle", ""),
                        genre = obj.optString("genre", "Fiction"),
                        status = obj.optString("status", "ACTIVE"),
                        synopsis = obj.optString("synopsis", ""),
                        targetWordCount = obj.optInt("targetWordCount", 80000),
                        coverUri = restoredCoverPath,
                        tags = obj.optString("tags", ""),
                        authorNotes = obj.optString("authorNotes", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                novelIdMap[oldId] = newId
                importedCount++
            }

            val chaptersArr = data.optJSONArray("chapters") ?: JSONArray()
            for (i in 0 until chaptersArr.length()) {
                val obj = chaptersArr.getJSONObject(i)
                val newNovelId = novelIdMap[obj.optLong("novelId", -1L)] ?: continue
                val content = obj.optString("content", "")
                chapterDao.insertChapter(
                    ChapterEntity(
                        novelId = newNovelId,
                        title = obj.optString("title", "Chapter"),
                        content = content,
                        summary = obj.optString("summary", ""),
                        status = obj.optString("status", "DRAFT"),
                        sortOrder = obj.optInt("sortOrder", i),
                        wordCount = TextMetrics.countWords(content),
                        charCount = content.length,
                        readingProgress = obj.optDouble("readingProgress", 0.0).toFloat(),
                        notes = obj.optString("notes", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }

            val charsArr = data.optJSONArray("characters") ?: JSONArray()
            for (i in 0 until charsArr.length()) {
                val obj = charsArr.getJSONObject(i)
                val newNovelId = novelIdMap[obj.optLong("novelId", -1L)] ?: continue
                vaultDao.upsertCharacter(
                    CharacterEntity(
                        novelId = newNovelId,
                        name = obj.optString("name", "Unnamed"),
                        aliases = obj.optString("aliases", ""),
                        role = obj.optString("role", "Character"),
                        description = obj.optString("description", ""),
                        appearance = obj.optString("appearance", ""),
                        personality = obj.optString("personality", ""),
                        motivation = obj.optString("motivation", ""),
                        background = obj.optString("background", ""),
                        abilities = obj.optString("abilities", ""),
                        strengths = obj.optString("strengths", ""),
                        weaknesses = obj.optString("weaknesses", ""),
                        developmentArc = obj.optString("developmentArc", ""),
                        firstAppearance = obj.optString("firstAppearance", ""),
                        importantEvents = obj.optString("importantEvents", ""),
                        notes = obj.optString("notes", ""),
                        canonStatus = obj.optString("canonStatus", "CONFIRMED_CANON")
                    )
                )
                importedCount++
            }

            val worldArr = data.optJSONArray("worldEntries") ?: JSONArray()
            for (i in 0 until worldArr.length()) {
                val obj = worldArr.getJSONObject(i)
                val newNovelId = novelIdMap[obj.optLong("novelId", -1L)] ?: continue
                vaultDao.upsertWorldEntry(
                    WorldEntryEntity(
                        novelId = newNovelId,
                        name = obj.optString("name", "Entry"),
                        category = obj.optString("category", "Location"),
                        summary = obj.optString("summary", ""),
                        details = obj.optString("details", ""),
                        lawsAndCustoms = obj.optString("lawsAndCustoms", ""),
                        history = obj.optString("history", ""),
                        geography = obj.optString("geography", ""),
                        notes = obj.optString("notes", ""),
                        canonStatus = obj.optString("canonStatus", "CONFIRMED_CANON")
                    )
                )
                importedCount++
            }

            val psArr = data.optJSONArray("powerSystems") ?: JSONArray()
            for (i in 0 until psArr.length()) {
                val obj = psArr.getJSONObject(i)
                val newNovelId = novelIdMap[obj.optLong("novelId", -1L)] ?: continue
                vaultDao.upsertPowerSystem(
                    PowerSystemEntity(
                        novelId = newNovelId,
                        name = obj.optString("name", "System"),
                        systemType = obj.optString("systemType", "Custom"),
                        overview = obj.optString("overview", ""),
                        tiersAndRealms = obj.optString("tiersAndRealms", ""),
                        abilitiesAndTechniques = obj.optString("abilitiesAndTechniques", ""),
                        restrictions = obj.optString("restrictions", ""),
                        advancementRequirements = obj.optString("advancementRequirements", ""),
                        notes = obj.optString("notes", ""),
                        canonStatus = obj.optString("canonStatus", "CONFIRMED_CANON")
                    )
                )
                importedCount++
            }

            val outlinesArr = data.optJSONArray("outlines") ?: JSONArray()
            for (i in 0 until outlinesArr.length()) {
                val obj = outlinesArr.getJSONObject(i)
                val newNovelId = novelIdMap[obj.optLong("novelId", -1L)] ?: continue
                vaultDao.upsertOutline(
                    OutlineItemEntity(
                        novelId = newNovelId,
                        title = obj.optString("title", "Outline"),
                        category = obj.optString("category", "Main Plot"),
                        description = obj.optString("description", ""),
                        linkedChapterHint = obj.optString("linkedChapterHint", ""),
                        payoffTarget = obj.optString("payoffTarget", ""),
                        isResolved = obj.optBoolean("isResolved", false),
                        sortOrder = obj.optInt("sortOrder", i),
                        canonStatus = obj.optString("canonStatus", "CONFIRMED_CANON")
                    )
                )
                importedCount++
            }

            val timelineArr = data.optJSONArray("timelineEvents") ?: JSONArray()
            for (i in 0 until timelineArr.length()) {
                val obj = timelineArr.getJSONObject(i)
                val newNovelId = novelIdMap[obj.optLong("novelId", -1L)] ?: continue
                vaultDao.upsertTimelineEvent(
                    TimelineEventEntity(
                        novelId = newNovelId,
                        title = obj.optString("title", "Event"),
                        storyDateLabel = obj.optString("storyDateLabel", ""),
                        description = obj.optString("description", ""),
                        chapterReference = obj.optString("chapterReference", ""),
                        sequenceIndex = obj.optInt("sequenceIndex", i),
                        participants = obj.optString("participants", ""),
                        location = obj.optString("location", ""),
                        canonStatus = obj.optString("canonStatus", "CONFIRMED_CANON")
                    )
                )
                importedCount++
            }

            val relArr = data.optJSONArray("relationships") ?: JSONArray()
            for (i in 0 until relArr.length()) {
                val obj = relArr.getJSONObject(i)
                val newNovelId = novelIdMap[obj.optLong("novelId", -1L)] ?: continue
                vaultDao.upsertRelationship(
                    StoryRelationshipEntity(
                        novelId = newNovelId,
                        sourceType = obj.optString("sourceType", "Character"),
                        sourceName = obj.optString("sourceName", ""),
                        relationLabel = obj.optString("relationLabel", "connected to"),
                        targetType = obj.optString("targetType", "Character"),
                        targetName = obj.optString("targetName", ""),
                        description = obj.optString("description", ""),
                        canonStatus = obj.optString("canonStatus", "CONFIRMED_CANON")
                    )
                )
                importedCount++
            }

            if (data.has("authorProfile")) {
                val p = data.getJSONObject("authorProfile")
                authorDao.upsertProfile(
                    AuthorProfileEntity(
                        id = 1,
                        penName = p.optString("penName", ""),
                        bio = p.optString("bio", ""),
                        preferredGenres = p.optString("preferredGenres", ""),
                        writingGoals = p.optString("writingGoals", ""),
                        prosePreferences = p.optString("prosePreferences", ""),
                        craftNotes = p.optString("craftNotes", ""),
                        dailyWordTarget = p.optInt("dailyWordTarget", 1000)
                    )
                )
                importedCount++
            }

            val samplesArr = data.optJSONArray("writingSamples") ?: JSONArray()
            for (i in 0 until samplesArr.length()) {
                val obj = samplesArr.getJSONObject(i)
                authorDao.upsertWritingSample(
                    WritingSampleEntity(
                        title = obj.optString("title", "Sample"),
                        excerpt = obj.optString("excerpt", ""),
                        observation = obj.optString("observation", ""),
                        styleTags = obj.optString("styleTags", ""),
                        wordCount = obj.optInt("wordCount", 0),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }

            val refsArr = data.optJSONArray("customReferences") ?: JSONArray()
            for (i in 0 until refsArr.length()) {
                val obj = refsArr.getJSONObject(i)
                if (obj.optBoolean("isCustom", false)) {
                    authorDao.upsertReference(
                        ReferenceEntryEntity(
                            title = obj.optString("title", "Note"),
                            category = obj.optString("category", "Prose"),
                            content = obj.optString("content", ""),
                            examplePrinciple = obj.optString("examplePrinciple", ""),
                            personalNotes = obj.optString("personalNotes", ""),
                            isBookmarked = obj.optBoolean("isBookmarked", false),
                            isCustom = true
                        )
                    )
                    importedCount++
                }
            }

            val researchArr = data.optJSONArray("research") ?: JSONArray()
            for (i in 0 until researchArr.length()) {
                val obj = researchArr.getJSONObject(i)
                val oldN = obj.optLong("novelId", 0L)
                val mappedN = if (oldN == 0L) 0L else novelIdMap[oldN] ?: 0L
                authorDao.upsertResearch(
                    ResearchEntryEntity(
                        novelId = mappedN,
                        collection = obj.optString("collection", "General"),
                        title = obj.optString("title", "Source"),
                        sourceUrl = obj.optString("sourceUrl", ""),
                        summary = obj.optString("summary", ""),
                        tags = obj.optString("tags", ""),
                        notes = obj.optString("notes", ""),
                        snapshotText = obj.optString("snapshotText", ""),
                        isVerified = obj.optBoolean("isVerified", false)
                    )
                )
                importedCount++
            }

            val sessionsArr = data.optJSONArray("sessions") ?: JSONArray()
            for (i in 0 until sessionsArr.length()) {
                val obj = sessionsArr.getJSONObject(i)
                authorDao.insertSession(
                    WritingSessionEntity(
                        dateKey = obj.optString("dateKey", TextMetrics.todayKey()),
                        wordsAdded = obj.optInt("wordsAdded", 0),
                        durationSeconds = obj.optLong("durationSeconds", 0L),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }

            authorDao.insertBackupHistory(
                BackupHistoryEntity(
                    fileName = fileName,
                    scope = manifest.optString("scope", "FULL"),
                    includedNovels = "${novelIdMap.size} imported (${strategy.label})",
                    sizeBytes = zipBytes.size.toLong(),
                    sha256Checksum = actualSha,
                    itemCount = importedCount,
                    direction = "RESTORE",
                    status = "VERIFIED"
                )
            )
        }
        importedCount
    }

    private fun extractZip(zipBytes: ByteArray): Map<String, ByteArray> {
        val entries = mutableMapOf<String, ByteArray>()
        var totalSize = 0L
        val maxTotalBytes = 64L * 1024L * 1024L
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val safeName = entry.name
                    if (safeName.contains("..")) {
                        throw SecurityException("Unsafe archive path rejected.")
                    }
                    val buffer = ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var read = zis.read(chunk)
                    while (read != -1) {
                        totalSize += read
                        if (totalSize > maxTotalBytes) {
                            throw IllegalArgumentException("Backup archive exceeds safety limit (64 MB).")
                        }
                        buffer.write(chunk, 0, read)
                        read = zis.read(chunk)
                    }
                    entries[safeName] = buffer.toByteArray()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return entries
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}

package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.AiGateway
import com.example.ai.AiRepository
import com.example.ai.AiRequest
import com.example.ai.AiRole
import com.example.ai.ConsentRequiredException
import com.example.data.db.CharacterEntity
import com.example.data.db.GrandmasterDatabase
import com.example.data.prefs.StudioPreferences
import com.example.data.repository.BackupRepository
import com.example.data.repository.NovelRepository
import com.example.data.repository.RestoreConflictStrategy
import com.example.data.repository.StoryVaultRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GrandmasterRobolectricTest {
    private lateinit var context: Context
    private lateinit var db: GrandmasterDatabase
    private lateinit var novelRepo: NovelRepository
    private lateinit var vaultRepo: StoryVaultRepository
    private lateinit var backupRepo: BackupRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, GrandmasterDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        novelRepo = NovelRepository(db)
        vaultRepo = StoryVaultRepository(db.storyVaultDao())
        backupRepo = BackupRepository(context, db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appName_matchesBrandIdentity() {
        assertEquals("Grandmaster Studio", context.getString(R.string.app_name))
    }

    @Test
    fun autosave_snapshots_and_recoveryBin_preserveManuscripts() = runBlocking {
        val novelId = novelRepo.createNovel("Chronicles of Ash", genre = "Fantasy")
        val chapterId = novelRepo.createChapter(novelId, "Prologue", "Initial words here.")
        val savedWords = novelRepo.saveChapterContent(chapterId, "Revised manuscript with extra depth and pacing.", createSnapshot = true, snapshotReason = "MANUAL")
        assertEquals(7, savedWords)

        val snaps = novelRepo.observeSnapshots(chapterId).first()
        assertEquals(1, snaps.size)

        novelRepo.deleteChapterWithRecovery(chapterId)
        assertTrue(novelRepo.getChaptersOnce(novelId).isEmpty())

        val bin = novelRepo.observeDeletedItems().first()
        assertEquals(1, bin.size)
        val restoredId = novelRepo.restoreDeletedChapter(bin.first())
        assertNotNull(restoredId)
        assertEquals(1, novelRepo.getChaptersOnce(novelId).size)
        assertEquals("Revised manuscript with extra depth and pacing.", novelRepo.getChapterOnce(restoredId!!)?.content)
    }

    @Test
    fun storyVault_enforcesNovelIsolation() = runBlocking {
        val novelA = novelRepo.createNovel("Novel Alpha")
        val novelB = novelRepo.createNovel("Novel Beta")
        vaultRepo.saveCharacter(CharacterEntity(novelId = novelA, name = "Elena"))
        vaultRepo.saveCharacter(CharacterEntity(novelId = novelB, name = "Darius"))

        assertEquals(listOf("Elena"), vaultRepo.observeCharacters(novelA).first().map { it.name })
        assertEquals(listOf("Darius"), vaultRepo.observeCharacters(novelB).first().map { it.name })
    }

    @Test
    fun backupAndRestore_verifiesSha256_andRespectsKeepBoth() = runBlocking {
        val novelId = novelRepo.createNovel("Void Ledger", synopsis = "A mystery.")
        novelRepo.createChapter(novelId, "Chapter 1", "One two three four five.")
        vaultRepo.saveCharacter(CharacterEntity(novelId = novelId, name = "Lin"))

        val (zipBytes, result) = backupRepo.buildBackupZip("test.zip")
        assertTrue(result.itemCount >= 3)

        val preview = backupRepo.inspectBackup(zipBytes)
        assertTrue(preview.sha256Valid)
        assertEquals(listOf("Void Ledger"), preview.novelTitles)
        assertEquals(listOf("Void Ledger"), preview.conflictingTitles)

        // Restore with KEEP_BOTH must never silently overwrite existing novel
        val restoredCount = backupRepo.restoreBackup(zipBytes, "test.zip", RestoreConflictStrategy.KEEP_BOTH)
        assertTrue(restoredCount >= 3)
        val titles = novelRepo.observeAllNovels().first().map { it.title }
        assertTrue(titles.contains("Void Ledger"))
        assertTrue(titles.contains("Void Ledger (Restored)"))
    }

    @Test
    fun backupInspect_detectsTamperedZip() = runBlocking {
        val novelId = novelRepo.createNovel("Tamper Test")
        novelRepo.createChapter(novelId, "Ch 1", "Secret text.")
        val (zipBytes, _) = backupRepo.buildBackupZip()
        val tampered = zipBytes.copyOf()
        // Corrupt a byte inside the payload area
        val idx = tampered.size / 2
        tampered[idx] = (tampered[idx].toInt() xor 0xFF).toByte()
        val threw = try {
            val preview = backupRepo.inspectBackup(tampered)
            !preview.sha256Valid
        } catch (_: Exception) {
            true
        }
        assertTrue("Tampered archive must fail integrity verification", threw)
    }

    @Test
    fun aiRepository_blocksCallsWhenCloudAiOffOrConsentMissing() = runBlocking {
        val prefs = StudioPreferences(context)
        prefs.setCloudAiEnabled(false)
        var gatewayCalled = false
        val fakeGateway = object : AiGateway {
            override val providerName = "Test"
            override val modelLabel = "test-model"
            override fun streamResponse(request: AiRequest): Flow<String> {
                gatewayCalled = true
                return flowOf("Should never run")
            }
        }
        val repo = AiRepository(prefs, fakeGateway)

        // Blocked while master switch OFF
        val blockedOff = try {
            repo.streamWithConsent(AiRequest(AiRole.ARCHIVIST, "Hi", explicitPerRequestConsent = true)).first()
            false
        } catch (_: ConsentRequiredException) {
            true
        }
        assertTrue(blockedOff)
        assertFalse(gatewayCalled)

        // Blocked when master switch ON but per-request consent missing
        prefs.setCloudAiEnabled(true)
        val blockedPerRequest = try {
            repo.streamWithConsent(AiRequest(AiRole.ARCHIVIST, "Hi", explicitPerRequestConsent = false)).first()
            false
        } catch (_: ConsentRequiredException) {
            true
        }
        assertTrue(blockedPerRequest)
        assertFalse(gatewayCalled)
    }

    @Test
    fun backupAndRestore_fullRoundTrip_preservesAllVaultAndAuthorData() = runBlocking {
        val novelId = novelRepo.createNovel("Obsidian Crown", subtitle = "Book I", genre = "Fantasy", synopsis = "Full test")
        val chapterId = novelRepo.createChapter(novelId, "Ch 1", "Mu Xuan stepped beneath the burning arch.")
        novelRepo.saveChapterContent(chapterId, "Mu Xuan stepped beneath the burning arch with quiet resolve.", createSnapshot = true)

        vaultRepo.saveCharacter(CharacterEntity(novelId = novelId, name = "Mu Xuan", aliases = "Ash Archivist", role = "Protagonist", motivation = "Protect the vault"))
        vaultRepo.saveWorldEntry(com.example.data.db.WorldEntryEntity(novelId = novelId, name = "Iron Spire", category = "Location", summary = "Ancient watchtower"))
        vaultRepo.savePowerSystem(com.example.data.db.PowerSystemEntity(novelId = novelId, name = "Ember Seal", systemType = "Custom", tiersAndRealms = "Spark -> Flame -> Crown"))
        vaultRepo.saveOutline(com.example.data.db.OutlineItemEntity(novelId = novelId, title = "Cracked Sigil", category = "Foreshadowing", description = "Hinted in Ch 1"))
        vaultRepo.saveTimelineEvent(com.example.data.db.TimelineEventEntity(novelId = novelId, title = "Gate Fall", storyDateLabel = "Year 1", location = "Iron Spire"))
        vaultRepo.saveRelationship(com.example.data.db.StoryRelationshipEntity(novelId = novelId, sourceType = "Character", sourceName = "Mu Xuan", relationLabel = "guards", targetType = "Location", targetName = "Iron Spire"))

        val authorRepo = com.example.data.repository.AuthorRepository(db.authorDao())
        authorRepo.saveProfile(com.example.data.db.AuthorProfileEntity(penName = "VOIDQUILL", bio = "Author", dailyWordTarget = 1500))
        authorRepo.saveWritingSample(com.example.data.db.WritingSampleEntity(title = "Sample 1", excerpt = "Lantern oil trembled in the wind."))
        authorRepo.saveResearch(com.example.data.db.ResearchEntryEntity(novelId = novelId, collection = "Architecture", title = "Citadel Doors", summary = "Iron bands"))
        authorRepo.logWritingSession(novelId, chapterId, wordsAdded = 250, durationSeconds = 600L)

        val (zipBytes, exportRes) = backupRepo.buildBackupZip("full_roundtrip.zip")
        assertTrue(exportRes.itemCount >= 12)

        // Wipe DB completely to verify true restoration from ZIP alone
        db.clearAllTables()
        assertTrue(novelRepo.observeAllNovels().first().isEmpty())

        val restoredCount = backupRepo.restoreBackup(zipBytes, "full_roundtrip.zip", RestoreConflictStrategy.KEEP_BOTH)
        assertTrue(restoredCount >= 12)

        val restoredNovel = novelRepo.observeAllNovels().first().single()
        assertEquals("Obsidian Crown", restoredNovel.title)
        assertEquals(1, novelRepo.getChaptersOnce(restoredNovel.id).size)
        assertEquals("Mu Xuan", vaultRepo.observeCharacters(restoredNovel.id).first().single().name)
        assertEquals("Iron Spire", vaultRepo.observeWorldEntries(restoredNovel.id).first().single().name)
        assertEquals("Ember Seal", vaultRepo.observePowerSystems(restoredNovel.id).first().single().name)
        assertEquals("Cracked Sigil", vaultRepo.observeOutlines(restoredNovel.id).first().single().title)
        assertEquals("Gate Fall", vaultRepo.observeTimelineEvents(restoredNovel.id).first().single().title)
        assertEquals("guards", vaultRepo.observeRelationships(restoredNovel.id).first().single().relationLabel)
        assertEquals("VOIDQUILL", authorRepo.profile.first()?.penName)
        assertEquals(1, authorRepo.writingSamples.first().size)
        assertEquals(1, authorRepo.research.first().size)
        assertEquals(250, authorRepo.productivitySummary.first().totalWordsLogged)

        // Test SKIP_EXISTING leaves count at 1
        backupRepo.restoreBackup(zipBytes, "full_roundtrip.zip", RestoreConflictStrategy.SKIP_EXISTING)
        assertEquals(1, novelRepo.observeAllNovels().first().size)

        // Test REPLACE_MATCHING replaces cleanly without duplicating
        backupRepo.restoreBackup(zipBytes, "full_roundtrip.zip", RestoreConflictStrategy.REPLACE_MATCHING)
        assertEquals(1, novelRepo.observeAllNovels().first().size)
    }
}

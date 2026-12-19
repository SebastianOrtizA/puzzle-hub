package app.puzzles.data

import app.puzzles.data.stats.DifficultyRow
import app.puzzles.data.stats.GameResult
import app.puzzles.data.stats.GameResultDao
import app.puzzles.data.stats.StatsRepository
import app.puzzles.data.stats.SummaryRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private class FakeDao : GameResultDao {
    val rows = mutableListOf<GameResult>()
    override suspend fun insert(result: GameResult) {
        rows += result.copy(id = rows.size + 1L)
    }
    override suspend fun insertAll(results: List<GameResult>) = results.forEach { insert(it) }
    override suspend fun all(): List<GameResult> = rows.toList()
    override fun observeSummary(gameId: String, difficulty: String): Flow<SummaryRow> = emptyFlow()
    override fun observeByDifficulty(gameId: String): Flow<List<DifficultyRow>> = emptyFlow()
    override fun observeDailyWinDays(gameId: String): Flow<List<Long>> = emptyFlow()
    override suspend fun dailyWinsOn(gameId: String, epochDay: Long): Int = 0
    override suspend fun clear() = rows.clear()
}

class BackupTest {
    private val win = BackupResult("sudoku", "medium", daily = true, won = true, durationMs = 61_000, epochDay = 20_000)
    private val loss = BackupResult("merge", "4x4", daily = false, won = false, durationMs = 5_000, epochDay = 20_001, score = 1234)

    private fun zipOf(name: String, text: String): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { it.putNextEntry(ZipEntry(name)); it.write(text.toByteArray()); it.closeEntry() }
        return out.toByteArray()
    }

    @Test fun codecRoundTrip() {
        val settings = Settings(theme = ThemeMode.DARK, haptics = false, helpSeen = setOf("mines"))
        val out = ByteArrayOutputStream()
        BackupCodec.write(out, Backup(results = listOf(win, loss), settings = settings))
        val back = BackupCodec.read(ByteArrayInputStream(out.toByteArray()))
        assertEquals(listOf(win, loss), back.results)
        assertEquals(settings, back.settings)
    }

    @Test fun unknownFieldsAndUnknownThemeAreTolerated() {
        val text = """{"format":1,"future":1,"results":[],"settings":{"theme":"PURPLE","haptics":false}}"""
        val back = BackupCodec.read(ByteArrayInputStream(zipOf(Backup.ENTRY, text)))
        assertEquals(Settings(theme = ThemeMode.SYSTEM, haptics = false), back.settings)
    }

    @Test fun rejectsNewerFormat() {
        assertFailsWith<BackupException> { BackupCodec.read(ByteArrayInputStream(zipOf(Backup.ENTRY, """{"format":2}"""))) }
    }

    @Test fun rejectsNonBackups() {
        assertFailsWith<BackupException> { BackupCodec.read(ByteArrayInputStream("not a zip".toByteArray())) }
        assertFailsWith<BackupException> { BackupCodec.read(ByteArrayInputStream(zipOf("other.txt", "{}"))) }
        assertFailsWith<BackupException> { BackupCodec.read(ByteArrayInputStream(zipOf(Backup.ENTRY, "{broken"))) }
    }

    @Test fun missingResultsCountsEqualResultsOneByOne() {
        assertEquals(listOf(win), missingResults(listOf(win), listOf(win, win)))
        assertEquals(listOf(loss), missingResults(listOf(win), listOf(win, loss)))
        assertEquals(emptyList(), missingResults(listOf(win, loss), listOf(loss, win)))
    }

    @Test fun exportThenImportIntoAnotherDeviceThenAgainAddsNothing() = runBlocking {
        val sourceDao = FakeDao()
        val source = StatsRepository(sourceDao)
        val sourceSettings = SettingsRepository(MemoryStore())
        sourceSettings.setTheme(ThemeMode.LIGHT)
        source.record(GameResult(0, "sudoku", "medium", true, true, 61_000, 20_000))
        source.record(GameResult(0, "merge", "4x4", false, false, 5_000, 20_001, 1234))
        val file = ByteArrayOutputStream().also { BackupService(source, sourceSettings).export(it) }.toByteArray()

        val targetDao = FakeDao()
        val targetSettings = SettingsRepository(MemoryStore())
        val target = BackupService(StatsRepository(targetDao), targetSettings)
        assertEquals(ImportReport(2, true), target.import(ByteArrayInputStream(file)))
        assertEquals(sourceDao.rows.map { it.copy(id = 0) }, targetDao.rows.map { it.copy(id = 0) })
        assertEquals(ThemeMode.LIGHT, targetSettings.settings.first().theme)
        assertEquals(ImportReport(0, true), target.import(ByteArrayInputStream(file)))
        assertEquals(2, targetDao.rows.size)
    }
}

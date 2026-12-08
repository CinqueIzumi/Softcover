package nl.rhaydus.softcover.core.personal.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import nl.rhaydus.softcover.core.database.model.JournalSyncStateEntity
import nl.rhaydus.softcover.core.domain.model.JournalSyncMode
import nl.rhaydus.softcover.core.personal.data.datasource.ReadingJournalHistoryLocalDataSource
import nl.rhaydus.softcover.core.personal.data.datasource.ReadingJournalHistoryRemoteDataSource
import nl.rhaydus.softcover.core.personal.data.mapper.toReadingJournalEntry
import nl.rhaydus.softcover.core.personal.domain.model.ReadingJournalEntry
import nl.rhaydus.softcover.core.personal.domain.repository.ReadingJournalHistoryRepository
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

internal class ReadingJournalHistoryRepositoryImpl(
    private val readingJournalHistoryRemoteDataSource: ReadingJournalHistoryRemoteDataSource,
    private val readingJournalHistoryLocalDataSource: ReadingJournalHistoryLocalDataSource,
    private val clock: Clock,
) : ReadingJournalHistoryRepository {
    private val syncMutex = Mutex()

    override fun observeReadingJournalHistory(bookId: Int): Flow<List<ReadingJournalEntry>> =
        readingJournalHistoryLocalDataSource.observeByBookId(bookId = bookId).map { entities ->
            val timeZone = TimeZone.currentSystemDefault()

            entities.map { it.toReadingJournalEntry(timeZone = timeZone) }
        }

    override suspend fun syncReadingJournal(mode: JournalSyncMode) = syncMutex.withLock {
        val nowEpochMillis = clock.now().toEpochMilliseconds()
        val syncState = readingJournalHistoryLocalDataSource.getSyncState()

        val fullPassDue = syncState == null ||
            nowEpochMillis - syncState.lastFullPassAtEpochMillis > FULL_PASS_INTERVAL.inWholeMilliseconds

        if (mode == JournalSyncMode.Full || fullPassDue) {
            val pull = readingJournalHistoryRemoteDataSource.getAllReadingJournalHistory()

            readingJournalHistoryLocalDataSource.replaceAllSynced(
                entities = pull.entities,
                syncState = JournalSyncStateEntity(
                    newestUpdatedAtEpochMillis = pull.newestUpdatedAtEpochMillis,
                    lastFullPassAtEpochMillis = nowEpochMillis,
                ),
            )
        } else {
            val lastSeenEpochMillis = syncState.newestUpdatedAtEpochMillis ?: syncState.lastFullPassAtEpochMillis

            val pull = readingJournalHistoryRemoteDataSource.getReadingJournalChanges(
                sinceEpochMillis = lastSeenEpochMillis - CHANGES_LOOK_BACK.inWholeMilliseconds,
            )

            readingJournalHistoryLocalDataSource.mergeSynced(
                entities = pull.entities,
                syncState = syncState.copy(
                    newestUpdatedAtEpochMillis = listOfNotNull(
                        syncState.newestUpdatedAtEpochMillis,
                        pull.newestUpdatedAtEpochMillis,
                    ).maxOrNull(),
                ),
            )
        }
    }
}

private val FULL_PASS_INTERVAL = 7.days

private val CHANGES_LOOK_BACK = 1.hours

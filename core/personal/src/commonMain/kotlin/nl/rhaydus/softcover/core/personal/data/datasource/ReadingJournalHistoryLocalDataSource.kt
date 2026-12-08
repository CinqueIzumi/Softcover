package nl.rhaydus.softcover.core.personal.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.dao.ProgressHistoryDao
import nl.rhaydus.softcover.core.database.model.JournalSyncStateEntity
import nl.rhaydus.softcover.core.database.model.ProgressHistoryEntity

interface ReadingJournalHistoryLocalDataSource {
    fun observeByBookId(bookId: Int): Flow<List<ProgressHistoryEntity>>

    suspend fun getSyncState(): JournalSyncStateEntity?

    suspend fun replaceAllSynced(
        entities: List<ProgressHistoryEntity>,
        syncState: JournalSyncStateEntity,
    )

    suspend fun mergeSynced(
        entities: List<ProgressHistoryEntity>,
        syncState: JournalSyncStateEntity,
    )
}

internal class ReadingJournalHistoryLocalDataSourceImpl(
    private val dao: ProgressHistoryDao,
) : ReadingJournalHistoryLocalDataSource {
    override fun observeByBookId(bookId: Int): Flow<List<ProgressHistoryEntity>> =
        dao.observeByBookId(bookId = bookId)

    override suspend fun getSyncState(): JournalSyncStateEntity? = dao.getJournalSyncState()

    override suspend fun replaceAllSynced(
        entities: List<ProgressHistoryEntity>,
        syncState: JournalSyncStateEntity,
    ) = dao.replaceAllSynced(
        entities = entities,
        syncState = syncState,
    )

    override suspend fun mergeSynced(
        entities: List<ProgressHistoryEntity>,
        syncState: JournalSyncStateEntity,
    ) = dao.mergeSynced(
        entities = entities,
        syncState = syncState,
    )
}

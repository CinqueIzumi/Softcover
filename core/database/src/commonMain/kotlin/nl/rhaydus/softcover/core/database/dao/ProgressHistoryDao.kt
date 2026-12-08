package nl.rhaydus.softcover.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.model.JournalSyncStateEntity
import nl.rhaydus.softcover.core.database.model.ProgressHistoryEntity
import nl.rhaydus.softcover.core.database.model.ProgressUpdateRow

@Dao
interface ProgressHistoryDao {
    @Query("SELECT * FROM progress_history WHERE bookId = :bookId ORDER BY actionAtEpochMillis, localId")
    fun observeByBookId(bookId: Int): Flow<List<ProgressHistoryEntity>>

    @Query("SELECT bookId, actionAtEpochMillis, pages, pagesRead FROM progress_history ORDER BY actionAtEpochMillis, localId")
    fun observeAllUpdates(): Flow<List<ProgressUpdateRow>>

    @Insert
    suspend fun insert(entity: ProgressHistoryEntity): Long

    @Insert
    suspend fun insertAll(entities: List<ProgressHistoryEntity>)

    @Query("UPDATE progress_history SET pending = 0 WHERE localId = :localId")
    suspend fun markSynced(localId: Long)

    @Query("DELETE FROM progress_history WHERE localId = :localId")
    suspend fun deleteById(localId: Long)

    @Query("DELETE FROM progress_history WHERE pending = 0")
    suspend fun deleteAllSynced()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplaceByRemoteId(entities: List<ProgressHistoryEntity>)

    @Query("DELETE FROM progress_history WHERE pending = 0 AND remoteId IS NULL")
    suspend fun deleteSyncedWithoutRemoteId()

    @Query("SELECT * FROM journal_sync_state WHERE id = 0")
    suspend fun getJournalSyncState(): JournalSyncStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun storeJournalSyncState(syncState: JournalSyncStateEntity)

    @Transaction
    suspend fun replaceAllSynced(
        entities: List<ProgressHistoryEntity>,
        syncState: JournalSyncStateEntity,
    ) {
        deleteAllSynced()
        insertAll(entities = entities)
        storeJournalSyncState(syncState = syncState)
    }

    @Transaction
    suspend fun mergeSynced(
        entities: List<ProgressHistoryEntity>,
        syncState: JournalSyncStateEntity,
    ) {
        deleteSyncedWithoutRemoteId()
        insertOrReplaceByRemoteId(entities = entities)
        storeJournalSyncState(syncState = syncState)
    }
}

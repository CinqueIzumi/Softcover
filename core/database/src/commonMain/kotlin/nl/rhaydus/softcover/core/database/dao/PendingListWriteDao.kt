package nl.rhaydus.softcover.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import nl.rhaydus.softcover.core.database.model.PendingListWriteEntity

@Dao
interface PendingListWriteDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: PendingListWriteEntity)

    @Query("SELECT * FROM pending_list_writes ORDER BY enqueuedAt ASC, localId ASC")
    suspend fun getPending(): List<PendingListWriteEntity>

    @Query("SELECT COUNT(*) FROM pending_list_writes")
    suspend fun count(): Int

    @Query("DELETE FROM pending_list_writes WHERE localId = :localId")
    suspend fun delete(localId: Long)

    @Query("UPDATE pending_list_writes SET attempts = attempts + 1 WHERE localId = :localId")
    suspend fun incrementAttempts(localId: Long)
}

package nl.rhaydus.softcover.core.database.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "journal_sync_state")
data class JournalSyncStateEntity(
    @PrimaryKey
    val id: Int = 0,
    val newestUpdatedAtEpochMillis: Long?,
    val lastFullPassAtEpochMillis: Long,
)

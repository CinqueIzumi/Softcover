package nl.rhaydus.softcover.core.database.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(
    tableName = "reading_journals",
    indices = [Index(
        "userBookId",
        "event",
        "actionAt",
    )],
)
@Serializable
data class ReadingJournalEntity(
    @PrimaryKey(autoGenerate = true)
    val localId: Long = 0,
    val userBookId: Int,
    val event: String,
    val actionAt: String,
)

package nl.rhaydus.softcover.core.database.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "system_vibes")
data class SystemVibeEntity(
    @PrimaryKey val listKey: String,
    val title: String,
    val description: String?,
)

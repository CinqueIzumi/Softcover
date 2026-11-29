package nl.rhaydus.softcover.core.database.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recommenders",
    indices = [Index(
        value = ["nameKey"],
        unique = true,
    )],
)
data class RecommenderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nameKey: String,
    val note: String?,
)

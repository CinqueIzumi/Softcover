package nl.rhaydus.softcover.core.database.privaterecord.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recommenders",
    indices = [
        Index(
            value = ["userId", "nameKey"],
            unique = true,
        ),
    ],
)
data class PrivateRecommenderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Int,
    val name: String,
    val nameKey: String,
    val note: String?,
)

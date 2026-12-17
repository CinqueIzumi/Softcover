package nl.rhaydus.softcover.core.database.privaterecord.model

import androidx.room.Entity

/**
 * No foreign key to books: book rows are a pruned cache and traits must outlive them.
 *
 * @property updatedAt epoch milliseconds of the last save.
 */
@Entity(
    tableName = "book_traits",
    primaryKeys = ["userId", "bookId"],
)
data class PrivateBookTraitsEntity(
    val userId: Int,
    val bookId: Int,
    val pace: String? = null,
    val plotCharacterBalance: Int? = null,
    val likeable: String? = null,
    val believable: String? = null,
    val wellDeveloped: String? = null,
    val multiLayered: String? = null,
    val definedByFlaws: String? = null,
    val bipoc: String? = null,
    val lgbtq: String? = null,
    val writingStyle: String? = null,
    val vivid: Boolean = false,
    val poetic: Boolean = false,
    val unconventional: Boolean = false,
    val updatedAt: Long,
)

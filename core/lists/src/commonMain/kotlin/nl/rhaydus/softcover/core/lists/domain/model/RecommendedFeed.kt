package nl.rhaydus.softcover.core.lists.domain.model

import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.SystemVibeDetails

/**
 * @property isLoading True only until the first refresh settles while nothing is cached yet.
 * @property isPreparing True when there are no books, the feed is not loading and Hardcover is still generating the
 * vibe.
 * @property details Null until the vibe's details are first fetched or seeded.
 */
data class RecommendedFeed(
    val books: List<Book>,
    val isLoading: Boolean,
    val isPreparing: Boolean,
    val details: SystemVibeDetails?,
)

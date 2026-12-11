package nl.rhaydus.softcover.core.profile.domain.mapper

import nl.rhaydus.softcover.core.profile.domain.model.ReadDuration

/**
 * The read with the fewest days. A tie goes to the longer read (unknown pages rank lowest), then
 * the later finish, then the higher read id. Null when [this] is empty.
 */
internal fun List<ReadDuration>.quickestOrNull(): ReadDuration? = minWithOrNull(
    compareBy<ReadDuration> { it.days }
        .thenByDescending { it.pages ?: -1 }
        .thenByDescending { it.finishedOn }
        .thenByDescending { it.readId },
)

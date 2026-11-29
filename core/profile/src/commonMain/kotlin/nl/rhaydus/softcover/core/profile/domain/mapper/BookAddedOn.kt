package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.Book

internal fun Book.addedOnOrNull(): LocalDate? {
    val dateAdded = userBook?.dateAdded ?: return null

    return runCatching { LocalDate.parse(dateAdded) }.getOrNull()
}

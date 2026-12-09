package nl.rhaydus.softcover.core.deadlines.data.mapper

import nl.rhaydus.softcover.core.database.model.BookDeadlineEntity
import nl.rhaydus.softcover.core.domain.model.BookDeadline

internal fun BookDeadline.toEntity(): BookDeadlineEntity = BookDeadlineEntity(
    bookId = bookId,
    deadlineDate = deadlineDate.toString(),
    setAt = setAt.toString(),
    initialPerDay = initialPerDay,
    unit = unit.name,
)

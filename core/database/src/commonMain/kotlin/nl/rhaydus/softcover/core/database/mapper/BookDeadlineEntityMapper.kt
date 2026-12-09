package nl.rhaydus.softcover.core.database.mapper

import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.database.model.BookDeadlineEntity
import nl.rhaydus.softcover.core.domain.model.BookDeadline
import nl.rhaydus.softcover.core.domain.model.DeadlineUnit

fun BookDeadlineEntity.toModel(): BookDeadline = BookDeadline(
    bookId = bookId,
    deadlineDate = LocalDate.parse(deadlineDate),
    setAt = LocalDate.parse(setAt),
    initialPerDay = initialPerDay,
    unit = runCatching { DeadlineUnit.valueOf(unit) }.getOrDefault(DeadlineUnit.PAGES),
)

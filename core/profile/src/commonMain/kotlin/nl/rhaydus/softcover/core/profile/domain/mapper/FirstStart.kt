package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.UserBookRead

internal fun List<UserBookRead>.firstStartOrNull(): LocalDate? = mapNotNull { it.startedAt.toLocalDateOrNull() }.minOrNull()

/** The earliest start or finish date across every read, whichever parses. */
internal fun List<UserBookRead>.earliestReadDateOrNull(): LocalDate? = this
    .flatMap { listOf(it.startedAt, it.finishedAt) }
    .mapNotNull { it.toLocalDateOrNull() }
    .minOrNull()

internal fun List<UserBookRead>.latestReadDateOrNull(): LocalDate? = this
    .flatMap { listOf(it.startedAt, it.finishedAt) }
    .mapNotNull { it.toLocalDateOrNull() }
    .maxOrNull()

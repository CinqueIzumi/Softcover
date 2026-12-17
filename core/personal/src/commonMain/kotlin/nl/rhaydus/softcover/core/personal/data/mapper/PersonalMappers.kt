package nl.rhaydus.softcover.core.personal.data.mapper

import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateReadingSessionEntity
import nl.rhaydus.softcover.core.domain.model.ReadingSession
import kotlin.time.Instant

private fun String.toInstantOrEpoch(): Instant =
    runCatching { Instant.parse(this) }.getOrDefault(Instant.fromEpochMilliseconds(0))

private fun String?.toInstantOrNull(): Instant? =
    this?.let { runCatching { Instant.parse(it) }.getOrNull() }

internal fun PrivateReadingSessionEntity.toDomain(): ReadingSession = ReadingSession(
    id = id,
    bookId = bookId,
    startedAt = startedAt.toInstantOrEpoch(),
    endedAt = endedAt?.toInstantOrEpoch(),
    startPage = startPage,
    endPage = endPage,
    startSeconds = startSeconds,
    endSeconds = endSeconds,
    pausedSeconds = pausedSeconds,
    lastPausedAt = lastPausedAt.toInstantOrNull(),
)

internal fun ReadingSession.toEntity(userId: Int): PrivateReadingSessionEntity = PrivateReadingSessionEntity(
    id = id,
    userId = userId,
    bookId = bookId,
    startedAt = startedAt.toString(),
    endedAt = endedAt?.toString(),
    startPage = startPage,
    endPage = endPage,
    startSeconds = startSeconds,
    endSeconds = endSeconds,
    pausedSeconds = pausedSeconds,
    lastPausedAt = lastPausedAt?.toString(),
)

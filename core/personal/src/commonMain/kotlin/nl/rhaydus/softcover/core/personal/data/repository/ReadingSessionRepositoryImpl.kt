package nl.rhaydus.softcover.core.personal.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateReadingSessionEntity
import nl.rhaydus.softcover.core.domain.model.ReadingSession
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import nl.rhaydus.softcover.core.personal.data.datasource.ReadingSessionLocalDataSource
import nl.rhaydus.softcover.core.personal.data.mapper.toDomain
import nl.rhaydus.softcover.core.personal.data.mapper.toEntity
import nl.rhaydus.softcover.core.personal.domain.repository.ReadingSessionRepository
import kotlin.time.Clock
import kotlin.time.Instant

internal class ReadingSessionRepositoryImpl(
    private val localDataSource: ReadingSessionLocalDataSource,
    private val userIdentityRepository: UserIdentityRepository,
) : ReadingSessionRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeByBookId(bookId: Int): Flow<List<ReadingSession>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                localDataSource.observeByBookId(
                    userId = userId,
                    bookId = bookId,
                ).map { list -> list.map { it.toDomain() } }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAll(): Flow<List<ReadingSession>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                localDataSource.observeAll(userId = userId).map { list -> list.map { it.toDomain() } }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeActive(): Flow<ReadingSession?> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(null)
            } else {
                localDataSource.observeActive(userId = userId).map { it?.toDomain() }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeById(id: Long): Flow<ReadingSession?> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(null)
            } else {
                localDataSource.observeById(
                    userId = userId,
                    id = id,
                ).map { it?.toDomain() }
            }
        }

    override suspend fun start(
        bookId: Int,
        startPage: Int?,
        startSeconds: Int?,
    ): Long {
        val userId = userIdentityRepository.requireActiveUserId()

        return localDataSource.insert(
            entity = PrivateReadingSessionEntity(
                userId = userId,
                bookId = bookId,
                startedAt = Clock.System.now().toString(),
                endedAt = null,
                startPage = startPage,
                endPage = null,
                startSeconds = startSeconds,
                endSeconds = null,
            ),
        )
    }

    override suspend fun stop(
        id: Long,
        endPage: Int?,
        endSeconds: Int?,
    ) {
        val userId = userIdentityRepository.requireActiveUserId()

        val existing = localDataSource.observeById(
            userId = userId,
            id = id,
        ).firstOrNull() ?: return

        val now = Clock.System.now()

        val foldedPausedSeconds = existing.pausedSeconds + existing.openPauseSeconds(now = now)

        localDataSource.update(
            entity = existing.copy(
                endedAt = now.toString(),
                endPage = endPage,
                endSeconds = endSeconds,
                pausedSeconds = foldedPausedSeconds,
                lastPausedAt = null,
            ),
        )
    }

    override suspend fun pause(id: Long) {
        val userId = userIdentityRepository.requireActiveUserId()

        val existing = localDataSource.observeById(
            userId = userId,
            id = id,
        ).firstOrNull() ?: return

        if (existing.endedAt != null || existing.lastPausedAt != null) return

        localDataSource.update(
            entity = existing.copy(lastPausedAt = Clock.System.now().toString()),
        )
    }

    override suspend fun resume(id: Long) {
        val userId = userIdentityRepository.requireActiveUserId()

        val existing = localDataSource.observeById(
            userId = userId,
            id = id,
        ).firstOrNull() ?: return

        if (existing.lastPausedAt == null) return

        localDataSource.update(
            entity = existing.copy(
                pausedSeconds = existing.pausedSeconds + existing.openPauseSeconds(now = Clock.System.now()),
                lastPausedAt = null,
            ),
        )
    }

    override suspend fun update(session: ReadingSession) {
        val userId = userIdentityRepository.requireActiveUserId()

        localDataSource.update(entity = session.toEntity(userId = userId))
    }

    override suspend fun delete(id: Long) {
        val userId = userIdentityRepository.requireActiveUserId()

        localDataSource.delete(
            userId = userId,
            id = id,
        )
    }
}

/** Seconds elapsed in the currently-open pause (since [lastPausedAt]), or 0 when running. */
private fun PrivateReadingSessionEntity.openPauseSeconds(now: Instant): Int {
    val pausedAt = lastPausedAt ?: return 0

    val seconds = runCatching { (now - Instant.parse(pausedAt)).inWholeSeconds }
        .getOrDefault(0L)

    return seconds.coerceIn(
        0L,
        Int.MAX_VALUE.toLong(),
    ).toInt()
}

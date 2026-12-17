package nl.rhaydus.softcover.core.corpus.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.corpus.data.datasource.BookCopyLocalDataSource
import nl.rhaydus.softcover.core.corpus.data.mapper.toDomain
import nl.rhaydus.softcover.core.corpus.data.mapper.toEntity
import nl.rhaydus.softcover.core.corpus.domain.repository.BookCopyRepository
import nl.rhaydus.softcover.core.domain.model.AcquisitionSource
import nl.rhaydus.softcover.core.domain.model.BookCopy
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import kotlin.time.Clock

internal class BookCopyRepositoryImpl(
    private val localDataSource: BookCopyLocalDataSource,
    private val userIdentityRepository: UserIdentityRepository,
    private val clock: Clock = Clock.System,
) : BookCopyRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAll(): Flow<Map<Int, BookCopy>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyMap())
            } else {
                localDataSource.observeAll(userId = userId).map { entities ->
                    entities.associate { it.bookId to it.toDomain() }
                }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(bookId: Int): Flow<BookCopy> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(BookCopy(bookId = bookId))
            } else {
                localDataSource.observe(
                    userId = userId,
                    bookId = bookId,
                ).map { it?.toDomain() ?: BookCopy(bookId = bookId) }
            }
        }

    override suspend fun get(bookId: Int): BookCopy {
        val userId = userIdentityRepository.getActiveUserIdOrNull() ?: return BookCopy(bookId = bookId)

        return localDataSource.get(
            userId = userId,
            bookId = bookId,
        )?.toDomain() ?: BookCopy(bookId = bookId)
    }

    override suspend fun save(copy: BookCopy) {
        val userId = userIdentityRepository.requireActiveUserId()
        val source = copy.source
        val normalized = if (source is AcquisitionSource.Other && source.text.isBlank()) copy.copy(source = null) else copy

        if (normalized.isEmpty) {
            localDataSource.delete(
                userId = userId,
                bookId = copy.bookId,
            )
        } else {
            localDataSource.upsert(
                entity = normalized.toEntity(
                    userId = userId,
                    updatedAt = clock.now().toEpochMilliseconds(),
                ),
            )
        }
    }
}

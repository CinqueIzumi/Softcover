package nl.rhaydus.softcover.core.corpus.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.corpus.data.datasource.BookTraitsLocalDataSource
import nl.rhaydus.softcover.core.corpus.data.mapper.toDomain
import nl.rhaydus.softcover.core.corpus.data.mapper.toEntity
import nl.rhaydus.softcover.core.corpus.domain.repository.BookTraitsRepository
import nl.rhaydus.softcover.core.domain.model.BookTraits
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import kotlin.time.Clock

internal class BookTraitsRepositoryImpl(
    private val localDataSource: BookTraitsLocalDataSource,
    private val userIdentityRepository: UserIdentityRepository,
    private val clock: Clock = Clock.System,
) : BookTraitsRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(bookId: Int): Flow<BookTraits> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(BookTraits(bookId = bookId))
            } else {
                localDataSource.observe(
                    userId = userId,
                    bookId = bookId,
                ).map { it?.toDomain() ?: BookTraits(bookId = bookId) }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAll(): Flow<Map<Int, BookTraits>> = userIdentityRepository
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

    override suspend fun get(bookId: Int): BookTraits {
        val userId = userIdentityRepository.getActiveUserIdOrNull() ?: return BookTraits(bookId = bookId)

        return localDataSource.get(
            userId = userId,
            bookId = bookId,
        )?.toDomain() ?: BookTraits(bookId = bookId)
    }

    override suspend fun save(traits: BookTraits) {
        val userId = userIdentityRepository.requireActiveUserId()

        if (traits.isEmpty) {
            localDataSource.delete(
                userId = userId,
                bookId = traits.bookId,
            )
        } else {
            localDataSource.upsert(
                entity = traits.toEntity(
                    userId = userId,
                    updatedAt = clock.now().toEpochMilliseconds(),
                ),
            )
        }
    }
}

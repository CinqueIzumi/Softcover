package nl.rhaydus.softcover.core.corpus.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.corpus.data.datasource.DidNotFinishReasonsLocalDataSource
import nl.rhaydus.softcover.core.corpus.data.mapper.toDomain
import nl.rhaydus.softcover.core.corpus.data.mapper.toEntity
import nl.rhaydus.softcover.core.corpus.domain.repository.DidNotFinishReasonsRepository
import nl.rhaydus.softcover.core.domain.model.DidNotFinishReasons
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import kotlin.time.Clock

internal class DidNotFinishReasonsRepositoryImpl(
    private val localDataSource: DidNotFinishReasonsLocalDataSource,
    private val userIdentityRepository: UserIdentityRepository,
    private val clock: Clock = Clock.System,
) : DidNotFinishReasonsRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAll(): Flow<Map<Int, DidNotFinishReasons>> = userIdentityRepository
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
    override fun observe(bookId: Int): Flow<DidNotFinishReasons> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(DidNotFinishReasons(bookId = bookId))
            } else {
                localDataSource.observe(
                    userId = userId,
                    bookId = bookId,
                ).map { it?.toDomain() ?: DidNotFinishReasons(bookId = bookId) }
            }
        }

    override suspend fun get(bookId: Int): DidNotFinishReasons {
        val userId = userIdentityRepository.getActiveUserIdOrNull() ?: return DidNotFinishReasons(bookId = bookId)

        return localDataSource.get(
            userId = userId,
            bookId = bookId,
        )?.toDomain() ?: DidNotFinishReasons(bookId = bookId)
    }

    override suspend fun save(reasons: DidNotFinishReasons) {
        val userId = userIdentityRepository.requireActiveUserId()
        val normalized = reasons.copy(ownWords = reasons.ownWords?.trim()?.takeIf { it.isNotEmpty() })

        if (normalized.isEmpty) {
            localDataSource.delete(
                userId = userId,
                bookId = reasons.bookId,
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

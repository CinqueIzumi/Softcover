package nl.rhaydus.softcover.core.deadlines.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import nl.rhaydus.softcover.core.deadlines.data.datasource.BookDeadlineLocalDataSource
import nl.rhaydus.softcover.core.deadlines.data.mapper.toDomain
import nl.rhaydus.softcover.core.deadlines.data.mapper.toEntity
import nl.rhaydus.softcover.core.deadlines.domain.repository.BookDeadlineRepository
import nl.rhaydus.softcover.core.domain.model.BookDeadline
import nl.rhaydus.softcover.core.domain.model.DeadlineUnit
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import kotlin.math.max

internal class BookDeadlineRepositoryImpl(
    private val localDataSource: BookDeadlineLocalDataSource,
    private val userIdentityRepository: UserIdentityRepository,
) : BookDeadlineRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(bookId: Int): Flow<BookDeadline?> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(null)
            } else {
                localDataSource.observe(
                    userId = userId,
                    bookId = bookId,
                ).map { it?.toDomain() }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAll(): Flow<List<BookDeadline>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                localDataSource.observeAll(userId = userId).map { list -> list.map { it.toDomain() } }
            }
        }

    override suspend fun setDeadline(
        bookId: Int,
        deadlineDate: LocalDate,
        current: Int,
        total: Int,
        unit: DeadlineUnit,
        today: LocalDate,
    ) {
        val userId = userIdentityRepository.requireActiveUserId()

        val remaining = max(
            0,
            total - current,
        )

        val daysUntilDeadline = today.daysUntil(deadlineDate)

        val initialPerDay = when {
            remaining == 0 -> 0f
            daysUntilDeadline <= 0 -> remaining.toFloat()
            else -> remaining.toFloat() / daysUntilDeadline.toFloat()
        }

        val deadline = BookDeadline(
            bookId = bookId,
            deadlineDate = deadlineDate,
            setAt = today,
            initialPerDay = initialPerDay,
            unit = unit,
        )

        localDataSource.upsert(entity = deadline.toEntity(userId = userId))
    }

    override suspend fun clearDeadline(bookId: Int) {
        val userId = userIdentityRepository.requireActiveUserId()

        localDataSource.delete(
            userId = userId,
            bookId = bookId,
        )
    }
}

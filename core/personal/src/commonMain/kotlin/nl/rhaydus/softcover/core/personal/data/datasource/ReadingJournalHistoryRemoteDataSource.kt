package nl.rhaydus.softcover.core.personal.data.datasource

import com.apollographql.apollo.ApolloClient
import nl.rhaydus.softcover.GetAllReadingJournalHistoryQuery
import nl.rhaydus.softcover.GetReadingJournalChangesQuery
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import nl.rhaydus.softcover.core.network.helper.fetchAllPagesAfter
import nl.rhaydus.softcover.core.network.helper.fetchAllPagesOrThrow
import nl.rhaydus.softcover.core.network.helper.safeQuery
import nl.rhaydus.softcover.core.personal.data.mapper.formatJournalTimestamp
import nl.rhaydus.softcover.core.personal.data.mapper.toReadingJournalPull
import nl.rhaydus.softcover.core.personal.data.model.ReadingJournalPull

interface ReadingJournalHistoryRemoteDataSource {
    suspend fun getAllReadingJournalHistory(): ReadingJournalPull

    suspend fun getReadingJournalChanges(sinceEpochMillis: Long): ReadingJournalPull
}

internal class ReadingJournalHistoryRemoteDataSourceImpl(
    private val apolloClient: ApolloClient,
    private val userIdentityRepository: UserIdentityRepository,
) : ReadingJournalHistoryRemoteDataSource {
    override suspend fun getAllReadingJournalHistory(): ReadingJournalPull {
        val userId = userIdentityRepository.requireActiveUserId()

        val rows = fetchAllPagesOrThrow(
            pageSize = PAGE_SIZE,
            key = { it.id },
        ) { limit, offset ->
            apolloClient.safeQuery(
                query = GetAllReadingJournalHistoryQuery(
                    userId = userId,
                    limit = limit,
                    offset = offset,
                ),
            ).reading_journals
        }

        return rows.toReadingJournalPull()
    }

    override suspend fun getReadingJournalChanges(sinceEpochMillis: Long): ReadingJournalPull {
        val userId = userIdentityRepository.requireActiveUserId()

        val rows = fetchAllPagesAfter(
            start = formatJournalTimestamp(epochMillis = sinceEpochMillis) to 0L,
            key = { it.id },
            cursorOf = { it.updated_at to it.id },
        ) { (afterUpdatedAt, afterId) ->
            apolloClient.safeQuery(
                query = GetReadingJournalChangesQuery(
                    userId = userId,
                    limit = PAGE_SIZE,
                    afterUpdatedAt = afterUpdatedAt,
                    afterId = afterId,
                ),
            ).reading_journals
        }

        return rows.toReadingJournalPull()
    }
}

// Hardcover returns at most 100 rows per request.
private const val PAGE_SIZE: Int = 100

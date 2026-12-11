package nl.rhaydus.softcover.core.personal.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.dao.QuoteDao
import nl.rhaydus.softcover.core.database.model.QuoteEntity
import nl.rhaydus.softcover.core.database.model.QuoteSyncState
import nl.rhaydus.softcover.core.database.model.QuoteTallyRow
import nl.rhaydus.softcover.core.database.model.QuotedBookRow

interface QuoteLocalDataSource {
    fun observeForBook(bookId: Int): Flow<List<QuoteEntity>>

    fun observeAll(): Flow<List<QuoteEntity>>

    fun observeQuoteTally(
        fromMillis: Long,
        untilMillis: Long,
    ): Flow<QuoteTallyRow>

    fun observeMostQuotedShelvedBook(
        fromMillis: Long,
        untilMillis: Long,
    ): Flow<QuotedBookRow?>

    fun observeFirstQuoteInWindow(
        bookId: Int,
        fromMillis: Long,
        untilMillis: Long,
    ): Flow<QuoteEntity?>

    suspend fun getById(localId: Long): QuoteEntity?

    suspend fun insertWithWrite(
        entity: QuoteEntity,
        enqueuedAt: String,
    ): Long

    /** Returns whether a remote delete was queued. */
    suspend fun remove(
        localId: Long,
        enqueuedAt: String,
    ): Boolean

    suspend fun replaceSyncedForBook(
        bookId: Int,
        remote: List<QuoteEntity>,
    )

    suspend fun replaceAllSynced(remote: List<QuoteEntity>)

    /** Returns false when the local row no longer exists. */
    suspend fun markSynced(
        localId: Long,
        remoteId: Long,
    ): Boolean

    suspend fun restoreSynced(localId: Long)

    suspend fun deleteRow(localId: Long)
}

internal class QuoteLocalDataSourceImpl(
    private val dao: QuoteDao,
) : QuoteLocalDataSource {
    override fun observeForBook(bookId: Int): Flow<List<QuoteEntity>> = dao.observeForBook(bookId = bookId)

    override fun observeAll(): Flow<List<QuoteEntity>> = dao.observeAll()

    override fun observeQuoteTally(
        fromMillis: Long,
        untilMillis: Long,
    ): Flow<QuoteTallyRow> = dao.observeQuoteTally(
        fromMillis = fromMillis,
        untilMillis = untilMillis,
    )

    override fun observeMostQuotedShelvedBook(
        fromMillis: Long,
        untilMillis: Long,
    ): Flow<QuotedBookRow?> = dao.observeMostQuotedShelvedBook(
        fromMillis = fromMillis,
        untilMillis = untilMillis,
    )

    override fun observeFirstQuoteInWindow(
        bookId: Int,
        fromMillis: Long,
        untilMillis: Long,
    ): Flow<QuoteEntity?> = dao.observeFirstQuoteInWindow(
        bookId = bookId,
        fromMillis = fromMillis,
        untilMillis = untilMillis,
    )

    override suspend fun getById(localId: Long): QuoteEntity? = dao.getById(localId = localId)

    override suspend fun insertWithWrite(
        entity: QuoteEntity,
        enqueuedAt: String,
    ): Long = dao.insertWithWrite(
        entity = entity,
        enqueuedAt = enqueuedAt,
    )

    override suspend fun remove(
        localId: Long,
        enqueuedAt: String,
    ): Boolean = dao.removeQuote(
        localId = localId,
        enqueuedAt = enqueuedAt,
    )

    override suspend fun replaceSyncedForBook(
        bookId: Int,
        remote: List<QuoteEntity>,
    ) = dao.replaceSyncedForBook(
        bookId = bookId,
        remote = remote,
    )

    override suspend fun replaceAllSynced(remote: List<QuoteEntity>) = dao.replaceAllSynced(remote = remote)

    override suspend fun markSynced(
        localId: Long,
        remoteId: Long,
    ) = dao.markSynced(
        localId = localId,
        remoteId = remoteId,
    )

    override suspend fun restoreSynced(localId: Long) = dao.setSyncState(
        localId = localId,
        state = QuoteSyncState.SYNCED,
    )

    override suspend fun deleteRow(localId: Long) = dao.deleteById(localId = localId)
}

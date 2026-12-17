package nl.rhaydus.softcover.core.corpus.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateBookCopyDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookCopyEntity

internal interface BookCopyLocalDataSource {
    fun observeAll(userId: Int): Flow<List<PrivateBookCopyEntity>>

    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateBookCopyEntity?>

    suspend fun get(
        userId: Int,
        bookId: Int,
    ): PrivateBookCopyEntity?

    suspend fun upsert(entity: PrivateBookCopyEntity)

    suspend fun delete(
        userId: Int,
        bookId: Int,
    )
}

internal class BookCopyLocalDataSourceImpl(
    private val dao: PrivateBookCopyDao,
) : BookCopyLocalDataSource {
    override fun observeAll(userId: Int): Flow<List<PrivateBookCopyEntity>> = dao.observeAll(userId = userId)

    override fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateBookCopyEntity?> = dao.observe(
        userId = userId,
        bookId = bookId,
    )

    override suspend fun get(
        userId: Int,
        bookId: Int,
    ): PrivateBookCopyEntity? = dao.get(
        userId = userId,
        bookId = bookId,
    )

    override suspend fun upsert(entity: PrivateBookCopyEntity) = dao.upsert(entity = entity)

    override suspend fun delete(
        userId: Int,
        bookId: Int,
    ) = dao.delete(
        userId = userId,
        bookId = bookId,
    )
}

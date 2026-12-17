package nl.rhaydus.softcover.core.deadlines.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateBookDeadlineDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookDeadlineEntity

internal interface BookDeadlineLocalDataSource {
    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateBookDeadlineEntity?>

    fun observeAll(userId: Int): Flow<List<PrivateBookDeadlineEntity>>

    suspend fun upsert(entity: PrivateBookDeadlineEntity)

    suspend fun delete(
        userId: Int,
        bookId: Int,
    )
}

internal class BookDeadlineLocalDataSourceImpl(
    private val dao: PrivateBookDeadlineDao,
) : BookDeadlineLocalDataSource {
    override fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<PrivateBookDeadlineEntity?> = dao.observeByBookId(
        userId = userId,
        bookId = bookId,
    )

    override fun observeAll(userId: Int): Flow<List<PrivateBookDeadlineEntity>> = dao.observeAll(userId = userId)

    override suspend fun upsert(entity: PrivateBookDeadlineEntity) = dao.upsert(entity = entity)

    override suspend fun delete(
        userId: Int,
        bookId: Int,
    ) = dao.deleteByBookId(
        userId = userId,
        bookId = bookId,
    )
}

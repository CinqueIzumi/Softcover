package nl.rhaydus.softcover.core.corpus.data.datasource

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateBookMoodsDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookMoodEntity

internal interface BookMoodsLocalDataSource {
    fun observeAll(userId: Int): Flow<List<PrivateBookMoodEntity>>

    fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateBookMoodEntity>>

    suspend fun replaceForBook(
        userId: Int,
        bookId: Int,
        entities: List<PrivateBookMoodEntity>,
    )
}

internal class BookMoodsLocalDataSourceImpl(
    private val dao: PrivateBookMoodsDao,
) : BookMoodsLocalDataSource {
    override fun observeAll(userId: Int): Flow<List<PrivateBookMoodEntity>> = dao.observeAll(userId = userId)

    override fun observe(
        userId: Int,
        bookId: Int,
    ): Flow<List<PrivateBookMoodEntity>> = dao.observe(
        userId = userId,
        bookId = bookId,
    )

    override suspend fun replaceForBook(
        userId: Int,
        bookId: Int,
        entities: List<PrivateBookMoodEntity>,
    ) = dao.replaceForBook(
        userId = userId,
        bookId = bookId,
        entities = entities,
    )
}

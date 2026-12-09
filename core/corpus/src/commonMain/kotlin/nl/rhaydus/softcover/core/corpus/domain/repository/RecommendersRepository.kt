package nl.rhaydus.softcover.core.corpus.domain.repository

import kotlinx.coroutines.flow.Flow
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.RecommendationPick
import nl.rhaydus.softcover.core.domain.model.Recommender

interface RecommendersRepository {
    fun observeAll(): Flow<List<Recommender>>

    fun observe(id: Long): Flow<Recommender?>

    fun observeAllBookRecommendations(): Flow<List<BookRecommendation>>

    fun observeLibraryRecommendationCounts(): Flow<Map<Long, Int>>

    fun observeForBook(bookId: Int): Flow<List<BookRecommendation>>

    fun observeForRecommender(id: Long): Flow<List<BookRecommendation>>

    suspend fun saveForBook(
        bookId: Int,
        picks: List<RecommendationPick>,
        unpickedPeople: List<NewRecommender>,
    )

    suspend fun create(person: NewRecommender)

    suspend fun update(recommender: Recommender)

    suspend fun delete(id: Long)
}

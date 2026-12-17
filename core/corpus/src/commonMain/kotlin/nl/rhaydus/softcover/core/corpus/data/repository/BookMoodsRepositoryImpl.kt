package nl.rhaydus.softcover.core.corpus.data.repository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import nl.rhaydus.softcover.core.corpus.data.datasource.BookMoodsLocalDataSource
import nl.rhaydus.softcover.core.corpus.data.mapper.clampedStrength
import nl.rhaydus.softcover.core.corpus.data.mapper.cleaned
import nl.rhaydus.softcover.core.corpus.data.mapper.isAllowedIn
import nl.rhaydus.softcover.core.corpus.data.mapper.toDomain
import nl.rhaydus.softcover.core.corpus.data.mapper.toEntity
import nl.rhaydus.softcover.core.corpus.domain.repository.BookMoodsRepository
import nl.rhaydus.softcover.core.domain.model.BookMood
import nl.rhaydus.softcover.core.domain.model.Mood
import nl.rhaydus.softcover.core.domain.model.MoodWord
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository

internal class BookMoodsRepositoryImpl(
    private val localDataSource: BookMoodsLocalDataSource,
    private val userIdentityRepository: UserIdentityRepository,
) : BookMoodsRepository {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAll(): Flow<Map<Int, List<BookMood>>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyMap())
            } else {
                localDataSource.observeAll(userId = userId).map { entities ->
                    entities.groupBy { it.bookId }
                        .mapValues { (_, group) -> group.mapNotNull { it.toDomain() } }
                        .filterValues { it.isNotEmpty() }
                }
            }
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(bookId: Int): Flow<List<BookMood>> = userIdentityRepository
        .observeActiveUserId()
        .flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                localDataSource.observe(
                    userId = userId,
                    bookId = bookId,
                ).map { entities -> entities.mapNotNull { it.toDomain() } }
            }
        }

    override suspend fun save(
        bookId: Int,
        moods: List<BookMood>,
    ) {
        val userId = userIdentityRepository.requireActiveUserId()

        require(moods.all { it.word.isAllowedIn(presets = Mood.HowItFelt) }) {
            "A book mood must be one of the How it felt words"
        }

        val seen = mutableSetOf<Pair<Boolean, String>>()

        val entities = moods.mapNotNull { mood ->
            val word = mood.word.cleaned() ?: return@mapNotNull null

            val key = when (word) {
                is MoodWord.Preset -> false to word.mood.storageKey
                is MoodWord.Own -> true to word.text.lowercase()
            }

            if (seen.add(key)) {
                mood.copy(
                    word = word,
                    strength = mood.strength.clampedStrength(),
                ).toEntity(
                    userId = userId,
                    bookId = bookId,
                )
            } else {
                null
            }
        }

        localDataSource.replaceForBook(
            userId = userId,
            bookId = bookId,
            entities = entities,
        )
    }
}

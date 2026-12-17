package nl.rhaydus.softcover.core.corpus.data.repository

import app.cash.turbine.test
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.corpus.data.datasource.BookMoodsLocalDataSource
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookMoodEntity
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.domain.model.BookMood
import nl.rhaydus.softcover.core.domain.model.Mood
import nl.rhaydus.softcover.core.domain.model.MoodWord
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookMoodsRepositoryImplTest {
    private class FakeDataSource : BookMoodsLocalDataSource {
        val rows = MutableStateFlow<List<PrivateBookMoodEntity>>(emptyList())

        override fun observeAll(userId: Int): Flow<List<PrivateBookMoodEntity>> =
            rows.map { all -> all.filter { it.userId == userId } }

        override fun observe(
            userId: Int,
            bookId: Int,
        ): Flow<List<PrivateBookMoodEntity>> =
            rows.map { all -> all.filter { it.userId == userId && it.bookId == bookId } }

        override suspend fun replaceForBook(
            userId: Int,
            bookId: Int,
            entities: List<PrivateBookMoodEntity>,
        ) {
            rows.value = rows.value.filterNot { it.userId == userId && it.bookId == bookId } + entities
        }
    }

    private lateinit var activeUserId: MutableStateFlow<Int?>
    private lateinit var userIdentityRepository: UserIdentityRepository
    private lateinit var dataSource: FakeDataSource
    private lateinit var repository: BookMoodsRepositoryImpl

    @BeforeEach
    fun setUp() {
        activeUserId = MutableStateFlow(1)
        userIdentityRepository = mockk()

        every {
            userIdentityRepository.observeActiveUserId()
        } returns activeUserId

        coEvery {
            userIdentityRepository.requireActiveUserId()
        } answers { activeUserId.value ?: throw NoUserIdFoundException() }

        dataSource = FakeDataSource()

        repository = BookMoodsRepositoryImpl(
            localDataSource = dataSource,
            userIdentityRepository = userIdentityRepository,
        )
    }

    @Nested
    inner class Observe {
        @Test
        fun `groups moods by book for the active user and skips unreadable books`() = runTest {
            // ----- Arrange -----
            dataSource.rows.value = listOf(
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 1,
                    word = "sad",
                    isOwn = false,
                ),
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 1,
                    word = "Wistful",
                    isOwn = true,
                ),
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 2,
                    word = "retired",
                    isOwn = false,
                ),
                PrivateBookMoodEntity(
                    userId = 2,
                    bookId = 3,
                    word = "dark",
                    isOwn = false,
                ),
            )

            // ----- Act & Assert -----
            repository.observeAll().test {
                awaitItem() shouldBe mapOf(
                    1 to listOf(
                        BookMood(word = MoodWord.Preset(mood = Mood.Sad)),
                        BookMood(word = MoodWord.Own(text = "Wistful")),
                    ),
                )

                activeUserId.value = null
                awaitItem() shouldBe emptyMap()
            }
        }

        @Test
        fun `a single book drops rows with an unknown preset key`() = runTest {
            // ----- Arrange -----
            dataSource.rows.value = listOf(
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 1,
                    word = "retired",
                    isOwn = false,
                ),
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 1,
                    word = "dark",
                    isOwn = false,
                ),
            )

            // ----- Act & Assert -----
            repository.observe(bookId = 1).test {
                awaitItem() shouldBe listOf(BookMood(word = MoodWord.Preset(mood = Mood.Dark)))
            }
        }
    }

    @Nested
    inner class Save {
        @Test
        fun `replaces the set stored for the book and leaves other books and users alone`() = runTest {
            // ----- Arrange -----
            dataSource.rows.value = listOf(
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 1,
                    word = "sad",
                    isOwn = false,
                ),
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 2,
                    word = "dark",
                    isOwn = false,
                ),
                PrivateBookMoodEntity(
                    userId = 2,
                    bookId = 1,
                    word = "sad",
                    isOwn = false,
                ),
            )

            // ----- Act -----
            repository.save(
                bookId = 1,
                moods = listOf(BookMood(word = MoodWord.Preset(mood = Mood.Cosy))),
            )

            // ----- Assert -----
            dataSource.rows.value shouldBe listOf(
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 2,
                    word = "dark",
                    isOwn = false,
                ),
                PrivateBookMoodEntity(
                    userId = 2,
                    bookId = 1,
                    word = "sad",
                    isOwn = false,
                ),
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 1,
                    word = "cosy",
                    isOwn = false,
                ),
            )
        }

        @Test
        fun `own words are trimmed, blanks dropped and case-insensitive duplicates keep the first spelling`() = runTest {
            // ----- Arrange -----
            val moods = listOf(
                BookMood(word = MoodWord.Own(text = "  Wistful ")),
                BookMood(word = MoodWord.Own(text = "   ")),
                BookMood(word = MoodWord.Own(text = "wISTFUL")),
                BookMood(word = MoodWord.Own(text = "Giddy")),
            )

            // ----- Act -----
            repository.save(
                bookId = 1,
                moods = moods,
            )

            // ----- Assert -----
            dataSource.rows.value.map { it.word } shouldBe listOf("Wistful", "Giddy")
        }

        @Test
        fun `the same preset twice is stored once`() = runTest {
            // ----- Arrange -----
            val moods = listOf(
                BookMood(
                    word = MoodWord.Preset(mood = Mood.Sad),
                    strength = 10,
                ),
                BookMood(
                    word = MoodWord.Preset(mood = Mood.Sad),
                    strength = 90,
                ),
            )

            // ----- Act -----
            repository.save(
                bookId = 1,
                moods = moods,
            )

            // ----- Assert -----
            dataSource.rows.value shouldBe listOf(
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 1,
                    word = "sad",
                    isOwn = false,
                    strength = 10,
                ),
            )
        }

        @Test
        fun `an own word equal to a preset key is kept apart from the preset`() = runTest {
            // ----- Arrange -----
            val moods = listOf(
                BookMood(word = MoodWord.Preset(mood = Mood.Sad)),
                BookMood(word = MoodWord.Own(text = "Sad")),
            )

            // ----- Act -----
            repository.save(
                bookId = 1,
                moods = moods,
            )

            // ----- Assert -----
            dataSource.rows.value.map { it.isOwn } shouldBe listOf(false, true)
        }

        @Test
        fun `strength is clamped into zero to one hundred`() = runTest {
            // ----- Arrange -----
            val moods = listOf(
                BookMood(
                    word = MoodWord.Preset(mood = Mood.Sad),
                    strength = 400,
                ),
                BookMood(
                    word = MoodWord.Preset(mood = Mood.Dark),
                    strength = -3,
                ),
            )

            // ----- Act -----
            repository.save(
                bookId = 1,
                moods = moods,
            )

            // ----- Assert -----
            dataSource.rows.value.map { it.strength } shouldBe listOf(100, 0)
        }

        @Test
        fun `a preset outside the How it felt list is rejected and nothing is written`() = runTest {
            // ----- Arrange -----
            dataSource.rows.value = listOf(
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 1,
                    word = "sad",
                    isOwn = false,
                ),
            )

            val moods = listOf(
                BookMood(word = MoodWord.Preset(mood = Mood.Cosy)),
                BookMood(word = MoodWord.Preset(mood = Mood.Gripped)),
            )

            // ----- Act & Assert -----
            shouldThrow<IllegalArgumentException> {
                repository.save(
                    bookId = 1,
                    moods = moods,
                )
            }

            dataSource.rows.value shouldBe listOf(
                PrivateBookMoodEntity(
                    userId = 1,
                    bookId = 1,
                    word = "sad",
                    isOwn = false,
                ),
            )
        }

        @Test
        fun `throws NoUserIdFoundException when signed out`() = runTest {
            // ----- Arrange -----
            activeUserId.value = null

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.save(
                    bookId = 1,
                    moods = listOf(BookMood(word = MoodWord.Preset(mood = Mood.Sad))),
                )
            }
        }
    }
}

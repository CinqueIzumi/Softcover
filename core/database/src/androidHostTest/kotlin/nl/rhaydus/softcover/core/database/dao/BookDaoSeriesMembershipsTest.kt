package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldNotBeNull
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.mapper.toModel
import nl.rhaydus.softcover.core.database.mapper.toSeriesMembershipEntities
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookSeries
import nl.rhaydus.softcover.core.domain.model.SeriesMembership
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDaoSeriesMembershipsTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: BookDao

    private val tintin = BookSeries(
        id = 1,
        name = "Tintin",
        amountOfBooks = 24,
    )

    private val hoerspiele = BookSeries(
        id = 2,
        name = "Hörspiele",
        amountOfBooks = 40,
    )

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = SoftcoverDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )

        dao = database.bookDao()
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    private fun book(memberships: List<SeriesMembership>) = Book(
        id = 7,
        bookTitle = "The Shooting Star",
        editions = emptyList(),
        defaultEdition = null,
        rating = 0.0,
        description = "",
        releaseYear = 1942,
        coverUrl = "",
        authors = emptyList(),
        usersCount = 0,
        ratingsCount = 0,
        bookSeries = memberships.firstOrNull()?.series,
        positionsInSeries = memberships.firstOrNull()?.positions.orEmpty(),
        seriesMemberships = memberships,
        isCompilation = false,
        userBook = null,
    )

    private suspend fun cachedMemberships(): List<SeriesMembership> =
        dao.observeBookById(id = 7).first()
            .shouldNotBeNull()
            .toModel()
            .seriesMemberships

    @Nested
    inner class CacheBook {
        @Test
        fun `a cached book reads back with every series it belongs to`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val memberships = listOf(
                SeriesMembership(
                    series = tintin,
                    positions = listOf(10.0),
                ),
                SeriesMembership(
                    series = hoerspiele,
                    positions = listOf(11.0, 12.0),
                ),
            )

            // ----- Act -----
            dao.cacheBook(book(memberships))

            // ----- Assert -----
            cachedMemberships() shouldContainExactlyInAnyOrder memberships
        }

        @Test
        fun `replacing the memberships drops the series the book no longer belongs to`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val tintinOnly = SeriesMembership(
                series = tintin,
                positions = listOf(10.0),
            )

            dao.cacheBook(
                book(
                    listOf(
                        tintinOnly,
                        SeriesMembership(
                            series = hoerspiele,
                            positions = listOf(11.0),
                        ),
                    ),
                ),
            )

            // ----- Act -----
            dao.clearBookSeriesMemberships(bookId = 7)
            dao.insertBookSeriesMemberships(book(listOf(tintinOnly)).toSeriesMembershipEntities())

            // ----- Assert -----
            cachedMemberships() shouldContainExactlyInAnyOrder listOf(tintinOnly)
        }
    }
}

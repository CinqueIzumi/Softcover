package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.room.Room
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.fullScans
import nl.rhaydus.softcover.core.database.model.BookRecommendationEntity
import nl.rhaydus.softcover.core.database.model.NewRecommenderLink
import nl.rhaydus.softcover.core.database.model.RecommenderCountRow
import nl.rhaydus.softcover.core.database.model.RecommenderEntity
import nl.rhaydus.softcover.core.database.queryPlan
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendersDaoTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: RecommendersDao

    @BeforeEach
    fun setUp() {
        val context: Context = mockk(relaxed = true)

        database = SoftcoverDatabase.build(
            builder = Room.inMemoryDatabaseBuilder(context = context),
            queryContext = testDispatcher,
        )

        dao = database.recommendersDao()
    }

    @AfterEach
    fun tearDown() {
        database.close()
    }

    @Nested
    inner class SaveForBook {
        @Test
        fun `new people get generated ids and are linked with their per-book note`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val people = listOf(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = "general",
                ),
                RecommenderEntity(
                    name = "Alex",
                    nameKey = "alex",
                    note = null,
                ),
            )

            // ----- Act -----
            dao.saveForBook(
                bookId = 1,
                existing = emptyList(),
                newPeople = listOf(
                    NewRecommenderLink(
                        recommender = people[0],
                        note = "for this book",
                    ),
                    NewRecommenderLink(
                        recommender = people[1],
                        note = null,
                    ),
                ),
                unlinkedPeople = emptyList(),
            )

            // ----- Assert -----
            val saved = dao.observeAll().first()
            val sam = saved.single { it.name == "Sam" }
            val alex = saved.single { it.name == "Alex" }

            (sam.id != alex.id) shouldBe true

            dao.observeForBook(bookId = 1).first() shouldContainExactlyInAnyOrder listOf(
                BookRecommendationEntity(
                    bookId = 1,
                    recommenderId = sam.id,
                    note = "for this book",
                ),
                BookRecommendationEntity(
                    bookId = 1,
                    recommenderId = alex.id,
                    note = null,
                ),
            )
        }

        @Test
        fun `saving again replaces the book's old links and leaves other books alone`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sam = dao.insert(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            val alex = dao.insert(
                RecommenderEntity(
                    name = "Alex",
                    nameKey = "alex",
                    note = null,
                ),
            )

            dao.insertAllBookRecommendations(
                listOf(
                    BookRecommendationEntity(
                        bookId = 1,
                        recommenderId = sam,
                        note = "old",
                    ),
                    BookRecommendationEntity(
                        bookId = 2,
                        recommenderId = sam,
                        note = "other book",
                    ),
                ),
            )

            // ----- Act -----
            dao.saveForBook(
                bookId = 1,
                existing = listOf(
                    BookRecommendationEntity(
                        bookId = 1,
                        recommenderId = alex,
                        note = "new",
                    ),
                ),
                newPeople = emptyList(),
                unlinkedPeople = emptyList(),
            )

            // ----- Assert -----
            dao.observeForBook(bookId = 1).first() shouldBe
                listOf(
                    BookRecommendationEntity(
                        bookId = 1,
                        recommenderId = alex,
                        note = "new",
                    ),
                )

            dao.observeForBook(bookId = 2).first() shouldBe
                listOf(
                    BookRecommendationEntity(
                        bookId = 2,
                        recommenderId = sam,
                        note = "other book",
                    ),
                )
        }

        @Test
        fun `saving no people clears the book's links`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sam = dao.insert(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            dao.insertAllBookRecommendations(
                listOf(
                    BookRecommendationEntity(
                        bookId = 1,
                        recommenderId = sam,
                        note = null,
                    ),
                ),
            )

            // ----- Act -----
            dao.saveForBook(
                bookId = 1,
                existing = emptyList(),
                newPeople = emptyList(),
                unlinkedPeople = emptyList(),
            )

            // ----- Assert -----
            dao.observeForBook(bookId = 1).first().shouldBeEmpty()
        }

        @Test
        fun `unlinked people are created without a link while linked ones are saved`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val linked = NewRecommenderLink(
                recommender = RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
                note = "for this book",
            )

            val unlinked = RecommenderEntity(
                name = "Alex",
                nameKey = "alex",
                note = "friend",
            )

            // ----- Act -----
            dao.saveForBook(
                bookId = 1,
                existing = emptyList(),
                newPeople = listOf(linked),
                unlinkedPeople = listOf(unlinked),
            )

            // ----- Assert -----
            val saved = dao.observeAll().first()
            val sam = saved.single { it.name == "Sam" }
            val alex = saved.single { it.name == "Alex" }

            alex.note shouldBe "friend"

            dao.observeAllBookRecommendations().first() shouldBe listOf(
                BookRecommendationEntity(
                    bookId = 1,
                    recommenderId = sam.id,
                    note = "for this book",
                ),
            )

            dao.observeForRecommender(recommenderId = alex.id).first().shouldBeEmpty()
        }

        @Test
        fun `a name key clash rolls back the whole save`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            val fresh = NewRecommenderLink(
                recommender = RecommenderEntity(
                    name = "Alex",
                    nameKey = "alex",
                    note = null,
                ),
                note = "for this book",
            )

            val clashing = RecommenderEntity(
                name = "sam",
                nameKey = "sam",
                note = null,
            )

            // ----- Act & Assert -----
            shouldThrow<Exception> {
                dao.saveForBook(
                    bookId = 1,
                    existing = emptyList(),
                    newPeople = listOf(fresh),
                    unlinkedPeople = listOf(clashing),
                )
            }

            dao.observeAll().first().map { it.name } shouldBe listOf("Sam")
            dao.observeAllBookRecommendations().first().shouldBeEmpty()
        }
    }

    @Nested
    inner class Delete {
        @Test
        fun `deleting a recommender removes their links but not other people's`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sam = dao.insert(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            val alex = dao.insert(
                RecommenderEntity(
                    name = "Alex",
                    nameKey = "alex",
                    note = null,
                ),
            )

            dao.insertAllBookRecommendations(
                listOf(
                    BookRecommendationEntity(
                        bookId = 1,
                        recommenderId = sam,
                        note = null,
                    ),
                    BookRecommendationEntity(
                        bookId = 2,
                        recommenderId = sam,
                        note = null,
                    ),
                    BookRecommendationEntity(
                        bookId = 1,
                        recommenderId = alex,
                        note = null,
                    ),
                ),
            )

            // ----- Act -----
            dao.delete(id = sam)

            // ----- Assert -----
            dao.observe(id = sam).first().shouldBeNull()

            dao.observeAllBookRecommendations().first() shouldBe
                listOf(
                    BookRecommendationEntity(
                        bookId = 1,
                        recommenderId = alex,
                        note = null,
                    ),
                )
        }
    }

    @Nested
    inner class Observe {
        @Test
        fun `observeForBook returns only that book's rows`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sam = dao.insert(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            val alex = dao.insert(
                RecommenderEntity(
                    name = "Alex",
                    nameKey = "alex",
                    note = null,
                ),
            )

            val samBook1 = BookRecommendationEntity(
                bookId = 1,
                recommenderId = sam,
                note = null,
            )

            val samBook2 = BookRecommendationEntity(
                bookId = 2,
                recommenderId = sam,
                note = null,
            )

            val alexBook1 = BookRecommendationEntity(
                bookId = 1,
                recommenderId = alex,
                note = null,
            )

            dao.insertAllBookRecommendations(listOf(samBook1, samBook2, alexBook1))

            // ----- Act -----
            val result = dao.observeForBook(bookId = 1).first()

            // ----- Assert -----
            result shouldContainExactlyInAnyOrder listOf(samBook1, alexBook1)
        }

        @Test
        fun `observeForRecommender returns only that recommender's rows`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sam = dao.insert(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            val alex = dao.insert(
                RecommenderEntity(
                    name = "Alex",
                    nameKey = "alex",
                    note = null,
                ),
            )

            val samBook1 = BookRecommendationEntity(
                bookId = 1,
                recommenderId = sam,
                note = null,
            )

            val samBook2 = BookRecommendationEntity(
                bookId = 2,
                recommenderId = sam,
                note = null,
            )

            val alexBook1 = BookRecommendationEntity(
                bookId = 1,
                recommenderId = alex,
                note = null,
            )

            dao.insertAllBookRecommendations(listOf(samBook1, samBook2, alexBook1))

            // ----- Act -----
            val result = dao.observeForRecommender(recommenderId = sam).first()

            // ----- Assert -----
            result shouldContainExactlyInAnyOrder listOf(samBook1, samBook2)
        }
    }

    @Nested
    inner class IsNameTaken {
        @Test
        fun `the same key is taken`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insert(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            // ----- Act -----
            val taken = dao.isNameTaken(
                nameKey = "sam",
                excludedId = 0L,
            )

            // ----- Assert -----
            taken shouldBe true
        }

        @Test
        fun `the only match being the excluded id is not taken`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val id = dao.insert(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            // ----- Act -----
            val taken = dao.isNameTaken(
                nameKey = "sam",
                excludedId = id,
            )

            // ----- Assert -----
            taken shouldBe false
        }
    }

    @Nested
    inner class DeleteAllLocalData {
        @Test
        fun `clearing local data preserves the recommenders and their book links`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.saveForBook(
                bookId = 1,
                existing = emptyList(),
                newPeople = listOf(
                    NewRecommenderLink(
                        recommender = RecommenderEntity(
                            name = "Sam",
                            nameKey = "sam",
                            note = null,
                        ),
                        note = null,
                    ),
                ),
                unlinkedPeople = emptyList(),
            )

            // ----- Act -----
            database.bookDao().deleteAllLocalData()

            // ----- Assert -----
            dao.observeAll().first().map { it.nameKey } shouldContainExactlyInAnyOrder listOf("sam")
            dao.observeAllBookRecommendations().first().map { it.bookId } shouldContainExactlyInAnyOrder listOf(1)
        }
    }

    @Nested
    inner class LibraryRecommendationCounts {
        @Test
        fun `counts each recommender's shelved or listed books only`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val bookDao = database.bookDao()

            bookDao.insertShelvedBook(
                id = 1,
                statusCode = 1,
            )

            bookDao.insertListEntry(
                listBookId = 100,
                listId = 10,
                bookId = 2,
            )

            bookDao.insertListEntry(
                listBookId = 101,
                listId = 11,
                bookId = 2,
            )

            val sam = dao.insert(
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            val alex = dao.insert(
                RecommenderEntity(
                    name = "Alex",
                    nameKey = "alex",
                    note = null,
                ),
            )

            dao.insertAllBookRecommendations(
                listOf(
                    BookRecommendationEntity(
                        bookId = 1,
                        recommenderId = sam,
                        note = null,
                    ),
                    BookRecommendationEntity(
                        bookId = 2,
                        recommenderId = sam,
                        note = null,
                    ),
                    BookRecommendationEntity(
                        bookId = 3,
                        recommenderId = sam,
                        note = null,
                    ),
                    BookRecommendationEntity(
                        bookId = 3,
                        recommenderId = alex,
                        note = null,
                    ),
                ),
            )

            // ----- Act -----
            val counts = dao.observeLibraryRecommendationCounts().first()

            // ----- Assert -----
            counts shouldContainExactlyInAnyOrder listOf(
                RecommenderCountRow(
                    recommenderId = sam,
                    bookCount = 2,
                ),
            )
        }

        @Test
        fun `looks each book up in the library by index`() = runTest(testDispatcher) {
            // ----- Arrange -----
            val sql = """
                SELECT recommenderId, COUNT(*) AS bookCount FROM book_recommendations AS r
                WHERE EXISTS(SELECT 1 FROM user_books AS u WHERE u.bookId = r.bookId)
                OR EXISTS(SELECT 1 FROM list_books AS l WHERE l.bookId = r.bookId)
                GROUP BY recommenderId
            """

            // ----- Act -----
            val scans = database.queryPlan(sql = sql).fullScans()

            // ----- Assert -----
            scans.shouldBeEmpty()
        }
    }
}


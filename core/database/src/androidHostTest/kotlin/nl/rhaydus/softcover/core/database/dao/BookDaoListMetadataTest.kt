package nl.rhaydus.softcover.core.database.dao

import android.content.Context
import androidx.room.Room
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.database.SoftcoverDatabase
import nl.rhaydus.softcover.core.database.model.BookListEntity
import nl.rhaydus.softcover.core.database.model.ListBookEntity
import nl.rhaydus.softcover.core.database.model.ListSummaryRow
import nl.rhaydus.softcover.core.domain.model.PrivacySetting
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDaoListMetadataTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var database: SoftcoverDatabase
    private lateinit var dao: BookDao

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

    @Nested
    inner class UpdateBookListMetadata {
        @Test
        fun `removing a book from a list longer than the server cap keeps the rest`() = runTest(testDispatcher) {
            // ----- Arrange -----
            dao.insertBookList(
                bookList = BookListEntity(
                    id = 1,
                    name = "Everything",
                    slug = "everything",
                    signature = "before",
                ),
            )

            (1..1_200).forEach { listBookId ->
                dao.insertListBook(
                    listBook = ListBookEntity(
                        listBookId = listBookId,
                        listId = 1,
                        bookId = listBookId,
                        editionId = listBookId,
                        position = listBookId,
                    ),
                )
            }

            dao.deleteListBookById(listBookId = 600)

            // ----- Act -----
            dao.updateBookListMetadata(
                id = 1,
                name = "Everything, renamed",
                slug = "everything-renamed",
                ranked = true,
                privacySettingId = PrivacySetting.PRIVATE.code,
                signature = "after",
            )

            // ----- Assert -----
            dao.observeListSummaries().first().single() shouldBe ListSummaryRow(
                id = 1,
                name = "Everything, renamed",
                slug = "everything-renamed",
                ranked = true,
                bookCount = 0,
            )

            dao.getCachedListSignatures().single().signature shouldBe "after"

            (1..1_200).filter { dao.countListBooksForBook(bookId = it) == 1 } shouldBe (1..1_200).filter { it != 600 }
        }
    }
}

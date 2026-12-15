package nl.rhaydus.softcover.feature.library.presentation.mapper

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.every
import io.mockk.mockk
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import nl.rhaydus.softcover.core.component.bookcard.BookCardDecorations
import nl.rhaydus.softcover.core.component.bookcard.BookCardSelection
import nl.rhaydus.softcover.core.component.bookcard.BookCardTrailing
import nl.rhaydus.softcover.core.component.bookcard.BookCardUiModel
import nl.rhaydus.softcover.core.component.bookcard.BookCardVariant
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookDeadline
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookStatus
import nl.rhaydus.softcover.core.domain.model.DateStyle
import nl.rhaydus.softcover.core.domain.model.DeadlineUnit
import nl.rhaydus.softcover.core.domain.model.LibraryGridLayout
import nl.rhaydus.softcover.core.domain.model.ListBook
import nl.rhaydus.softcover.core.domain.model.ShelfBook
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserTag
import nl.rhaydus.softcover.feature.library.presentation.state.BookCardInputs
import nl.rhaydus.softcover.feature.library.presentation.state.EditionCardInputs
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Clock

class LibraryPageCardMapperTest {
    // region Fixtures
    private val cozy = UserTag(
        name = "cozy",
        category = TagCategory.MOOD,
    )

    private fun bookInputs(
        selectionMode: Boolean = false,
        selectedBookIds: Set<Int> = emptySet(),
    ) = BookCardInputs(
        layout = LibraryGridLayout.LIST_COMPACT,
        press = BookCardDecorations.Press.TapAndLongPress,
        selectionMode = selectionMode,
        selectedBookIds = selectedBookIds,
        dateStyle = DateStyle.entries.first(),
    )

    private fun editionInputs() = EditionCardInputs(
        layout = LibraryGridLayout.LIST_LARGE,
        press = BookCardDecorations.Press.Tap,
    )

    private fun Book.onShelf(
        deadline: BookDeadline? = null,
        userTags: List<UserTag> = emptyList(),
    ) = ShelfBook(
        book = this,
        deadline = deadline,
        userTags = userTags,
    )

    private fun stubBook(
        id: Int,
        status: BookStatus = BookStatus.Read,
        coverUrl: String = "",
        pages: Int? = null,
    ): Book = mockk<Book>(relaxed = true).also { book ->
        every {
            book.id
        } returns id

        every {
            book.displayTitle
        } returns "Title $id"

        every {
            book.status
        } returns status

        every {
            book.isPaused
        } returns (status == BookStatus.Paused)

        every {
            book.coverUrl
        } returns coverUrl

        every {
            book.authorString
        } returns ""

        every {
            book.currentRead
        } returns null

        every {
            book.currentEdition
        } returns mockk<BookEdition>(relaxed = true).also { edition ->
            every {
                edition.pages
            } returns pages

            every {
                edition.audioSeconds
            } returns null

            every {
                edition.authorString
            } returns ""
        }
    }

    private fun buildEdition(
        id: Int = 9,
        bookId: Int = 1,
        url: String? = null,
        localImagePath: String? = null,
    ) = BookEdition(
        id = id,
        canonicalId = null,
        bookId = bookId,
        publisher = null,
        title = "Edition $id",
        url = url,
        localImagePath = localImagePath,
        isbn10 = null,
        isbn13 = null,
        pages = null,
        audioSeconds = null,
        authors = emptyList(),
        releaseYear = 2020,
        format = "",
        owned = false,
    )

    private fun buildListBook(
        shownEdition: BookEdition?,
        book: Book? = null,
        userTags: List<UserTag> = emptyList(),
    ) = ListBook(
        listBookId = 40,
        listId = 5,
        bookId = shownEdition?.bookId ?: 1,
        editionId = shownEdition?.id ?: 9,
        book = book,
        edition = shownEdition,
        shownEdition = shownEdition,
        userTags = userTags,
    )

    private fun BookCardUiModel.stripLabels(): List<String>? =
        variant.shouldBeInstanceOf<BookCardVariant.Row>().text.tagStrip?.chips?.map { it.label }
    // endregion
    @Nested
    inner class ToLibraryBookCard {
        @Test
        fun `carries the book it was built from and the layout it was built for`() {
            // ----- Arrange -----
            val book = stubBook(id = 1)

            // ----- Act -----
            val result = book.onShelf().toLibraryBookCard(inputs = bookInputs())

            // ----- Assert -----
            result.book shouldBeSameInstanceAs book
            result.layout shouldBe LibraryGridLayout.LIST_COMPACT
            result.model.decorations.pressBehaviour shouldBe BookCardDecorations.Press.TapAndLongPress
        }

        @Test
        fun `outside selection mode a card carries no selection mark`() {
            // ----- Arrange -----
            val book = stubBook(id = 1)

            // ----- Act -----
            val result = book.onShelf().toLibraryBookCard(inputs = bookInputs(selectedBookIds = setOf(1)))

            // ----- Assert -----
            result.model.decorations.selection.shouldBeNull()
        }

        @Test
        fun `in selection mode a card is marked by whether its book is selected`() {
            // ----- Arrange -----
            val inputs = bookInputs(
                selectionMode = true,
                selectedBookIds = setOf(1),
            )

            // ----- Act -----
            val selected = stubBook(id = 1).onShelf().toLibraryBookCard(inputs = inputs)
            val unselected = stubBook(id = 2).onShelf().toLibraryBookCard(inputs = inputs)

            // ----- Assert -----
            selected.model.decorations.selection shouldBe BookCardSelection.Multiple(selected = true)
            unselected.model.decorations.selection shouldBe BookCardSelection.Multiple(selected = false)
        }

        @Test
        fun `the menu marks a read book as read`() {
            // ----- Arrange -----
            val book = stubBook(
                id = 1,
                status = BookStatus.Read,
            )

            // ----- Act -----
            val result = book.onShelf().toLibraryBookCard(inputs = bookInputs())

            // ----- Assert -----
            result.menu.isRead shouldBe true
            result.menu.isPaused shouldBe false
        }

        @Test
        fun `the menu marks a paused book as paused`() {
            // ----- Arrange -----
            val book = stubBook(
                id = 1,
                status = BookStatus.Paused,
            )

            // ----- Act -----
            val result = book.onShelf().toLibraryBookCard(inputs = bookInputs())

            // ----- Assert -----
            result.menu.isRead shouldBe false
            result.menu.isPaused shouldBe true
        }

        @Test
        fun `a book row carries only the tags on its own shelf row`() {
            // ----- Arrange -----
            val inputs = bookInputs()

            // ----- Act -----
            val tagged = stubBook(id = 1).onShelf(userTags = listOf(cozy)).toLibraryBookCard(inputs = inputs)
            val untagged = stubBook(id = 2).onShelf().toLibraryBookCard(inputs = inputs)

            // ----- Assert -----
            tagged.model.stripLabels() shouldBe listOf("cozy")
            untagged.model.stripLabels().shouldBeNull()
        }

        @Test
        fun `a card shows the deadline on its own shelf row`() {
            // ----- Arrange -----
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())

            val inputs = bookInputs()

            val deadline = BookDeadline(
                bookId = 1,
                deadlineDate = today.plus(DatePeriod(days = 10)),
                setAt = today,
                initialPerDay = 10f,
                unit = DeadlineUnit.PAGES,
            )

            // ----- Act -----
            val tracked = stubBook(
                id = 1,
                pages = 100,
            ).onShelf(deadline = deadline).toLibraryBookCard(inputs = inputs)

            val untracked = stubBook(
                id = 2,
                pages = 100,
            ).onShelf().toLibraryBookCard(inputs = inputs)

            // ----- Assert -----
            tracked.model.variant.shouldBeInstanceOf<BookCardVariant.Row>().trailing
                .shouldBeInstanceOf<BookCardTrailing.Badge>()

            untracked.model.variant.shouldBeInstanceOf<BookCardVariant.Row>().trailing.shouldBeNull()
        }
    }

    @Nested
    inner class ToLibraryEditionCard {
        @Test
        fun `carries the shown edition and its list row id`() {
            // ----- Arrange -----
            val edition = buildEdition(url = "https://covers/edition.jpg")

            // ----- Act -----
            val result = buildListBook(shownEdition = edition).toLibraryEditionCard(inputs = editionInputs())

            // ----- Assert -----
            val card = result.shouldNotBeNull()
            card.edition shouldBe edition
            card.listBookId shouldBe 40
            card.layout shouldBe LibraryGridLayout.LIST_LARGE
        }

        @Test
        fun `a row without a shown edition yields no card`() {
            // ----- Arrange -----
            val listBook = buildListBook(shownEdition = null)

            // ----- Act -----
            val result = listBook.toLibraryEditionCard(inputs = editionInputs())

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `an edition without any cover falls back to its book's cover`() {
            // ----- Arrange -----
            val listBook = buildListBook(
                shownEdition = buildEdition(),
                book = stubBook(
                    id = 1,
                    coverUrl = "https://covers/book.jpg",
                ),
            )

            // ----- Act -----
            val result = listBook.toLibraryEditionCard(inputs = editionInputs())

            // ----- Assert -----
            result.shouldNotBeNull().edition.url shouldBe "https://covers/book.jpg"
        }

        @Test
        fun `an edition with a local cover keeps it`() {
            // ----- Arrange -----
            val listBook = buildListBook(
                shownEdition = buildEdition(localImagePath = "/covers/9.jpg"),
                book = stubBook(
                    id = 1,
                    coverUrl = "https://covers/book.jpg",
                ),
            )

            // ----- Act -----
            val result = listBook.toLibraryEditionCard(inputs = editionInputs())

            // ----- Assert -----
            val edition = result.shouldNotBeNull().edition
            edition.url.shouldBeNull()
            edition.localImagePath shouldBe "/covers/9.jpg"
        }

        @Test
        fun `an edition row carries the tags on its list row`() {
            // ----- Arrange -----
            val listBook = buildListBook(
                shownEdition = buildEdition(bookId = 1),
                userTags = listOf(cozy),
            )

            // ----- Act -----
            val result = listBook.toLibraryEditionCard(inputs = editionInputs())

            // ----- Assert -----
            result.shouldNotBeNull().model.stripLabels() shouldBe listOf("cozy")
        }
    }
}

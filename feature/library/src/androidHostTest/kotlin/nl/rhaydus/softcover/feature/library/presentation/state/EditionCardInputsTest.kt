package nl.rhaydus.softcover.feature.library.presentation.state

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import nl.rhaydus.softcover.core.component.bookcard.BookCardDecorations
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class EditionCardInputsTest {
    // region Fixtures
    private val listTab = LibraryTab.CustomList(
        listId = 5,
        listName = "Favourites",
    )

    private fun buildState(
        ranked: Boolean,
        isRearranging: Boolean = true,
    ) = LibraryUiState(
        visibleTabs = persistentListOf(LibraryTab.All, listTab),
        sortModeByTab = persistentMapOf(listTab.id to LibrarySortMode.ORDER),
        listSummaries = persistentListOf(
            BookListSummary(
                id = listTab.listId,
                name = listTab.listName,
                slug = "favourites",
                ranked = ranked,
                bookCount = 3,
            ),
        ),
        isRearranging = isRearranging,
    )
    // endregion
    @Nested
    inner class EditionCardInputsFor {
        @Test
        fun `a tab that is not a custom list has no inputs`() {
            // ----- Arrange -----
            val state = buildState(ranked = true)

            // ----- Act -----
            val result = state.editionCardInputsFor(tabId = LibraryTab.All.id)

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `cards are inert while a ranked list is rearranged`() {
            // ----- Arrange -----
            val state = buildState(ranked = true)

            // ----- Act -----
            val result = state.editionCardInputsFor(tabId = listTab.id)

            // ----- Assert -----
            result.shouldNotBeNull().press shouldBe BookCardDecorations.Press.None
        }

        @Test
        fun `an unranked list keeps its cards tappable under the rearrange flag`() {
            // ----- Arrange -----
            val state = buildState(ranked = false)

            // ----- Act -----
            val result = state.editionCardInputsFor(tabId = listTab.id)

            // ----- Assert -----
            result.shouldNotBeNull().press shouldBe BookCardDecorations.Press.Tap
        }

        @Test
        fun `a ranked list outside rearranging keeps its cards tappable`() {
            // ----- Arrange -----
            val state = buildState(
                ranked = true,
                isRearranging = false,
            )

            // ----- Act -----
            val result = state.editionCardInputsFor(tabId = listTab.id)

            // ----- Assert -----
            result.shouldNotBeNull().press shouldBe BookCardDecorations.Press.Tap
        }
    }
}

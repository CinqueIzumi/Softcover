package nl.rhaydus.softcover.feature.library.presentation.state

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import nl.rhaydus.softcover.core.component.bookcard.BookCardDecorations
import nl.rhaydus.softcover.core.domain.model.LibraryGridLayout
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.UserBookStatus
import nl.rhaydus.softcover.core.presentation.model.LibraryTab
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookCardInputsTest {
    // region Fixtures
    private val readingTab = LibraryTab.Status.of(UserBookStatus.CURRENTLY_READING)

    private fun buildState(
        tab: LibraryTab = readingTab,
        sortMode: LibrarySortMode = LibrarySortMode.MANUAL,
        selectionMode: Boolean = false,
        isRearranging: Boolean = false,
    ) = LibraryUiState(
        visibleTabs = persistentListOf(tab),
        sortModeByTab = persistentMapOf(tab.id to sortMode),
        gridLayout = LibraryGridLayout.LIST_COMPACT,
        selectionMode = selectionMode,
        isRearranging = isRearranging,
    )
    // endregion
    @Nested
    inner class BookCardInputsFor {
        @Test
        fun `a tab that is not visible has no inputs`() {
            // ----- Arrange -----
            val state = buildState()

            // ----- Act -----
            val result = state.bookCardInputsFor(tabId = "list-1")

            // ----- Assert -----
            result.shouldBeNull()
        }

        @Test
        fun `cards take tap and long press outside selection and rearranging`() {
            // ----- Arrange -----
            val state = buildState()

            // ----- Act -----
            val result = state.bookCardInputsFor(tabId = readingTab.id)

            // ----- Assert -----
            result.shouldNotBeNull().press shouldBe BookCardDecorations.Press.TapAndLongPress
            result.layout shouldBe LibraryGridLayout.LIST_COMPACT
        }

        @Test
        fun `cards take a plain tap in selection mode`() {
            // ----- Arrange -----
            val state = buildState(selectionMode = true)

            // ----- Act -----
            val result = state.bookCardInputsFor(tabId = readingTab.id)

            // ----- Assert -----
            result.shouldNotBeNull().press shouldBe BookCardDecorations.Press.Tap
        }

        @Test
        fun `cards are inert while a manually sorted status tab is rearranged`() {
            // ----- Arrange -----
            val state = buildState(isRearranging = true)

            // ----- Act -----
            val result = state.bookCardInputsFor(tabId = readingTab.id)

            // ----- Assert -----
            result.shouldNotBeNull().press shouldBe BookCardDecorations.Press.None
        }

        @Test
        fun `selection wins over a rearrange flag`() {
            // ----- Arrange -----
            val state = buildState(
                selectionMode = true,
                isRearranging = true,
            )

            // ----- Act -----
            val result = state.bookCardInputsFor(tabId = readingTab.id)

            // ----- Assert -----
            result.shouldNotBeNull().press shouldBe BookCardDecorations.Press.Tap
        }

        @Test
        fun `the All tab never goes inert`() {
            // ----- Arrange -----
            val state = buildState(
                tab = LibraryTab.All,
                isRearranging = true,
            )

            // ----- Act -----
            val result = state.bookCardInputsFor(tabId = LibraryTab.All.id)

            // ----- Assert -----
            result.shouldNotBeNull().press shouldBe BookCardDecorations.Press.TapAndLongPress
        }
    }
}

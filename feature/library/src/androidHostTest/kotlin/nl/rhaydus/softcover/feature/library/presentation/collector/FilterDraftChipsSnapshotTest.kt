package nl.rhaydus.softcover.feature.library.presentation.collector

import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentMapOf
import nl.rhaydus.softcover.core.component.chip.ChipUiModel
import nl.rhaydus.softcover.core.component.chip.toChipSet
import nl.rhaydus.softcover.core.domain.model.ShelfFacets
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.UserTag
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryFilterChips
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryFilterDraft
import nl.rhaydus.softcover.feature.library.presentation.state.LibraryFilterValue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class FilterDraftChipsSnapshotTest {
    @Nested
    inner class Compute {
        @Test
        fun `compute returns null while the draft is null (sheet closed)`() {
            // ----- Arrange -----
            val snapshot = FilterDraftChipsSnapshot(
                draft = null,
                filterChipsByTab = persistentMapOf(),
                facets = null,
                resultCount = 0,
            )

            // ----- Act -----
            val selection = snapshot.compute()

            // ----- Assert -----
            selection shouldBe null
        }

        @Test
        fun `compute falls back to an empty LibraryFilterChips when the draft's tab has no entry in filterChipsByTab`() {
            // ----- Arrange -----
            val snapshot = FilterDraftChipsSnapshot(
                draft = LibraryFilterDraft(tabId = "all"),
                filterChipsByTab = persistentMapOf(),
                facets = null,
                resultCount = 0,
            )

            // ----- Act -----
            val selection = snapshot.compute()

            // ----- Assert -----
            selection?.ownershipChips shouldBe emptyList()
            selection?.resultCount shouldBe 0
        }

        @Test
        fun `compute resolves chips for the draft's own tab out of filterChipsByTab`() {
            // ----- Arrange -----
            val ebookValue = LibraryFilterValue.Format(value = "ebook")

            val chips = LibraryFilterChips(
                formatChips = listOf(
                    ChipUiModel(
                        key = "format:ebook",
                        label = "ebook",
                    ) to ebookValue,
                ).toChipSet(),
            )

            val snapshot = FilterDraftChipsSnapshot(
                draft = LibraryFilterDraft(tabId = "read"),
                filterChipsByTab = persistentMapOf(
                    "all" to LibraryFilterChips(),
                    "read" to chips,
                ),
                facets = null,
                resultCount = 0,
            )

            // ----- Act -----
            val selection = snapshot.compute()

            // ----- Assert -----
            selection?.formatChips?.map { it.key } shouldBe listOf("format:ebook")
        }

        @Test
        fun `compute reports the supplied resultCount as the sheet's result count`() {
            // ----- Arrange -----
            val snapshot = FilterDraftChipsSnapshot(
                draft = LibraryFilterDraft(tabId = "all"),
                filterChipsByTab = persistentMapOf(),
                facets = null,
                resultCount = 7,
            )

            // ----- Act -----
            val selection = snapshot.compute()

            // ----- Assert -----
            selection?.resultCount shouldBe 7
        }

        @Test
        fun `compute builds the tag summaries from the facets' user tags`() {
            // ----- Arrange -----
            val snapshot = FilterDraftChipsSnapshot(
                draft = LibraryFilterDraft(tabId = "read"),
                filterChipsByTab = persistentMapOf(),
                facets = ShelfFacets(
                    tags = emptyList(),
                    userTags = listOf(
                        UserTag(
                            name = "cozy",
                            category = TagCategory.MOOD,
                            count = 4,
                        ),
                    ),
                    formats = emptyList(),
                    releaseYears = emptyList(),
                    readYears = emptyList(),
                    hasOwned = false,
                    maxRating = 0.0,
                    hasInProgress = false,
                    hasFinished = false,
                    hasDeadline = false,
                ),
                resultCount = 0,
            )

            // ----- Act -----
            val selection = snapshot.compute()

            // ----- Assert -----
            selection?.yourTags?.tagChips?.map { it.label } shouldBe listOf("cozy · 4")
        }
    }
}

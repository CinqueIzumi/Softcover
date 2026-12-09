package nl.rhaydus.softcover.feature.library.presentation.state

import nl.rhaydus.softcover.core.component.chip.ChipSet
import nl.rhaydus.softcover.core.component.chip.ChipUiModel

/**
 * The Filter sheet's facet chip rows for one tab. Mirrors [LibraryFilterOptions]'s facet shape
 * one-for-one, so a facet with no available values is simply an empty [ChipSet] here too.
 *
 * None of these chips carry [ChipUiModel.selected]; it is resolved against the open draft in
 * [LibraryFilterSheetSelection], so a draft edit never recomputes these.
 */
internal data class LibraryFilterChips(
    val ownershipChips: ChipSet<LibraryFilterValue> = ChipSet(),
    val formatChips: ChipSet<LibraryFilterValue> = ChipSet(),
    val releaseYearChips: ChipSet<LibraryFilterValue> = ChipSet(),
    val readYearChips: ChipSet<LibraryFilterValue> = ChipSet(),
    val ratingChips: ChipSet<LibraryFilterValue> = ChipSet(),
) {
    val isEmpty: Boolean
        get() = ownershipChips.isEmpty &&
            formatChips.isEmpty &&
            releaseYearChips.isEmpty &&
            readYearChips.isEmpty &&
            ratingChips.isEmpty

    operator fun get(key: String): LibraryFilterValue? =
        ownershipChips[key]
            ?: formatChips[key]
            ?: releaseYearChips[key]
            ?: readYearChips[key]
            ?: ratingChips[key]
}

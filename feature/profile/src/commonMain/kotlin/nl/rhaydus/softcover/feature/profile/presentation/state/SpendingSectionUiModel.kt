package nl.rhaydus.softcover.feature.profile.presentation.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList

/**
 * What the books read in scope cost, the lead currency first.
 *
 * @property caption blank when no book in scope has a price.
 * @property emptyLine set when no book in scope has a price, where [spent] and [typical] are null and [blocks]
 * is empty; the loading stand-in has none.
 * @property blocks the lead currency's split by source, then one block per other currency.
 */
@Immutable
internal data class SpendingSectionUiModel(
    val title: String,
    val caption: String,
    val emptyLine: String?,
    val spent: VersusCellUiModel?,
    val typical: VersusCellUiModel?,
    val blocks: ImmutableList<SpendBlockUiModel>,
    val isLoading: Boolean,
)

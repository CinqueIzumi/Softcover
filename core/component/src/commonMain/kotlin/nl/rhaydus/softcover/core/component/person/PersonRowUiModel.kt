package nl.rhaydus.softcover.core.component.person

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import nl.rhaydus.softcover.core.component.gallery.UiModelPreviews

/**
 * A person in a list. [Pick] is a row in a selection sheet; [Link] opens the person's page.
 *
 * @property initial The avatar's initial; empty draws the account glyph instead.
 */
@Immutable
sealed interface PersonRowUiModel<K> {
    val key: K
    val name: String
    val initial: String

    data class Pick<K>(
        override val key: K,
        override val name: String,
        override val initial: String,
        val selected: Boolean,
    ) : PersonRowUiModel<K>

    /** @property isLoading Lays out the model as given with the avatar and both text lines masked, and is not clickable. */
    data class Link<K>(
        override val key: K,
        override val name: String,
        override val initial: String,
        val caption: String? = null,
        val isLoading: Boolean = false,
    ) : PersonRowUiModel<K>

    companion object : UiModelPreviews<PersonRowUiModel<String>> {
        override val previews: ImmutableMap<String, PersonRowUiModel<String>> = persistentMapOf(
            "Pick" to Pick(
                key = "sam",
                name = "Sam",
                initial = "S",
                selected = false,
            ),
            "Pick, selected" to Pick(
                key = "sam",
                name = "Sam",
                initial = "S",
                selected = true,
            ),
            "Pick, no initial" to Pick(
                key = "emoji",
                name = "🙂",
                initial = "",
                selected = false,
            ),
            "Link" to Link(
                key = "sam",
                name = "Sam",
                initial = "S",
            ),
            "Link, caption" to Link(
                key = "sam",
                name = "Sam",
                initial = "S",
                caption = "Colleague · 4 recommended · 3 read",
            ),
            "Link, loading" to Link(
                key = "sam",
                name = "Sam Whitfield",
                initial = "S",
                caption = "Colleague · 4 recommended · 3 read",
                isLoading = true,
            ),
        )
    }
}

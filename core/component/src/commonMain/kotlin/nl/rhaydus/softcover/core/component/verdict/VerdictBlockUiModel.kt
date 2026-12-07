package nl.rhaydus.softcover.core.component.verdict

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import nl.rhaydus.softcover.core.component.gallery.UiModelPreviews
import nl.rhaydus.softcover.core.component.richtext.RichTextParagraph
import nl.rhaydus.softcover.core.component.richtext.RichTextRun
import nl.rhaydus.softcover.core.component.richtext.RichTextUiModel
import nl.rhaydus.softcover.core.component.richtext.RichTextVariant

/** What [VerdictBlock] renders: the invitation to rate ([Empty]) or the reader's verdict ([Filled]). */
@Immutable
sealed interface VerdictBlockUiModel {
    /** No rating and no review yet. */
    data object Empty : VerdictBlockUiModel

    /**
     * A verdict with content. At least one of [rating] and [review] is non-null, and a non-null
     * [review] is never blank — the mapper returns [Empty] otherwise.
     */
    data class Filled(
        val rating: Double?,
        val review: RichTextUiModel?,
        val hasSpoilers: Boolean,
    ) : VerdictBlockUiModel

    companion object : UiModelPreviews<VerdictBlockUiModel> {
        override val previews: ImmutableMap<String, VerdictBlockUiModel> = persistentMapOf(
            "Empty" to Empty,
            "Rating only" to Filled(
                rating = 4.0,
                review = null,
                hasSpoilers = false,
            ),
            "Review only" to Filled(
                rating = null,
                review = RichTextUiModel.previews.getValue("Plain prose"),
                hasSpoilers = false,
            ),
            "Rating and review" to Filled(
                rating = 4.5,
                review = RichTextUiModel.previews.getValue("A concealed spoiler"),
                hasSpoilers = true,
            ),
            "Long review" to Filled(
                rating = 3.5,
                review = RichTextUiModel(
                    paragraphs = persistentListOf(
                        RichTextParagraph(
                            runs = persistentListOf(
                                RichTextRun(
                                    text = "The first hundred pages are all weather and waiting, and I nearly put it " +
                                        "down twice. Then the letters start arriving and the whole book tilts: every " +
                                        "slow scene from the opening turns out to have been load-bearing. ",
                                ),
                                RichTextRun(
                                    text = "I have not been this wrong about a book in years.",
                                    bold = true,
                                ),
                            ),
                        ),
                        RichTextParagraph(
                            runs = persistentListOf(
                                RichTextRun(
                                    text = "The middle sags a little under its own cleverness, and one subplot about " +
                                        "the brother goes nowhere I could find. But the last chapter earns all of " +
                                        "it, and I closed the book wanting to start again from the first line with " +
                                        "what I now knew. A patient, stubborn, generous novel that asks for more " +
                                        "attention than most and pays it back with interest.",
                                ),
                            ),
                        ),
                    ),
                    variant = RichTextVariant.Verdict,
                ),
                hasSpoilers = false,
            ),
        )
    }
}

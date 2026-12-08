package nl.rhaydus.softcover.feature.profile.presentation.mapper

import nl.rhaydus.softcover.core.component.callout.CalloutActionUiModel
import nl.rhaydus.softcover.core.component.callout.CalloutUiModel
import nl.rhaydus.softcover.core.component.callout.CalloutVariant
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon

private const val LIBRARY_UPDATE_EYEBROW = "Updating your library"
private const val LIBRARY_UPDATE_FAILED_BODY =
    "Couldn't fetch the rest of your books. Open this page again to pick up where it left off."

internal fun libraryUpdateCallout(
    total: Int,
    remaining: Int,
): CalloutUiModel = CalloutUiModel(
    variant = CalloutVariant.Neutral(icon = SoftcoverIcon.Info),
    eyebrow = LIBRARY_UPDATE_EYEBROW,
    body = "This update keeps more detail for your stats, so ${yourBooks(total)} being fetched again. " +
        "It only happens once, and your stats fill in when it's done.",
    callToAction = CalloutActionUiModel.Progress(
        fraction = ((total - remaining).toFloat() / total).coerceIn(
            minimumValue = 0f,
            maximumValue = 1f,
        ),
    ),
)

internal fun libraryUpdateFailedCallout(): CalloutUiModel = CalloutUiModel(
    variant = CalloutVariant.Neutral(icon = SoftcoverIcon.Info),
    eyebrow = LIBRARY_UPDATE_EYEBROW,
    body = LIBRARY_UPDATE_FAILED_BODY,
)

private fun yourBooks(total: Int): String = if (total == 1) "your 1 book is" else "your $total books are"

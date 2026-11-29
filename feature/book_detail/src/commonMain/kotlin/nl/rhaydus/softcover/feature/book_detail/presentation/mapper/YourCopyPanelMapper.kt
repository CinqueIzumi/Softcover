package nl.rhaydus.softcover.feature.book_detail.presentation.mapper

import kotlinx.collections.immutable.persistentListOf
import nl.rhaydus.softcover.core.component.yourcopy.YourCopyPanelUiModel
import nl.rhaydus.softcover.core.component.yourcopy.YourCopyRowUiModel
import nl.rhaydus.softcover.core.component.yourcopy.YourCopyTrailing
import nl.rhaydus.softcover.core.component.yourcopy.YourCopyValue
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.core.domain.model.AcquisitionSource
import nl.rhaydus.softcover.core.domain.model.BookCopy
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.Currency
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.uibinding.acquisition.toLabel
import nl.rhaydus.softcover.core.uibinding.money.toLabel as toPriceLabel

internal const val WHERE_YOU_GOT_IT_ROW_KEY = "where-you-got-it"

internal fun BookCopy.toYourCopyPanel(
    currencies: List<Currency>,
    recommendations: List<BookRecommendation>,
    recommenders: List<Recommender>,
): YourCopyPanelUiModel<String> = YourCopyPanelUiModel(
    rows = persistentListOf(
        YourCopyRowUiModel(
            key = WHERE_YOU_GOT_IT_ROW_KEY,
            icon = SoftcoverIcon.ShoppingBag,
            label = "Where you got it",
            value = when (val stored = source) {
                is AcquisitionSource.Preset -> YourCopyValue.Set(text = stored.kind.toLabel())

                is AcquisitionSource.Other -> YourCopyValue.Set(text = stored.text)

                null -> YourCopyValue.Empty(invitation = "Add where you got it")
            },
            trailing = price?.let { paid ->
                currencies.firstOrNull { it.code == paid.currencyCode }
                    ?.let { YourCopyTrailing.Text(text = paid.toPriceLabel(currency = it)) }
            },
        ),
        toRecommendedByRow(
            recommendations = recommendations,
            recommenders = recommenders,
        ),
    ),
)

private fun toRecommendedByRow(
    recommendations: List<BookRecommendation>,
    recommenders: List<Recommender>,
): YourCopyRowUiModel<String> {
    val namesById = recommenders.associate { it.id to it.name }

    val people = recommendations.mapNotNull { recommendation ->
        namesById[recommendation.recommenderId]?.let { it to recommendation.note }
    }

    return YourCopyRowUiModel(
        key = RECOMMENDED_BY_ROW_KEY,
        icon = SoftcoverIcon.Group,
        label = "Recommended by",
        value = if (people.isEmpty()) {
            YourCopyValue.Empty(invitation = "Add who recommended it")
        } else {
            YourCopyValue.Set(text = people.map { it.first }.toNameList())
        },
        caption = people.singleOrNull()?.second?.trim()?.takeIf { it.isNotEmpty() }?.let { "“$it”" },
        trailing = YourCopyTrailing.Chevron,
    )
}

private fun List<String>.toNameList(): String = if (size <= 1) {
    joinToString()
} else {
    dropLast(1).joinToString(separator = ", ") + " and " + last()
}

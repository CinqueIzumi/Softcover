package nl.rhaydus.softcover.core.profile.domain.mapper

import nl.rhaydus.softcover.core.profile.domain.model.BookKind
import nl.rhaydus.softcover.core.profile.domain.model.PlotCharacterLean

private const val PLOT_BELOW = 41
private const val CHARACTER_FROM = 60

internal fun Int.toPlotCharacterLean(): PlotCharacterLean = when {
    this < PLOT_BELOW -> PlotCharacterLean.PLOT
    this < CHARACTER_FROM -> PlotCharacterLean.MIX
    else -> PlotCharacterLean.CHARACTER
}

internal fun Int.toBookKind(): BookKind? = when (toPlotCharacterLean()) {
    PlotCharacterLean.PLOT -> BookKind.PLOT
    PlotCharacterLean.MIX -> null
    PlotCharacterLean.CHARACTER -> BookKind.CHARACTER
}

package nl.rhaydus.softcover.feature.profile.presentation.mapper

import nl.rhaydus.softcover.core.component.chart.ChartTone

internal data class ChartEntry(
    val label: String,
    val count: Int,
    val tone: ChartTone,
)

package nl.rhaydus.softcover.feature.explore.data.mapper

import nl.rhaydus.softcover.core.database.model.ContinueSeriesSeedRow
import nl.rhaydus.softcover.feature.explore.domain.model.SeriesContinuationSeed

internal fun ContinueSeriesSeedRow.toDomain(): SeriesContinuationSeed = SeriesContinuationSeed(
    seriesId = seriesId,
    afterPosition = afterPosition,
)

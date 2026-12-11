package nl.rhaydus.softcover.core.profile.domain.mapper

import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.domain.model.ReadHistory

internal fun ReadHistory.addedOnOrNull(): LocalDate? = dateAdded.toLocalDateOrNull()

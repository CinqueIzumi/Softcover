package nl.rhaydus.softcover.core.progresssheet.presentation.mood

import nl.rhaydus.toad.UiState

internal data class MoodTestState(
    val moment: MoodMomentSheetState = MoodMomentSheetState(),
) : UiState

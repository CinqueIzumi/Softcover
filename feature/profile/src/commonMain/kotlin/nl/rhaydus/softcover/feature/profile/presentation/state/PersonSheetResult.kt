package nl.rhaydus.softcover.feature.profile.presentation.state

internal sealed interface PersonSheetResult {
    data object Remove : PersonSheetResult
}

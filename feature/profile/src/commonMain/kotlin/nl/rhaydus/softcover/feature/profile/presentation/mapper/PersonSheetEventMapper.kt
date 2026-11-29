package nl.rhaydus.softcover.feature.profile.presentation.mapper

import nl.rhaydus.softcover.feature.profile.presentation.action.OnAddPersonDismissedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnAddPersonFieldChangedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnAddPersonSaveClickAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnPersonSheetDismissedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnPersonSheetFieldChangedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnPersonSheetKeepAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnPersonSheetRemoveClickAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnPersonSheetRemoveConfirmedAction
import nl.rhaydus.softcover.feature.profile.presentation.action.OnPersonSheetSaveClickAction
import nl.rhaydus.softcover.feature.profile.presentation.action.PeopleAction
import nl.rhaydus.softcover.feature.profile.presentation.action.RecommenderAction
import nl.rhaydus.softcover.feature.profile.presentation.screen.section.PersonSheetEvent

internal fun PersonSheetEvent.toRecommenderAction(): RecommenderAction = when (this) {
    is PersonSheetEvent.FieldChanged -> OnPersonSheetFieldChangedAction(event = event)
    PersonSheetEvent.SaveClicked -> OnPersonSheetSaveClickAction()
    PersonSheetEvent.RemoveClicked -> OnPersonSheetRemoveClickAction()
    PersonSheetEvent.RemoveConfirmed -> OnPersonSheetRemoveConfirmedAction()
    PersonSheetEvent.Kept -> OnPersonSheetKeepAction()
    PersonSheetEvent.Dismissed -> OnPersonSheetDismissedAction()
}

internal fun PersonSheetEvent.toPeopleAction(): PeopleAction? = when (this) {
    is PersonSheetEvent.FieldChanged -> OnAddPersonFieldChangedAction(event = event)
    PersonSheetEvent.SaveClicked -> OnAddPersonSaveClickAction()
    PersonSheetEvent.Dismissed -> OnAddPersonDismissedAction()
    PersonSheetEvent.RemoveClicked, PersonSheetEvent.RemoveConfirmed, PersonSheetEvent.Kept -> null
}

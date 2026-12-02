package nl.rhaydus.softcover.showcase.live.person.action

import nl.rhaydus.softcover.showcase.live.person.event.PersonLiveEvent
import nl.rhaydus.softcover.showcase.live.person.screenmodel.PersonLiveDependencies
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveLocalVariables
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveUiState
import nl.rhaydus.toad.UiAction

internal sealed interface PersonLiveAction : UiAction<
    PersonLiveDependencies,
    PersonLiveUiState,
    PersonLiveEvent,
    PersonLiveLocalVariables,
>

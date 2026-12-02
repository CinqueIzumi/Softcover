package nl.rhaydus.softcover.showcase.live.person.screenmodel

import cafe.adriel.voyager.core.model.screenModelScope
import nl.rhaydus.common.AppDispatchers
import nl.rhaydus.softcover.showcase.live.person.event.PersonLiveEvent
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveLocalVariables
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveUiState
import nl.rhaydus.softcover.showcase.store.ShowcaseThemeStore
import nl.rhaydus.toad.Collector
import nl.rhaydus.toad.ToadScreenModel
import nl.rhaydus.toad.UiAction

internal class PersonLiveScreenModel(
    appDispatchers: AppDispatchers,
    themeStore: ShowcaseThemeStore,
    initializers: List<Collector<PersonLiveUiState, PersonLiveEvent, PersonLiveDependencies, PersonLiveLocalVariables>>,
) : ToadScreenModel<
        PersonLiveUiState,
        PersonLiveEvent,
        PersonLiveDependencies,
        Collector<PersonLiveUiState, PersonLiveEvent, PersonLiveDependencies, PersonLiveLocalVariables>,
        PersonLiveLocalVariables,
    >(
        initialState = PersonLiveUiState(),
        initialLocalVariables = PersonLiveLocalVariables(),
        initializers = initializers,
    ) {
    override val dependencies = PersonLiveDependencies(
        themeStore = themeStore,
        coroutineScope = screenModelScope,
        mainDispatcher = appDispatchers.main,
    )

    init {
        startInitializers()
    }

    fun runAction(
        action: UiAction<PersonLiveDependencies, PersonLiveUiState, PersonLiveEvent, PersonLiveLocalVariables>,
    ) = dispatch(action = action)
}

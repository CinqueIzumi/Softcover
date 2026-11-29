package nl.rhaydus.softcover.showcase.live.person.screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import nl.rhaydus.designsystem.theme.Spacing
import nl.rhaydus.softcover.core.component.chrome.ChromeIconButton
import nl.rhaydus.softcover.core.component.control.Toggle
import nl.rhaydus.softcover.core.component.control.ToggleEvent
import nl.rhaydus.softcover.core.component.divider.Divider
import nl.rhaydus.softcover.core.component.header.SectionHeader
import nl.rhaydus.softcover.core.component.person.PersonForm
import nl.rhaydus.softcover.core.component.person.PersonRow
import nl.rhaydus.softcover.core.component.person.PersonRowEvent
import nl.rhaydus.softcover.core.component.topbar.TopBar
import nl.rhaydus.softcover.core.component.topbar.TopBarEvent
import nl.rhaydus.softcover.core.designsystem.presentation.icon.SoftcoverIcon
import nl.rhaydus.softcover.showcase.appearance.action.OnAppearanceClickedAction
import nl.rhaydus.softcover.showcase.appearance.action.OnBackClickedAction
import nl.rhaydus.softcover.showcase.appearance.screen.AppearanceSheetHost
import nl.rhaydus.softcover.showcase.live.person.action.OnLoadingToggledAction
import nl.rhaydus.softcover.showcase.live.person.action.OnPersonFormEditedAction
import nl.rhaydus.softcover.showcase.live.person.action.OnPersonToggledAction
import nl.rhaydus.softcover.showcase.live.person.event.PersonLiveEvent
import nl.rhaydus.softcover.showcase.live.person.screenmodel.PersonLiveDependencies
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveLocalVariables
import nl.rhaydus.softcover.showcase.live.person.state.PersonLiveUiState
import nl.rhaydus.toad.UiAction

@Composable
internal fun PersonLiveLayout(
    state: PersonLiveUiState,
    runAction: (UiAction<PersonLiveDependencies, PersonLiveUiState, PersonLiveEvent, PersonLiveLocalVariables>) -> Unit,
) {
    Scaffold(
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = {
            TopBar(
                model = state.topBar,
                onEvent = { event ->
                    when (event) {
                        TopBarEvent.BackClicked -> runAction(OnBackClickedAction(backEvent = PersonLiveEvent.NavigateBack))
                    }
                },
            ) { colors ->
                ChromeIconButton(
                    icon = SoftcoverIcon.Palette,
                    contentDescription = "Appearance",
                    tooltip = "Appearance",
                    onClick = { runAction(OnAppearanceClickedAction()) },
                    colors = colors,
                )
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(
                start = Spacing.xl,
                end = Spacing.xl,
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
        ) {
            item {
                SectionHeader(model = state.pickHeader)
            }

            items(items = state.pick, key = { "pick-${it.key}" }) { person ->
                PersonRow(
                    model = person,
                    onEvent = { event ->
                        when (event) {
                            is PersonRowEvent.Clicked -> runAction(OnPersonToggledAction(key = event.key))
                        }
                    },
                )

                Divider()
            }

            item {
                SectionHeader(model = state.linkHeader)

                Toggle(
                    model = state.loadingToggle,
                    onEvent = { event ->
                        when (event) {
                            is ToggleEvent.Toggled -> runAction(OnLoadingToggledAction(loading = event.checked))
                        }
                    },
                )
            }

            items(items = state.link, key = { "link-${it.key}" }) { person ->
                PersonRow(
                    model = person,
                    onEvent = {},
                )
            }

            item {
                SectionHeader(model = state.formHeader)

                PersonForm(
                    model = state.form,
                    onEvent = { runAction(OnPersonFormEditedAction(event = it)) },
                )
            }
        }
    }

    AppearanceSheetHost(
        appearance = state.appearance,
        runAction = runAction,
    )
}

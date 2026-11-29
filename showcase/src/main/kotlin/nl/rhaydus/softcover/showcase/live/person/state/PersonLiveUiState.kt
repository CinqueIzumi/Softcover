package nl.rhaydus.softcover.showcase.live.person.state

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import nl.rhaydus.softcover.core.component.control.ToggleUiModel
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.person.PersonFormUiModel
import nl.rhaydus.softcover.core.component.person.PersonRowUiModel
import nl.rhaydus.softcover.core.component.topbar.TopBarUiModel
import nl.rhaydus.softcover.showcase.appearance.state.AppearanceState
import nl.rhaydus.softcover.showcase.appearance.state.AppearanceUiState
import nl.rhaydus.softcover.showcase.live.person.mapper.personForm
import nl.rhaydus.softcover.showcase.live.person.mapper.personFormHeader
import nl.rhaydus.softcover.showcase.live.person.mapper.personLinkHeader
import nl.rhaydus.softcover.showcase.live.person.mapper.personLinkRows
import nl.rhaydus.softcover.showcase.live.person.mapper.personLiveTopBar
import nl.rhaydus.softcover.showcase.live.person.mapper.personLoadingToggle
import nl.rhaydus.softcover.showcase.live.person.mapper.personPickHeader
import nl.rhaydus.softcover.showcase.live.person.mapper.personPickRows

@Immutable
internal data class PersonLiveUiState(
    val topBar: TopBarUiModel = personLiveTopBar(),
    val pickHeader: SectionHeaderUiModel = personPickHeader(),
    val pick: ImmutableList<PersonRowUiModel.Pick<String>> = personPickRows(),
    val linkHeader: SectionHeaderUiModel = personLinkHeader(),
    val link: ImmutableList<PersonRowUiModel.Link<String>> = personLinkRows(),
    val loadingToggle: ToggleUiModel = personLoadingToggle(loading = false),
    val formHeader: SectionHeaderUiModel = personFormHeader(),
    val form: PersonFormUiModel = personForm(),
    override val appearance: AppearanceState = AppearanceState(),
) : AppearanceUiState<PersonLiveUiState> {
    override fun withAppearance(appearance: AppearanceState): PersonLiveUiState = copy(appearance = appearance)
}

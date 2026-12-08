package nl.rhaydus.softcover.feature.onboarding.presentation.state

import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import nl.rhaydus.softcover.core.component.header.SectionHeaderUiModel
import nl.rhaydus.softcover.core.component.sheet.LoadingSheetUiModel
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.feature.onboarding.presentation.model.IntroScreen
import nl.rhaydus.toad.UiState

internal data class OnboardingUiState(
    val signInInFlight: Boolean = false,
    /** Non-null only while a desktop sign-in is waiting for the browser to finish. */
    val pendingAuthorizationUrl: String? = null,
    val signInLinkCopied: Boolean = false,
    val signInNotice: String? = null,
    val loadingSheet: SheetSession<LoadingSheetUiModel, SignInCompleted> = SheetSession.Closed,

    /** The persistent top bar's header for each pager page. */
    val pageHeaders: ImmutableMap<IntroScreen, SectionHeaderUiModel.Section> = persistentMapOf(
        IntroScreen.FIRST to SectionHeaderUiModel.Section(eyebrow = "Welcome"),
        IntroScreen.SECOND to SectionHeaderUiModel.Section(eyebrow = "Connect"),
        IntroScreen.THIRD to SectionHeaderUiModel.Section(eyebrow = "Sign in"),
    ),
) : UiState

package nl.rhaydus.softcover.orchestration.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import nl.rhaydus.common.AppLog
import nl.rhaydus.platform.NetworkAvailabilityProvider
import nl.rhaydus.softcover.core.auth.domain.usecase.IsSignedInWithLegacyKeyUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.ObserveInterruptedSignInUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.ObservePendingAuthorizationUrlUseCase
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.dismissed
import nl.rhaydus.softcover.core.component.sheet.isOpen
import nl.rhaydus.softcover.core.component.sheet.open
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.core.component.sheet.withModel
import nl.rhaydus.softcover.core.designsystem.presentation.theme.SpinePalette
import nl.rhaydus.softcover.core.domain.account.ReAuthOutcome
import nl.rhaydus.softcover.core.domain.account.ReAuthenticateUseCase
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.softcover.core.domain.message.SessionExpiredNotifier
import nl.rhaydus.softcover.core.domain.model.ApplicationScope
import nl.rhaydus.softcover.core.domain.model.ThemeConfiguration
import nl.rhaydus.softcover.core.identity.domain.usecase.GetUserIdUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.DrainPendingListWritesUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetThemeConfigurationUseCase
import nl.rhaydus.softcover.core.presentation.error.onApiFailure
import nl.rhaydus.softcover.core.presentation.navigation.ExternalNavigationRequest
import nl.rhaydus.softcover.core.presentation.navigation.ExternalNavigationRequests
import nl.rhaydus.softcover.core.presentation.navigation.LibraryFilterRequests
import nl.rhaydus.softcover.core.presentation.session.SessionAuthenticator
import nl.rhaydus.softcover.core.presentation.state.ReAuthState
import nl.rhaydus.softcover.core.presentation.state.SplashState
import nl.rhaydus.softcover.core.uibinding.theme.toSpinePalette
import nl.rhaydus.softcover.orchestration.presentation.ReAuthLogOut
import nl.rhaydus.softcover.orchestration.presentation.ReAuthSheetUiModel
import nl.rhaydus.softcover.orchestration.presentation.SwitchSheetUiModel
import nl.rhaydus.softcover.orchestration.presentation.state.SwitchSheetState
import nl.rhaydus.softcover.orchestration.presentation.toReAuthNotice
import nl.rhaydus.softcover.orchestration.presentation.toSheetUiModel
import nl.rhaydus.softcover.orchestration.presentation.toSignInNotice
import nl.rhaydus.softcover.orchestration.usecase.ClaimLegacyPrivateRecordsUseCase
import nl.rhaydus.softcover.orchestration.usecase.RefreshLibraryOnStartUseCase

internal class MainActivityViewModel(
    private val getUserIdUseCase: GetUserIdUseCase,
    private val claimLegacyPrivateRecordsUseCase: ClaimLegacyPrivateRecordsUseCase,
    private val refreshLibraryOnStartUseCase: RefreshLibraryOnStartUseCase,
    getThemeConfigurationUseCase: GetThemeConfigurationUseCase,
    private val drainPendingListWritesUseCase: DrainPendingListWritesUseCase,
    private val reAuthenticateUseCase: ReAuthenticateUseCase,
    private val resetUserDataUseCase: ResetUserDataUseCase,
    private val isSignedInWithLegacyKeyUseCase: IsSignedInWithLegacyKeyUseCase,
    private val observePendingAuthorizationUrlUseCase: ObservePendingAuthorizationUrlUseCase,
    private val observeInterruptedSignInUseCase: ObserveInterruptedSignInUseCase,
    private val networkAvailabilityProvider: NetworkAvailabilityProvider,
    private val externalNavigationRequests: ExternalNavigationRequests,
    private val libraryFilterRequests: LibraryFilterRequests,
    private val applicationScope: ApplicationScope,
) : ViewModel(), SessionAuthenticator {
    private val _state = MutableStateFlow(SplashState())
    val state = _state.asStateFlow()

    val themeState: StateFlow<ThemeConfiguration> = getThemeConfigurationUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ThemeConfiguration(),
        )

    /**
     * The reader's spine colour as the design system's palette token, mapped here rather than in
     * [App][nl.rhaydus.softcover.orchestration.presentation.App] (`component-contract.md` R9 — a composable never calls a mapper).
     *
     * **Derived from [themeState] rather than held as a second `MutableStateFlow`.** Two flows that
     * have to be updated in lockstep are one forgotten `update` away from silently disagreeing, and
     * the failure mode is invisible: the app would simply paint the default palette forever while the
     * preference read correctly everywhere else. `map` cannot forget.
     */
    val spinePalette: StateFlow<SpinePalette> = themeState
        .map { it.colorPalette.toSpinePalette() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = ThemeConfiguration().colorPalette.toSpinePalette(),
        )

    private val reAuthSession = MutableStateFlow<SheetSession<ReAuthState, ReAuthLogOut>>(SheetSession.Closed)

    /** The re-auth sheet's model, or null while the sheet is not showing. */
    val reAuthSheet: StateFlow<ReAuthSheetUiModel?> = reAuthSession
        .map { it.toSheetUiModel() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    private val switchSession = MutableStateFlow<SheetSession<SwitchSheetState, Nothing>>(SheetSession.Closed)

    val switchSheet: StateFlow<SwitchSheetUiModel?> = switchSession
        .map { it.toSheetUiModel() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    private var signInJob: Job? = null

    init {
        initializeCollectors()
    }

    private fun initializeCollectors() {
        viewModelScope.launch {
            val userId = getUserIdUseCase().getOrElse { -1 }
            handleCollectedUserId(userId)
        }

        viewModelScope.launch {
            SessionExpiredNotifier.events.collect {
                if (_state.value.authenticated && switchSession.value.isOpen.not()) {
                    reAuthSession.update { session ->
                        if (session.isOpen) session else session.open(model = ReAuthState())
                    }
                }
            }
        }

        viewModelScope.launch {
            networkAvailabilityProvider.isOnline.collect { online ->
                switchSession.update { it.withModel { sheet -> sheet.copy(offline = online.not()) } }
            }
        }

        viewModelScope.launch {
            observePendingAuthorizationUrlUseCase().collect { url ->
                val awaitingBrowser = url != null

                reAuthSession.update { it.withModel { sheet -> sheet.copy(awaitingBrowser = awaitingBrowser) } }
                switchSession.update { it.withModel { sheet -> sheet.copy(awaitingBrowser = awaitingBrowser) } }
            }
        }

        viewModelScope.launch {
            var resumed = false

            combine(
                observeInterruptedSignInUseCase(),
                reAuthSession,
                switchSession,
            ) { interrupted, reAuth, switch ->
                interrupted to (reAuth.isOpen || switch.isOpen)
            }.collect { (interrupted, sheetOpen) ->
                if (interrupted.not()) {
                    resumed = false
                } else if (resumed.not() && sheetOpen) {
                    resumed = true

                    reAuthenticate()
                    onSwitchSignInClicked()
                }
            }
        }
    }

    /**
     * Accepts a request while the user is signed in or the sign-in state is still loading (a cold-start
     * request must survive until the shell composes); drops it once the user is known to be signed out.
     */
    fun onExternalNavigationRequest(request: ExternalNavigationRequest) {
        val current = _state.value

        if (current.isLoading || current.authenticated) {
            externalNavigationRequests.request(request = request)
        }
    }

    override fun setUserAuthenticated(authenticated: Boolean) {
        if (authenticated.not()) {
            externalNavigationRequests.clear()
            libraryFilterRequests.clear()
        }

        _state.update { it.copy(authenticated = authenticated) }
    }

    fun reAuthenticate() {
        if (reAuthSession.value.isOpen.not()) return

        if (signInJob?.isActive == true) return

        signInJob = viewModelScope.launch {
            reAuthSession.update {
                it.withModel { sheet ->
                    sheet.copy(
                        isSubmitting = true,
                        errorMessage = null,
                    )
                }
            }

            val notice = signInNotice(logOutOffered = true)

            reAuthSession.update { session ->
                if (notice == null) {
                    session.requestClose()
                } else {
                    session.withModel { sheet ->
                        sheet.copy(
                            isSubmitting = false,
                            errorMessage = notice,
                        )
                    }
                }
            }
        }
    }

    fun onSwitchSignInClicked() {
        if (switchSession.value.isOpen.not()) return

        if (signInJob?.isActive == true) return

        signInJob = viewModelScope.launch {
            switchSession.update {
                it.withModel { sheet ->
                    sheet.copy(
                        isSigningIn = true,
                        errorMessage = null,
                    )
                }
            }

            val notice = signInNotice(logOutOffered = false)

            switchSession.update { session ->
                if (notice == null) {
                    session.requestClose()
                } else {
                    session.withModel { sheet ->
                        sheet.copy(
                            isSigningIn = false,
                            errorMessage = notice,
                        )
                    }
                }
            }
        }
    }

    fun cancelSignIn() {
        signInJob?.cancel()
        signInJob = null

        reAuthSession.update { it.withModel { sheet -> sheet.copy(isSubmitting = false) } }
        switchSession.update { it.withModel { sheet -> sheet.copy(isSigningIn = false) } }
    }

    fun onSwitchDismissed() {
        switchSession.value = SheetSession.Closed
    }

    private suspend fun signInNotice(logOutOffered: Boolean): String? = reAuthenticateUseCase().fold(
        onSuccess = { outcome: ReAuthOutcome -> outcome.toSignInNotice(logOutOffered = logOutOffered) },
        onFailure = { error -> error.toReAuthNotice() },
    )

    fun onReAuthDismissed() {
        val pending = reAuthSession.value.dismissed()

        reAuthSession.value = SheetSession.Closed

        if (pending != null) logOut()
    }

    /** Escape hatch from the re-auth dialog: hides the sheet, then [onReAuthDismissed] logs out back to onboarding. */
    fun logOutFromReAuth() {
        reAuthSession.update { it.requestClose(pending = ReAuthLogOut) }
    }

    private fun logOut() {
        viewModelScope.launch {
            // Best-effort wipe: even if it fails we still drop to onboarding rather than trap the
            // user behind the dialog — but surface the failure so a partial wipe is diagnosable.
            resetUserDataUseCase()
                .onFailure { AppLog.e("Logout wipe from re-auth failed $it") }

            setUserAuthenticated(authenticated = false)
        }
    }

    private suspend fun handleCollectedUserId(userId: Int) {
        if (userId <= 0) {
            externalNavigationRequests.clear()
            libraryFilterRequests.clear()

            _state.update {
                it.copy(
                    isLoading = false,
                    authenticated = false,
                )
            }

            return
        }

        claimLegacyPrivateRecordsUseCase(userId = userId)

        _state.update {
            it.copy(
                isLoading = false,
                authenticated = true,
            )
        }

        applicationScope.scope.launch {
            refreshLibraryOnStartUseCase().onApiFailure()
        }

        applicationScope.scope.launch {
            drainPendingListWritesUseCase().onApiFailure()
        }

        if (isSignedInWithLegacyKeyUseCase()) {
            switchSession.update { session ->
                session.open(model = SwitchSheetState(offline = networkAvailabilityProvider.isOnline.value.not()))
            }
        }
    }
}

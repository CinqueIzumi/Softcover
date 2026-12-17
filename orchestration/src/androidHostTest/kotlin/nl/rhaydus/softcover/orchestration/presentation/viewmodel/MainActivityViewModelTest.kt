package nl.rhaydus.softcover.orchestration.presentation.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import nl.rhaydus.platform.NetworkAvailabilityProvider
import nl.rhaydus.softcover.core.auth.domain.usecase.IsSignedInWithLegacyKeyUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.ObserveInterruptedSignInUseCase
import nl.rhaydus.softcover.core.auth.domain.usecase.ObservePendingAuthorizationUrlUseCase
import nl.rhaydus.softcover.core.domain.account.ReAuthOutcome
import nl.rhaydus.softcover.core.domain.account.ReAuthenticateUseCase
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.softcover.core.domain.message.SessionExpiredNotifier
import nl.rhaydus.softcover.core.domain.model.ApplicationScope
import nl.rhaydus.softcover.core.domain.model.TagCategory
import nl.rhaydus.softcover.core.domain.model.ThemeConfiguration
import nl.rhaydus.softcover.core.identity.domain.usecase.GetUserIdUseCase
import nl.rhaydus.softcover.core.lists.domain.usecase.DrainPendingListWritesUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetThemeConfigurationUseCase
import nl.rhaydus.softcover.core.presentation.navigation.ExternalNavigationRequest
import nl.rhaydus.softcover.core.presentation.navigation.LibraryFilterRequests
import nl.rhaydus.softcover.core.presentation.navigation.LibraryTagFilterRequest
import nl.rhaydus.softcover.orchestration.navigation.ExternalNavigationRequestsImpl
import nl.rhaydus.softcover.orchestration.usecase.ClaimLegacyPrivateRecordsUseCase
import nl.rhaydus.softcover.orchestration.usecase.RefreshLibraryOnStartUseCase
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainActivityViewModelTest {
    private lateinit var getUserIdUseCase: GetUserIdUseCase
    private lateinit var claimLegacyPrivateRecordsUseCase: ClaimLegacyPrivateRecordsUseCase
    private lateinit var refreshLibraryOnStartUseCase: RefreshLibraryOnStartUseCase
    private lateinit var getThemeConfigurationUseCase: GetThemeConfigurationUseCase
    private lateinit var drainPendingListWritesUseCase: DrainPendingListWritesUseCase
    private lateinit var reAuthenticateUseCase: ReAuthenticateUseCase
    private lateinit var resetUserDataUseCase: ResetUserDataUseCase
    private lateinit var isSignedInWithLegacyKeyUseCase: IsSignedInWithLegacyKeyUseCase
    private lateinit var networkAvailabilityProvider: NetworkAvailabilityProvider
    private lateinit var online: MutableStateFlow<Boolean>
    private lateinit var observePendingAuthorizationUrlUseCase: ObservePendingAuthorizationUrlUseCase
    private lateinit var observeInterruptedSignInUseCase: ObserveInterruptedSignInUseCase
    private lateinit var pendingAuthorizationUrl: MutableStateFlow<String?>
    private lateinit var interruptedSignIn: MutableStateFlow<Boolean>
    private lateinit var externalNavigationRequests: ExternalNavigationRequestsImpl
    private lateinit var libraryFilterRequests: LibraryFilterRequests
    private lateinit var applicationScope: CoroutineScope
    private lateinit var viewModel: MainActivityViewModel

    @BeforeEach
    fun setUp() {
        val testDispatcher = UnconfinedTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        applicationScope = CoroutineScope(testDispatcher + SupervisorJob())

        getUserIdUseCase = mockk(relaxed = true)
        claimLegacyPrivateRecordsUseCase = mockk()
        refreshLibraryOnStartUseCase = mockk(relaxed = true)

        coEvery {
            claimLegacyPrivateRecordsUseCase(userId = any())
        } returns Result.success(Unit)

        getThemeConfigurationUseCase = mockk(relaxed = true)
        drainPendingListWritesUseCase = mockk(relaxed = true)
        reAuthenticateUseCase = mockk(relaxed = true)
        resetUserDataUseCase = mockk(relaxed = true)
        isSignedInWithLegacyKeyUseCase = mockk()
        networkAvailabilityProvider = mockk()
        online = MutableStateFlow(true)
        observePendingAuthorizationUrlUseCase = mockk()
        observeInterruptedSignInUseCase = mockk()
        pendingAuthorizationUrl = MutableStateFlow(null)
        interruptedSignIn = MutableStateFlow(false)

        every {
            observePendingAuthorizationUrlUseCase()
        } returns pendingAuthorizationUrl

        every {
            observeInterruptedSignInUseCase()
        } returns interruptedSignIn

        coEvery {
            isSignedInWithLegacyKeyUseCase()
        } returns false

        every {
            networkAvailabilityProvider.isOnline
        } returns online

        externalNavigationRequests = ExternalNavigationRequestsImpl()
        libraryFilterRequests = LibraryFilterRequests()

        coEvery {
            getUserIdUseCase()
        } returns Result.success(-1)

        every {
            getThemeConfigurationUseCase()
        } returns emptyFlow()

        viewModel = MainActivityViewModel(
            getUserIdUseCase = getUserIdUseCase,
            claimLegacyPrivateRecordsUseCase = claimLegacyPrivateRecordsUseCase,
            refreshLibraryOnStartUseCase = refreshLibraryOnStartUseCase,
            getThemeConfigurationUseCase = getThemeConfigurationUseCase,
            drainPendingListWritesUseCase = drainPendingListWritesUseCase,
            reAuthenticateUseCase = reAuthenticateUseCase,
            resetUserDataUseCase = resetUserDataUseCase,
            isSignedInWithLegacyKeyUseCase = isSignedInWithLegacyKeyUseCase,
            observePendingAuthorizationUrlUseCase = observePendingAuthorizationUrlUseCase,
            observeInterruptedSignInUseCase = observeInterruptedSignInUseCase,
            networkAvailabilityProvider = networkAvailabilityProvider,
            externalNavigationRequests = externalNavigationRequests,
            libraryFilterRequests = libraryFilterRequests,
            applicationScope = ApplicationScope(scope = applicationScope),
        )
    }

    @AfterEach
    fun tearDown() {
        applicationScope.cancel()
        Dispatchers.resetMain()
    }

    private fun createViewModel() = MainActivityViewModel(
        getUserIdUseCase = getUserIdUseCase,
        claimLegacyPrivateRecordsUseCase = claimLegacyPrivateRecordsUseCase,
        refreshLibraryOnStartUseCase = refreshLibraryOnStartUseCase,
        getThemeConfigurationUseCase = getThemeConfigurationUseCase,
        drainPendingListWritesUseCase = drainPendingListWritesUseCase,
        reAuthenticateUseCase = reAuthenticateUseCase,
        resetUserDataUseCase = resetUserDataUseCase,
        isSignedInWithLegacyKeyUseCase = isSignedInWithLegacyKeyUseCase,
        observePendingAuthorizationUrlUseCase = observePendingAuthorizationUrlUseCase,
        observeInterruptedSignInUseCase = observeInterruptedSignInUseCase,
        networkAvailabilityProvider = networkAvailabilityProvider,
        externalNavigationRequests = externalNavigationRequests,
        libraryFilterRequests = libraryFilterRequests,
        applicationScope = ApplicationScope(scope = applicationScope),
    )

    private fun createLegacyKeyViewModel(): MainActivityViewModel {
        coEvery {
            getUserIdUseCase()
        } returns Result.success(42)

        coEvery {
            isSignedInWithLegacyKeyUseCase()
        } returns true

        return createViewModel()
    }

    private fun showReAuthSheet() {
        viewModel.setUserAuthenticated(authenticated = true)
        SessionExpiredNotifier.notifySessionExpired()
    }

    @Nested
    inner class ReAuthSheetVisibility {
        @Test
        fun `stays null when the session expires while unauthenticated`() {
            // ----- Arrange -----
            viewModel.setUserAuthenticated(authenticated = false)

            // ----- Act -----
            SessionExpiredNotifier.notifySessionExpired()

            // ----- Assert -----
            viewModel.reAuthSheet.value.shouldBeNull()
        }

        @Test
        fun `is shown when the session expires while authenticated`() {
            // ----- Arrange -----
            viewModel.setUserAuthenticated(authenticated = true)

            // ----- Act -----
            SessionExpiredNotifier.notifySessionExpired()

            // ----- Assert -----
            viewModel.reAuthSheet.value.shouldNotBeNull()
        }

        @Test
        fun `keeps its notice when the session expires again while the sheet is open`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.NotFinished)

            showReAuthSheet()
            viewModel.reAuthenticate()

            // ----- Act -----
            SessionExpiredNotifier.notifySessionExpired()

            // ----- Assert -----
            viewModel.reAuthSheet.value.shouldNotBeNull().errorMessage.shouldNotBeNull()
        }

        @Test
        fun `reopens without a notice after an earlier sheet was dismissed`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.NotFinished)

            showReAuthSheet()
            viewModel.reAuthenticate()
            viewModel.onReAuthDismissed()

            // ----- Act -----
            SessionExpiredNotifier.notifySessionExpired()

            // ----- Assert -----
            val sheet = viewModel.reAuthSheet.value.shouldNotBeNull()
            sheet.errorMessage.shouldBeNull()
            sheet.scaffold.closeRequested shouldBe false
        }

        @Test
        fun `stays null while the switch sheet is asking for the same sign-in`() {
            // ----- Arrange -----
            val model = createLegacyKeyViewModel()

            // ----- Act -----
            SessionExpiredNotifier.notifySessionExpired()

            // ----- Assert -----
            model.reAuthSheet.value.shouldBeNull()
        }
    }

    @Nested
    inner class ReAuthenticate {
        @Test
        fun `requests the sheet to close once signed in, without clearing the state yet`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.SignedIn)

            showReAuthSheet()

            // ----- Act -----
            viewModel.reAuthenticate()

            // ----- Assert -----
            viewModel.reAuthSheet.value.shouldNotBeNull().scaffold.closeRequested shouldBe true
        }

        @Test
        fun `is busy while the sign-in is under way`() {
            // ----- Arrange -----
            val signIn = CompletableDeferred<Result<ReAuthOutcome>>()

            coEvery {
                reAuthenticateUseCase()
            } coAnswers { signIn.await() }

            showReAuthSheet()

            // ----- Act -----
            viewModel.reAuthenticate()

            // ----- Assert -----
            viewModel.reAuthSheet.value.shouldNotBeNull().scaffold.busy shouldBe true
        }

        @Test
        fun `offers a cancel instead of a busy footer while the sign-in waits on a browser`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } coAnswers { CompletableDeferred<Result<ReAuthOutcome>>().await() }

            showReAuthSheet()
            viewModel.reAuthenticate()

            // ----- Act -----
            pendingAuthorizationUrl.value = "https://hardcover.app/oauth2/authorize?state=abc"

            // ----- Assert -----
            val sheet = viewModel.reAuthSheet.value.shouldNotBeNull()
            sheet.scaffold.busy shouldBe false
            sheet.signInCancellable shouldBe true
        }

        @Test
        fun `cancelling a waiting sign-in ends it and leaves the sheet ready for another try`() {
            // ----- Arrange -----
            var cancelled = false

            coEvery {
                reAuthenticateUseCase()
            } coAnswers {
                try {
                    CompletableDeferred<Result<ReAuthOutcome>>().await()
                } finally {
                    cancelled = true
                }
            }

            showReAuthSheet()
            viewModel.reAuthenticate()
            pendingAuthorizationUrl.value = "https://hardcover.app/oauth2/authorize?state=abc"

            // ----- Act -----
            viewModel.cancelSignIn()
            pendingAuthorizationUrl.value = null

            // ----- Assert -----
            val sheet = viewModel.reAuthSheet.value.shouldNotBeNull()
            cancelled shouldBe true
            sheet.scaffold.busy shouldBe false
            sheet.signInCancellable shouldBe false
            sheet.errorMessage.shouldBeNull()
        }

        @Test
        fun `finishes a sign-in whose redirect arrived before the sheet opened`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.NotFinished)

            interruptedSignIn.value = true

            // ----- Act -----
            showReAuthSheet()

            // ----- Assert -----
            coVerify(exactly = 1) { reAuthenticateUseCase() }
        }

        @Test
        fun `does not retry by itself when the resumed sign-in fails with the redirect still waiting`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.failure(RuntimeException("boom"))

            interruptedSignIn.value = true

            // ----- Act -----
            showReAuthSheet()

            // ----- Assert -----
            coVerify(exactly = 1) { reAuthenticateUseCase() }
        }

        @Test
        fun `does not sign in by itself when no redirect is waiting`() {
            // ----- Arrange -----
            interruptedSignIn.value = false

            // ----- Act -----
            showReAuthSheet()

            // ----- Assert -----
            coVerify(exactly = 0) { reAuthenticateUseCase() }
        }

        @Test
        fun `stays open with a notice when the sign-in did not finish`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.NotFinished)

            showReAuthSheet()

            // ----- Act -----
            viewModel.reAuthenticate()

            // ----- Assert -----
            val sheet = viewModel.reAuthSheet.value.shouldNotBeNull()
            sheet.scaffold.busy shouldBe false
            sheet.errorMessage.shouldNotBeNull()
            sheet.scaffold.closeRequested shouldBe false
        }

        @Test
        fun `stays open and logs nobody out when a different account signed in`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.DifferentAccount(expectedUsername = "inkwell"))

            showReAuthSheet()

            // ----- Act -----
            viewModel.reAuthenticate()

            // ----- Assert -----
            val sheet = viewModel.reAuthSheet.value.shouldNotBeNull()
            sheet.errorMessage.shouldNotBeNull()
            sheet.scaffold.closeRequested shouldBe false
            coVerify(exactly = 0) { resetUserDataUseCase() }
            viewModel.state.value.authenticated shouldBe true
        }

        @Test
        fun `stops signing in and sets an error on failure`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.failure(IllegalStateException("rejected"))

            showReAuthSheet()

            // ----- Act -----
            viewModel.reAuthenticate()

            // ----- Assert -----
            val sheet = viewModel.reAuthSheet.value.shouldNotBeNull()
            sheet.scaffold.busy shouldBe false
            sheet.errorMessage.shouldNotBeNull()
            sheet.scaffold.closeRequested shouldBe false
        }

        @Test
        fun `a second try clears the earlier notice while it runs`() {
            // ----- Arrange -----
            val secondTry = CompletableDeferred<Result<ReAuthOutcome>>()

            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.NotFinished) coAndThen { secondTry.await() }

            showReAuthSheet()
            viewModel.reAuthenticate()

            // ----- Act -----
            viewModel.reAuthenticate()

            // ----- Assert -----
            viewModel.reAuthSheet.value.shouldNotBeNull().errorMessage.shouldBeNull()
        }

        @Test
        fun `does not call the use case when no sheet is open`() {
            // ----- Arrange -----
            viewModel.setUserAuthenticated(authenticated = true)

            // ----- Act -----
            viewModel.reAuthenticate()

            // ----- Assert -----
            coVerify(exactly = 0) { reAuthenticateUseCase() }
            viewModel.reAuthSheet.value.shouldBeNull()
        }
    }

    @Nested
    inner class OnReAuthDismissed {
        @Test
        fun `resets the whole state once the sheet finished hiding`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.SignedIn)

            showReAuthSheet()
            viewModel.reAuthenticate()

            // ----- Act -----
            viewModel.onReAuthDismissed()

            // ----- Assert -----
            viewModel.reAuthSheet.value.shouldBeNull()
        }

        @Test
        fun `does not log out when the sheet was dismissed without the log-out escape hatch`() {
            // ----- Arrange -----
            showReAuthSheet()

            // ----- Act -----
            viewModel.onReAuthDismissed()

            // ----- Assert -----
            coVerify(exactly = 0) { resetUserDataUseCase() }
        }

        @Test
        fun `logs out once the sheet finished hiding after the log-out escape hatch`() {
            // ----- Arrange -----
            coEvery {
                resetUserDataUseCase()
            } returns Result.success(Unit)

            showReAuthSheet()
            viewModel.logOutFromReAuth()

            // ----- Act -----
            viewModel.onReAuthDismissed()

            // ----- Assert -----
            coVerify(exactly = 1) { resetUserDataUseCase() }
            viewModel.reAuthSheet.value.shouldBeNull()
            viewModel.state.value.authenticated shouldBe false
        }

        @Test
        fun `does not log out after a successful re-authentication`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.SignedIn)

            showReAuthSheet()
            viewModel.reAuthenticate()

            // ----- Act -----
            viewModel.onReAuthDismissed()

            // ----- Assert -----
            coVerify(exactly = 0) { resetUserDataUseCase() }
            viewModel.state.value.authenticated shouldBe true
        }

        @Test
        fun `log out tapped while re-auth validates, then success, still logs out after dismissal`() {
            // ----- Arrange -----
            val validation = CompletableDeferred<Result<ReAuthOutcome>>()

            coEvery {
                reAuthenticateUseCase()
            } coAnswers { validation.await() }

            coEvery {
                resetUserDataUseCase()
            } returns Result.success(Unit)

            showReAuthSheet()
            viewModel.reAuthenticate()
            viewModel.logOutFromReAuth()

            // ----- Act -----
            validation.complete(Result.success(ReAuthOutcome.SignedIn))
            viewModel.onReAuthDismissed()

            // ----- Assert -----
            coVerify(exactly = 1) { resetUserDataUseCase() }
            viewModel.reAuthSheet.value.shouldBeNull()
        }

        @Test
        fun `logs out only once when the sheet is dismissed twice`() {
            // ----- Arrange -----
            coEvery {
                resetUserDataUseCase()
            } returns Result.success(Unit)

            showReAuthSheet()
            viewModel.logOutFromReAuth()
            viewModel.onReAuthDismissed()

            // ----- Act -----
            viewModel.onReAuthDismissed()

            // ----- Assert -----
            coVerify(exactly = 1) { resetUserDataUseCase() }
        }
    }

    @Nested
    inner class LogOutFromReAuth {
        @Test
        fun `requests the sheet to close without logging out yet`() {
            // ----- Arrange -----
            showReAuthSheet()

            // ----- Act -----
            viewModel.logOutFromReAuth()

            // ----- Assert -----
            val sheet = viewModel.reAuthSheet.value.shouldNotBeNull()
            sheet.scaffold.closeRequested shouldBe true
            coVerify(exactly = 0) { resetUserDataUseCase() }
        }

        @Test
        fun `does nothing and never logs out later when no sheet is open`() {
            // ----- Arrange -----
            viewModel.setUserAuthenticated(authenticated = true)

            // ----- Act -----
            viewModel.logOutFromReAuth()
            viewModel.onReAuthDismissed()

            // ----- Assert -----
            viewModel.reAuthSheet.value.shouldBeNull()
            coVerify(exactly = 0) { resetUserDataUseCase() }
        }
    }

    @Nested
    inner class SwitchSheetVisibility {
        @Test
        fun `is shown on launch for a reader still signed in with a pasted key`() {
            // ----- Arrange -----
            // (the legacy-key stubs are set by the helper)

            // ----- Act -----
            val model = createLegacyKeyViewModel()

            // ----- Assert -----
            val footer = model.switchSheet.value.shouldNotBeNull().scaffold.footer.shouldNotBeNull()
            footer.primary.shouldNotBeNull()
            footer.secondary.shouldBeNull()
        }

        @Test
        fun `stays null for a reader already signed in through Hardcover`() {
            // ----- Arrange -----
            coEvery {
                getUserIdUseCase()
            } returns Result.success(42)

            // ----- Act -----
            val model = createViewModel()

            // ----- Assert -----
            model.switchSheet.value.shouldBeNull()
        }

        @Test
        fun `stays null when nobody is signed in`() {
            // ----- Arrange -----
            coEvery {
                isSignedInWithLegacyKeyUseCase()
            } returns true

            // ----- Act -----
            val model = createViewModel()

            // ----- Assert -----
            model.switchSheet.value.shouldBeNull()
        }

        @Test
        fun `offers the pass on an offline launch`() {
            // ----- Arrange -----
            online.value = false

            // ----- Act -----
            val model = createLegacyKeyViewModel()

            // ----- Assert -----
            val footer = model.switchSheet.value.shouldNotBeNull().scaffold.footer.shouldNotBeNull()
            footer.primary.shouldBeNull()
            footer.secondary.shouldNotBeNull()
        }

        @Test
        fun `swaps the pass for the sign-in once the connection returns`() {
            // ----- Arrange -----
            online.value = false
            val model = createLegacyKeyViewModel()

            // ----- Act -----
            online.value = true

            // ----- Assert -----
            val footer = model.switchSheet.value.shouldNotBeNull().scaffold.footer.shouldNotBeNull()
            footer.primary.shouldNotBeNull()
            footer.secondary.shouldBeNull()
        }
    }

    @Nested
    inner class OnSwitchSignInClicked {
        @Test
        fun `requests the sheet to close once signed in`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.SignedIn)

            val model = createLegacyKeyViewModel()

            // ----- Act -----
            model.onSwitchSignInClicked()

            // ----- Assert -----
            model.switchSheet.value.shouldNotBeNull().scaffold.closeRequested shouldBe true
        }

        @Test
        fun `is busy while the sign-in is under way`() {
            // ----- Arrange -----
            val signIn = CompletableDeferred<Result<ReAuthOutcome>>()

            coEvery {
                reAuthenticateUseCase()
            } coAnswers { signIn.await() }

            val model = createLegacyKeyViewModel()

            // ----- Act -----
            model.onSwitchSignInClicked()

            // ----- Assert -----
            model.switchSheet.value.shouldNotBeNull().scaffold.busy shouldBe true
        }

        @Test
        fun `cancelling a sign-in that waits on a browser leaves the sheet ready for another try`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } coAnswers { CompletableDeferred<Result<ReAuthOutcome>>().await() }

            val model = createLegacyKeyViewModel()
            model.onSwitchSignInClicked()
            pendingAuthorizationUrl.value = "https://hardcover.app/oauth2/authorize?state=abc"
            val whileWaiting = model.switchSheet.value.shouldNotBeNull()

            // ----- Act -----
            model.cancelSignIn()
            pendingAuthorizationUrl.value = null

            // ----- Assert -----
            whileWaiting.scaffold.busy shouldBe false
            whileWaiting.scaffold.footer?.secondary.shouldNotBeNull()
            model.switchSheet.value.shouldNotBeNull().scaffold.footer?.secondary.shouldBeNull()
        }

        @Test
        fun `finishes a sign-in whose redirect was waiting at launch`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.NotFinished)

            interruptedSignIn.value = true

            // ----- Act -----
            createLegacyKeyViewModel()

            // ----- Assert -----
            coVerify(exactly = 1) { reAuthenticateUseCase() }
        }

        @Test
        fun `stays open with a notice when the sign-in did not finish`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.NotFinished)

            val model = createLegacyKeyViewModel()

            // ----- Act -----
            model.onSwitchSignInClicked()

            // ----- Assert -----
            val sheet = model.switchSheet.value.shouldNotBeNull()
            sheet.scaffold.busy shouldBe false
            sheet.errorMessage.shouldNotBeNull()
            sheet.scaffold.closeRequested shouldBe false
        }

        @Test
        fun `stays open with a notice and wipes nothing when a different account signed in`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.success(ReAuthOutcome.DifferentAccount(expectedUsername = "inkwell"))

            val model = createLegacyKeyViewModel()

            // ----- Act -----
            model.onSwitchSignInClicked()

            // ----- Assert -----
            val sheet = model.switchSheet.value.shouldNotBeNull()
            sheet.errorMessage.shouldNotBeNull()
            sheet.scaffold.closeRequested shouldBe false
            coVerify(exactly = 0) { resetUserDataUseCase() }
        }

        @Test
        fun `stays open with a notice on failure`() {
            // ----- Arrange -----
            coEvery {
                reAuthenticateUseCase()
            } returns Result.failure(IllegalStateException("rejected"))

            val model = createLegacyKeyViewModel()

            // ----- Act -----
            model.onSwitchSignInClicked()

            // ----- Assert -----
            val sheet = model.switchSheet.value.shouldNotBeNull()
            sheet.scaffold.busy shouldBe false
            sheet.errorMessage.shouldNotBeNull()
        }

        @Test
        fun `does not sign in when no sheet is open`() {
            // ----- Arrange -----
            viewModel.setUserAuthenticated(authenticated = true)

            // ----- Act -----
            viewModel.onSwitchSignInClicked()

            // ----- Assert -----
            coVerify(exactly = 0) { reAuthenticateUseCase() }
        }
    }

    @Nested
    inner class OnSwitchDismissed {
        @Test
        fun `clears the sheet and keeps the reader signed in`() {
            // ----- Arrange -----
            val model = createLegacyKeyViewModel()

            // ----- Act -----
            model.onSwitchDismissed()

            // ----- Assert -----
            model.switchSheet.value.shouldBeNull()
            model.state.value.authenticated shouldBe true
            coVerify(exactly = 0) { resetUserDataUseCase() }
        }
    }

    @Nested
    inner class ColdStart {
        @Test
        fun `runs the start-up library refresh once when signed in`() {
            // ----- Arrange -----
            coEvery {
                getUserIdUseCase()
            } returns Result.success(42)

            // ----- Act -----
            createViewModel()

            // ----- Assert -----
            coVerify(exactly = 1) { refreshLibraryOnStartUseCase() }
        }

        @Test
        fun `drains the pending list writes when signed in`() {
            // ----- Arrange -----
            coEvery {
                getUserIdUseCase()
            } returns Result.success(42)

            // ----- Act -----
            createViewModel()

            // ----- Assert -----
            coVerify(exactly = 1) { drainPendingListWritesUseCase() }
        }

        @Test
        fun `refreshes and drains nothing when no user is signed in`() {
            // ----- Arrange -----
            coEvery {
                getUserIdUseCase()
            } returns Result.success(-1)

            // ----- Act -----
            val model = createViewModel()

            // ----- Assert -----
            model.state.value.authenticated shouldBe false
            coVerify(exactly = 0) { refreshLibraryOnStartUseCase() }
            coVerify(exactly = 0) { drainPendingListWritesUseCase() }
        }

        @Test
        fun `cancels in-flight start-up refresh and pending list drain when applicationScope is cancelled`() {
            // ----- Arrange -----
            var refreshCancelled = false
            var drainCancelled = false

            coEvery {
                getUserIdUseCase()
            } returns Result.success(42)

            coEvery {
                refreshLibraryOnStartUseCase()
            } coAnswers {
                try {
                    CompletableDeferred<Unit>().await()
                    Result.success(Unit)
                } finally {
                    refreshCancelled = true
                }
            }

            coEvery {
                drainPendingListWritesUseCase()
            } coAnswers {
                try {
                    CompletableDeferred<Unit>().await()
                    Result.success(Unit)
                } finally {
                    drainCancelled = true
                }
            }

            createViewModel()

            // ----- Act -----
            applicationScope.cancel()

            // ----- Assert -----
            refreshCancelled shouldBe true
            drainCancelled shouldBe true
        }
    }

    @Nested
    inner class ThemeState {
        @Test
        fun `updates themeState and stops collecting once the ViewModel is cleared`() {
            // ----- Arrange -----
            val themeFlow = MutableStateFlow(ThemeConfiguration())

            every {
                getThemeConfigurationUseCase()
            } returns themeFlow

            val store = ViewModelStore()

            val factory = viewModelFactory {
                initializer { createViewModel() }
            }

            val model = ViewModelProvider.create(
                store = store,
                factory = factory,
            )[MainActivityViewModel::class]

            // ----- Act -----
            themeFlow.value = ThemeConfiguration(useDynamicColor = true)
            val updatedDynamicColor = model.themeState.value.useDynamicColor

            store.clear()
            val subscriptionsAfterClear = themeFlow.subscriptionCount.value
            themeFlow.value = ThemeConfiguration(useDynamicColor = false)

            // ----- Assert -----
            updatedDynamicColor shouldBe true
            subscriptionsAfterClear shouldBe 0
            model.themeState.value.useDynamicColor shouldBe true
        }
    }

    @Nested
    inner class OnExternalNavigationRequest {
        private val request = ExternalNavigationRequest.OpenBook(bookId = 7)

        @Test
        fun `is dropped when the user is signed out`() {
            // ----- Arrange -----
            viewModel.setUserAuthenticated(authenticated = false)

            // ----- Act -----
            viewModel.onExternalNavigationRequest(request = request)

            // ----- Assert -----
            externalNavigationRequests.pending.value.shouldBeNull()
        }

        @Test
        fun `is pending when the user is signed in`() {
            // ----- Arrange -----
            viewModel.setUserAuthenticated(authenticated = true)

            // ----- Act -----
            viewModel.onExternalNavigationRequest(request = request)

            // ----- Assert -----
            externalNavigationRequests.pending.value shouldBe request
        }

        @Test
        fun `survives a still loading sign-in state and is pending once signed in`() {
            // ----- Arrange -----
            val userId = CompletableDeferred<Result<Int>>()

            coEvery {
                getUserIdUseCase()
            } coAnswers { userId.await() }

            val model = createViewModel()

            // ----- Act -----
            model.onExternalNavigationRequest(request = request)
            userId.complete(Result.success(42))

            // ----- Assert -----
            model.state.value.authenticated shouldBe true
            externalNavigationRequests.pending.value shouldBe request
        }

        @Test
        fun `is cleared when the sign-in state resolves to signed out`() {
            // ----- Arrange -----
            val userId = CompletableDeferred<Result<Int>>()

            coEvery {
                getUserIdUseCase()
            } coAnswers { userId.await() }

            val model = createViewModel()
            model.onExternalNavigationRequest(request = request)

            // ----- Act -----
            userId.complete(Result.success(-1))

            // ----- Assert -----
            externalNavigationRequests.pending.value.shouldBeNull()
        }

        @Test
        fun `is cleared when the user signs out`() {
            // ----- Arrange -----
            viewModel.setUserAuthenticated(authenticated = true)
            viewModel.onExternalNavigationRequest(request = request)

            // ----- Act -----
            viewModel.setUserAuthenticated(authenticated = false)

            // ----- Assert -----
            externalNavigationRequests.pending.value.shouldBeNull()
        }
    }

    @Nested
    inner class PendingLibraryFilterRequest {
        @Test
        fun `is cleared when the sign-in state resolves to signed out`() {
            // ----- Arrange -----
            val userId = CompletableDeferred<Result<Int>>()

            coEvery {
                getUserIdUseCase()
            } coAnswers { userId.await() }

            createViewModel()

            libraryFilterRequests.request(
                LibraryTagFilterRequest(
                    category = TagCategory.GENRE,
                    name = "Fantasy",
                ),
            )

            // ----- Act -----
            userId.complete(Result.success(-1))

            // ----- Assert -----
            libraryFilterRequests.pending.value.shouldBeNull()
        }
    }

    @Nested
    inner class ClaimLegacyPrivateRecords {
        @Test
        fun `claims legacy rows before marking the user authenticated`() {
            // ----- Arrange -----
            val claim = CompletableDeferred<Result<Unit>>()

            coEvery {
                getUserIdUseCase()
            } returns Result.success(42)

            coEvery {
                claimLegacyPrivateRecordsUseCase(userId = 42)
            } coAnswers { claim.await() }

            val model = createViewModel()

            // ----- Act -----
            val authenticatedBeforeClaimCompletes = model.state.value.authenticated
            val loadingBeforeClaimCompletes = model.state.value.isLoading
            claim.complete(Result.success(Unit))

            // ----- Assert -----
            authenticatedBeforeClaimCompletes shouldBe false
            loadingBeforeClaimCompletes shouldBe true
            model.state.value.authenticated shouldBe true
            model.state.value.isLoading shouldBe false
            coVerify(exactly = 1) { claimLegacyPrivateRecordsUseCase(userId = 42) }
        }

        @Test
        fun `does not claim legacy rows when signed out`() {
            // ----- Arrange -----
            coEvery {
                getUserIdUseCase()
            } returns Result.success(-1)

            // ----- Act -----
            createViewModel()

            // ----- Assert -----
            coVerify(exactly = 0) { claimLegacyPrivateRecordsUseCase(userId = any()) }
        }
    }
}

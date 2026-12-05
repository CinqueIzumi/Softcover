package nl.rhaydus.softcover.feature.onboarding.presentation.action

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.auth.domain.model.SignInOutcome
import nl.rhaydus.softcover.core.auth.domain.usecase.SignInWithHardcoverUseCase
import nl.rhaydus.softcover.core.component.sheet.isClosing
import nl.rhaydus.softcover.core.component.sheet.isOpen
import nl.rhaydus.softcover.core.component.sheet.modelOrNull
import nl.rhaydus.softcover.core.domain.account.InitializeUserIdAndBooksUseCase
import nl.rhaydus.softcover.core.domain.account.ResetUserDataUseCase
import nl.rhaydus.softcover.core.domain.exception.OfflineException
import nl.rhaydus.softcover.feature.onboarding.presentation.event.OnboardingEvent
import nl.rhaydus.softcover.feature.onboarding.presentation.screenmodel.OnboardingDependencies
import nl.rhaydus.softcover.feature.onboarding.presentation.state.LocalOnboardingVariables
import nl.rhaydus.softcover.feature.onboarding.presentation.state.OnboardingUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnSignInClickActionTest {
    private lateinit var resetUserDataUseCase: ResetUserDataUseCase
    private lateinit var signInWithHardcoverUseCase: SignInWithHardcoverUseCase
    private lateinit var initializeUserIdAndBooksUseCase: InitializeUserIdAndBooksUseCase
    private lateinit var stateFlow: MutableStateFlow<OnboardingUiState>
    private lateinit var localVariablesFlow: MutableStateFlow<LocalOnboardingVariables>
    private lateinit var eventChannel: Channel<OnboardingEvent>
    private lateinit var scope: ActionScope<OnboardingUiState, OnboardingEvent, LocalOnboardingVariables>

    @BeforeEach
    fun setUp() {
        resetUserDataUseCase = mockk()
        signInWithHardcoverUseCase = mockk()
        initializeUserIdAndBooksUseCase = mockk()
        stateFlow = MutableStateFlow(OnboardingUiState())
        localVariablesFlow = MutableStateFlow(LocalOnboardingVariables())
        eventChannel = Channel(Channel.BUFFERED)

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = localVariablesFlow,
            eventChannel = eventChannel,
        )
    }

    private fun stubDependencies(testScope: TestScope): OnboardingDependencies {
        val dispatcher = UnconfinedTestDispatcher(testScope.testScheduler)

        return mockk<OnboardingDependencies>(relaxed = true).also { mock ->
            every {
                mock.resetUserDataUseCase
            } returns resetUserDataUseCase

            every {
                mock.signInWithHardcoverUseCase
            } returns signInWithHardcoverUseCase

            every {
                mock.initializeUserIdAndBooksUseCase
            } returns initializeUserIdAndBooksUseCase

            every {
                mock.coroutineScope
            } returns testScope

            every {
                mock.mainDispatcher
            } returns dispatcher

            every {
                mock.launch(any())
            } answers { callOriginal() }
        }
    }

    private fun stubUseCases(
        reset: Result<Unit> = Result.success(Unit),
        signIn: Result<SignInOutcome> = Result.success(SignInOutcome.SIGNED_IN),
        initialize: Result<Unit> = Result.success(Unit),
    ) {
        coEvery {
            resetUserDataUseCase()
        } returns reset

        coEvery {
            signInWithHardcoverUseCase()
        } returns signIn

        coEvery {
            initializeUserIdAndBooksUseCase()
        } returns initialize
    }

    @Nested
    inner class Execute {
        @Test
        fun `resets local data, signs in, then loads the account`() = runTest {
            // ----- Arrange -----
            stubUseCases()

            // ----- Act -----
            OnSignInClickAction.execute(
                dependencies = stubDependencies(testScope = this),
                scope = scope,
            )

            // ----- Assert -----
            coVerifyOrder {
                resetUserDataUseCase()
                signInWithHardcoverUseCase()
                initializeUserIdAndBooksUseCase()
            }
        }

        @Test
        fun `fills the loading sheet and sends SignedInEvent once the account loaded`() = runTest {
            // ----- Arrange -----
            stubUseCases()

            // ----- Act -----
            OnSignInClickAction.execute(
                dependencies = stubDependencies(testScope = this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.loadingSheet.isOpen shouldBe true
            stateFlow.value.loadingSheet.modelOrNull.shouldNotBeNull().progress shouldBe 1f
            stateFlow.value.signInNotice shouldBe null
            eventChannel.tryReceive().getOrNull().shouldBeInstanceOf<OnboardingEvent.SignedInEvent>()
        }

        @Test
        fun `shows the waiting state while Hardcover has not answered yet`() = runTest {
            // ----- Arrange -----
            stubUseCases()

            coEvery {
                signInWithHardcoverUseCase()
            } coAnswers { awaitCancellation() }

            // ----- Act -----
            OnSignInClickAction.execute(
                dependencies = stubDependencies(testScope = this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.signInInFlight shouldBe true
            stateFlow.value.loadingSheet.isOpen shouldBe false

            localVariablesFlow.value.signInJob.shouldNotBeNull().cancel()
        }

        @Test
        fun `clears an earlier notice and the copied-link label when a new attempt starts`() = runTest {
            // ----- Arrange -----
            stubUseCases()

            coEvery {
                signInWithHardcoverUseCase()
            } coAnswers { awaitCancellation() }

            stateFlow.value = stateFlow.value.copy(
                signInNotice = "Sign-in didn't finish. Try again when you're ready.",
                signInLinkCopied = true,
            )

            // ----- Act -----
            OnSignInClickAction.execute(
                dependencies = stubDependencies(testScope = this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.signInNotice shouldBe null
            stateFlow.value.signInLinkCopied shouldBe false

            localVariablesFlow.value.signInJob.shouldNotBeNull().cancel()
        }

        @Test
        fun `says sign-in did not finish and loads nothing when the reader came back without approving`() = runTest {
            // ----- Arrange -----
            stubUseCases(signIn = Result.success(SignInOutcome.NOT_FINISHED))

            // ----- Act -----
            OnSignInClickAction.execute(
                dependencies = stubDependencies(testScope = this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.signInInFlight shouldBe false
            stateFlow.value.signInNotice shouldBe "Sign-in didn't finish. Try again when you're ready."
            stateFlow.value.loadingSheet.isOpen shouldBe false
            eventChannel.tryReceive().getOrNull() shouldBe null

            coVerify(exactly = 0) {
                initializeUserIdAndBooksUseCase()
            }
        }

        @Test
        fun `shows the offline notice and sends SignInFailedEvent when sign-in fails offline`() = runTest {
            // ----- Arrange -----
            stubUseCases(signIn = Result.failure(OfflineException()))

            // ----- Act -----
            OnSignInClickAction.execute(
                dependencies = stubDependencies(testScope = this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.signInInFlight shouldBe false
            stateFlow.value.signInNotice shouldBe "Couldn't reach Hardcover. Check your connection and try again."
            eventChannel.tryReceive().getOrNull().shouldBeInstanceOf<OnboardingEvent.SignInFailedEvent>()
        }

        @Test
        fun `never opens Hardcover when clearing local data fails`() = runTest {
            // ----- Arrange -----
            stubUseCases(reset = Result.failure(IllegalStateException()))

            // ----- Act -----
            OnSignInClickAction.execute(
                dependencies = stubDependencies(testScope = this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.signInInFlight shouldBe false
            stateFlow.value.signInNotice.shouldNotBeNull()

            coVerify(exactly = 0) {
                signInWithHardcoverUseCase()
            }
        }

        @Test
        fun `closes the loading sheet with a notice when the account fails to load`() = runTest {
            // ----- Arrange -----
            stubUseCases(initialize = Result.failure(OfflineException()))

            // ----- Act -----
            OnSignInClickAction.execute(
                dependencies = stubDependencies(testScope = this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.loadingSheet.isClosing shouldBe true
            stateFlow.value.signInInFlight shouldBe false
            stateFlow.value.signInNotice shouldBe "Couldn't reach Hardcover. Check your connection and try again."
            eventChannel.tryReceive().getOrNull().shouldBeInstanceOf<OnboardingEvent.SignInFailedEvent>()
        }

        @Test
        fun `ignores a second click while a sign-in is in flight`() = runTest {
            // ----- Arrange -----
            stubUseCases()
            stateFlow.value = stateFlow.value.copy(signInInFlight = true)

            // ----- Act -----
            OnSignInClickAction.execute(
                dependencies = stubDependencies(testScope = this),
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 0) {
                resetUserDataUseCase()
            }
        }
    }
}

package nl.rhaydus.softcover.feature.session.presentation.action

import androidx.compose.ui.text.input.TextFieldValue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.component.progress.finishQuestionScaffold
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.isClosing
import nl.rhaydus.softcover.core.presentation.session.ActiveSession
import nl.rhaydus.softcover.core.presentation.session.ActiveSessionController
import nl.rhaydus.softcover.feature.session.presentation.event.FocusModeEvent
import nl.rhaydus.softcover.feature.session.presentation.screenmodel.FocusModeDependencies
import nl.rhaydus.softcover.feature.session.presentation.state.FocusModeUiState
import nl.rhaydus.softcover.feature.session.presentation.state.LocalFocusModeVariables
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnFinishSheetDismissedActionTest {
    private lateinit var controller: ActiveSessionController
    private lateinit var dependencies: FocusModeDependencies
    private lateinit var stateFlow: MutableStateFlow<FocusModeUiState>
    private lateinit var eventChannel: Channel<FocusModeEvent>
    private lateinit var localVariablesFlow: MutableStateFlow<LocalFocusModeVariables>
    private lateinit var scope: ActionScope<FocusModeUiState, FocusModeEvent, LocalFocusModeVariables>

    @BeforeEach
    fun setUp() {
        val activeSession = mockk<ActiveSession>(relaxed = true) {
            every {
                book
            } returns mockk(relaxed = true) {
                every {
                    currentRead
                } returns mockk(relaxed = true) {
                    every {
                        currentPage
                    } returns 300
                }
            }
        }

        controller = mockk(relaxed = true) {
            every {
                this@mockk.activeSession
            } returns MutableStateFlow(activeSession)
        }

        dependencies = mockk(relaxed = true) {
            every {
                activeSessionController
            } returns controller
        }

        stateFlow = MutableStateFlow(FocusModeUiState())

        eventChannel = Channel(Channel.BUFFERED)

        localVariablesFlow = MutableStateFlow(LocalFocusModeVariables())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = localVariablesFlow,
            eventChannel = eventChannel,
        )
    }

    private fun askAfterTyping(draft: String) {
        localVariablesFlow.value = LocalFocusModeVariables(finishQuestionBookId = 42)

        stateFlow.value = FocusModeUiState(
            pageDraft = TextFieldValue(text = draft),
            confirmFinish = true,
            finishSheet = SheetSession.Open(
                model = finishQuestionScaffold(
                    bookTitle = "Piranesi",
                    isTimed = false,
                ),
            ),
        )
    }

    private suspend fun dismiss() {
        OnFinishSheetDismissedAction.execute(
            dependencies = dependencies,
            scope = scope,
        )
    }

    @Nested
    inner class Execute {
        @Test
        fun `marks the book read after Mark as read`() = runTest {
            // ----- Arrange -----
            askAfterTyping(draft = "320")

            OnFinishConfirmedAction.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Act -----
            dismiss()

            // ----- Assert -----
            verify(exactly = 1) { controller.finishBook(bookId = 42) }

            stateFlow.value.finishSheet shouldBe SheetSession.Closed
            eventChannel.tryReceive().getOrNull().shouldNotBeNull().shouldBeInstanceOf<FocusModeEvent.PageCommittedEvent>()
        }

        @Test
        fun `resets the draft to the stored page and saves nothing after Cancel`() = runTest {
            // ----- Arrange -----
            askAfterTyping(draft = "320")

            OnFinishCancelledAction.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Act -----
            dismiss()

            // ----- Assert -----
            stateFlow.value.pageDraft.text shouldBe "300"
            stateFlow.value.finishSheet shouldBe SheetSession.Closed

            verify(exactly = 0) { controller.finishBook(any()) }
            verify(exactly = 0) { controller.updatePage(any()) }
            eventChannel.tryReceive().getOrNull().shouldBeNull()
        }

        @Test
        fun `resets the draft to the stored page and saves nothing on a plain dismiss`() = runTest {
            // ----- Arrange -----
            askAfterTyping(draft = "320")

            // ----- Act -----
            dismiss()

            // ----- Assert -----
            stateFlow.value.pageDraft.text shouldBe "300"
            stateFlow.value.finishSheet shouldBe SheetSession.Closed

            verify(exactly = 0) { controller.finishBook(any()) }
            eventChannel.tryReceive().getOrNull().shouldBeNull()
        }

        @Test
        fun `forgets the asked book once the question closes`() = runTest {
            // ----- Arrange -----
            askAfterTyping(draft = "320")

            // ----- Act -----
            dismiss()

            // ----- Assert -----
            localVariablesFlow.value.finishQuestionBookId.shouldBeNull()
        }

        @Test
        fun `keeps the sheet open when Mark as read arrives without an asked book`() = runTest {
            // ----- Arrange -----
            askAfterTyping(draft = "320")

            localVariablesFlow.value = LocalFocusModeVariables()

            // ----- Act -----
            OnFinishConfirmedAction.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.finishSheet.isClosing shouldBe false
        }
    }
}

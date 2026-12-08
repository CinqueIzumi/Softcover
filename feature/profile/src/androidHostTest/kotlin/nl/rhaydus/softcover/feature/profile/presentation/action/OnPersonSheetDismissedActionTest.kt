package nl.rhaydus.softcover.feature.profile.presentation.action

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.core.corpus.domain.usecase.DeleteRecommenderUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.UpdateRecommenderUseCase
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetResult
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnPersonSheetDismissedActionTest {
    private lateinit var updateRecommenderUseCase: UpdateRecommenderUseCase
    private lateinit var deleteRecommenderUseCase: DeleteRecommenderUseCase
    private lateinit var dependencies: RecommenderDependencies
    private lateinit var stateFlow: MutableStateFlow<RecommenderUiState>
    private lateinit var eventChannel: Channel<RecommenderEvent>
    private lateinit var scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>

    private val draft = PersonDraft(
        savedName = "Sam",
        name = "Sam",
        relation = "",
    )

    @BeforeEach
    fun setUp() {
        updateRecommenderUseCase = mockk()
        deleteRecommenderUseCase = mockk()
        stateFlow = MutableStateFlow(RecommenderUiState())
        eventChannel = Channel(Channel.BUFFERED)

        dependencies = mockk(relaxed = true) {
            every {
                recommenderId
            } returns 9L

            every {
                updateRecommenderUseCase
            } returns this@OnPersonSheetDismissedActionTest.updateRecommenderUseCase

            every {
                deleteRecommenderUseCase
            } returns this@OnPersonSheetDismissedActionTest.deleteRecommenderUseCase
        }

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(RecommenderLocalVariables),
            eventChannel = eventChannel,
        )

        mockkObject(SnackBarManager)

        every {
            SnackBarManager.showSnackbar(title = any())
        } returns Unit
    }

    @AfterEach
    fun tearDown() {
        unmockkObject(SnackBarManager)
    }

    private fun stateClosingWith(result: PersonSheetResult?): RecommenderUiState {
        val open: SheetSession<PersonSheetUiModel, PersonSheetResult> = SheetSession.Open(
            model = draft.toPersonSheet(
                recommended = 2,
                people = emptyList(),
                recommenderId = 9L,
            ),
        )

        return RecommenderUiState(
            personDraft = draft,
            personSheet = open.requestClose(pending = result),
        )
    }

    @Nested
    inner class Execute {
        @Test
        fun `closes the sheet and clears the draft without touching the recommender when no removal was recorded`() = runTest {
            // ----- Arrange -----
            stateFlow.value = stateClosingWith(result = null)
            val action = OnPersonSheetDismissedAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.personSheet shouldBe SheetSession.Closed
            stateFlow.value.personDraft shouldBe null
            coVerify(exactly = 0) { deleteRecommenderUseCase(id = any()) }
            eventChannel.tryReceive().getOrNull() shouldBe null
        }

        @Test
        fun `a recorded removal deletes the recommender and navigates back`() = runTest {
            // ----- Arrange -----
            stateFlow.value = stateClosingWith(result = PersonSheetResult.Remove)

            coEvery {
                deleteRecommenderUseCase(id = any())
            } returns Result.success(Unit)

            val action = OnPersonSheetDismissedAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.personSheet shouldBe SheetSession.Closed
            coVerify(exactly = 1) { deleteRecommenderUseCase(id = 9L) }
            eventChannel.tryReceive().getOrNull().shouldBeInstanceOf<RecommenderEvent.NavigateBack>()
            eventChannel.tryReceive().getOrNull() shouldBe null
        }

        @Test
        fun `a failed removal shows the snackbar and does not navigate`() = runTest {
            // ----- Arrange -----
            stateFlow.value = stateClosingWith(result = PersonSheetResult.Remove)

            coEvery {
                deleteRecommenderUseCase(id = any())
            } returns Result.failure(RuntimeException("disk"))

            val action = OnPersonSheetDismissedAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            verify(exactly = 1) { SnackBarManager.showSnackbar(title = any()) }
            eventChannel.tryReceive().getOrNull() shouldBe null
        }
    }
}

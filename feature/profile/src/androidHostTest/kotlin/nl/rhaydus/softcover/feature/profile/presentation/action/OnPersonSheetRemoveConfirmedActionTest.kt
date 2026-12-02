package nl.rhaydus.softcover.feature.profile.presentation.action

import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetResult
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnPersonSheetRemoveConfirmedActionTest {
    private lateinit var dependencies: RecommenderDependencies
    private lateinit var stateFlow: MutableStateFlow<RecommenderUiState>
    private lateinit var eventChannel: Channel<RecommenderEvent>
    private lateinit var scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>

    @BeforeEach
    fun setUp() {
        dependencies = mockk(relaxed = true)
        stateFlow = MutableStateFlow(RecommenderUiState())
        eventChannel = Channel(Channel.BUFFERED)

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(RecommenderLocalVariables),
            eventChannel = eventChannel,
        )
    }

    @Nested
    inner class Execute {
        @Test
        fun `records the removal and asks the sheet to close without deleting yet`() = runTest {
            // ----- Arrange -----
            val draft = PersonDraft(
                savedName = "Sam",
                name = "Sam",
                relation = "",
                confirmingRemove = true,
            )

            stateFlow.value = RecommenderUiState(
                personDraft = draft,
                personSheet = SheetSession.Open(
                    model = draft.toPersonSheet(
                        recommended = 3,
                        people = emptyList(),
                        recommenderId = 9L,
                    ),
                ),
            )

            val action = OnPersonSheetRemoveConfirmedAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            val sheet = stateFlow.value.personSheet as SheetSession.Open
            sheet.pending shouldBe PersonSheetResult.Remove
            sheet.model.closeRequested shouldBe true
            eventChannel.tryReceive().getOrNull() shouldBe null
        }
    }
}

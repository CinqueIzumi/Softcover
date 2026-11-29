package nl.rhaydus.softcover.feature.profile.presentation.action

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.corpus.domain.usecase.CreateRecommenderUseCase
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toAddPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnAddPersonDismissedActionTest {
    private lateinit var createRecommenderUseCase: CreateRecommenderUseCase
    private lateinit var dependencies: PeopleDependencies
    private lateinit var stateFlow: MutableStateFlow<PeopleUiState>
    private lateinit var eventChannel: Channel<PeopleEvent>
    private lateinit var scope: ActionScope<PeopleUiState, PeopleEvent, PeopleLocalVariables>

    @BeforeEach
    fun setUp() {
        createRecommenderUseCase = mockk()
        stateFlow = MutableStateFlow(PeopleUiState())
        eventChannel = Channel(Channel.BUFFERED)

        dependencies = mockk(relaxed = true) {
            every {
                createRecommenderUseCase
            } returns this@OnAddPersonDismissedActionTest.createRecommenderUseCase
        }

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(PeopleLocalVariables),
            eventChannel = eventChannel,
        )
    }

    @Nested
    inner class Execute {
        @Test
        fun `closes the sheet and clears the draft`() = runTest {
            // ----- Arrange -----
            val draft = PersonDraft(
                savedName = "",
                name = "Grace",
                relation = "",
            )

            stateFlow.value = PeopleUiState(
                addDraft = draft,
                addSheet = SheetSession.Open(model = draft.toAddPersonSheet(people = emptyList())),
            )

            val action = OnAddPersonDismissedAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.addSheet shouldBe SheetSession.Closed
            stateFlow.value.addDraft shouldBe null
        }
    }
}

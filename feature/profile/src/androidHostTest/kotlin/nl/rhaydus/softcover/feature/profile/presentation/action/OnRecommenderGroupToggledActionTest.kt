package nl.rhaydus.softcover.feature.profile.presentation.action

import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderGroup
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnRecommenderGroupToggledActionTest {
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
        fun `a collapsed group expands and the others stay as they were`() = runTest {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(expandedGroups = persistentSetOf(RecommenderGroup.READ))
            val action = OnRecommenderGroupToggledAction(group = RecommenderGroup.DID_NOT_FINISH)

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.expandedGroups shouldBe setOf(RecommenderGroup.READ, RecommenderGroup.DID_NOT_FINISH)
        }

        @Test
        fun `an expanded group collapses and the others stay as they were`() = runTest {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(
                expandedGroups = persistentSetOf(RecommenderGroup.READ, RecommenderGroup.DID_NOT_FINISH),
            )

            val action = OnRecommenderGroupToggledAction(group = RecommenderGroup.READ)

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.expandedGroups shouldBe setOf(RecommenderGroup.DID_NOT_FINISH)
        }
    }
}

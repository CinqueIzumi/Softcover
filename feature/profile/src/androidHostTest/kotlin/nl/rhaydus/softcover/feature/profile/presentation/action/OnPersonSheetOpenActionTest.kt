package nl.rhaydus.softcover.feature.profile.presentation.action

import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.component.sheet.requestClose
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetResult
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonSheetUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnPersonSheetOpenActionTest {
    private lateinit var dependencies: RecommenderDependencies
    private lateinit var stateFlow: MutableStateFlow<RecommenderUiState>
    private lateinit var scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>

    @BeforeEach
    fun setUp() {
        dependencies = mockk(relaxed = true)
        stateFlow = MutableStateFlow(RecommenderUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(RecommenderLocalVariables),
            eventChannel = Channel(Channel.BUFFERED),
        )
    }

    private fun PersonDraft.sheet(recommended: Int) = toPersonSheet(
        recommended = recommended,
        people = emptyList(),
        recommenderId = 0L,
    )

    private val page = RecommenderPage(
        recommender = Recommender(
            id = 1,
            name = "Sam",
            note = "my sister",
        ),
        record = RecommenderRecord(
            recommended = 3,
            read = 0,
            averageRating = null,
            stillOnYourList = 3,
        ),
        stillOnYourList = emptyList(),
        read = emptyList(),
        didNotFinish = emptyList(),
    )

    private val typedDraft = PersonDraft(
        savedName = "Sam",
        name = "Samuel",
        relation = "typed",
    )

    private fun openSession(): SheetSession<PersonSheetUiModel, PersonSheetResult> =
        SheetSession.Open(model = typedDraft.sheet(recommended = 3))

    @Nested
    inner class Execute {
        @Test
        fun `opening from closed builds the draft and sheet from the page`() = runTest {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(page = page)
            val action = OnPersonSheetOpenAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            val expected = PersonDraft(
                savedName = "Sam",
                name = "Sam",
                relation = "my sister",
            ).asOpened()

            stateFlow.value.personDraft shouldBe expected
            stateFlow.value.personSheet shouldBe SheetSession.Open(model = expected.sheet(recommended = 3))
        }

        @Test
        fun `opening while the sheet is open keeps the typed draft`() = runTest {
            // ----- Arrange -----
            val session = openSession()

            stateFlow.value = RecommenderUiState(
                page = page,
                personDraft = typedDraft,
                personSheet = session,
            )

            val action = OnPersonSheetOpenAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.personDraft shouldBe typedDraft
            stateFlow.value.personSheet shouldBe session
        }

        @Test
        fun `opening while a close is pending keeps the recorded result and the closing session`() = runTest {
            // ----- Arrange -----
            val closing = openSession().requestClose(pending = PersonSheetResult.Remove)

            stateFlow.value = RecommenderUiState(
                page = page,
                personDraft = typedDraft,
                personSheet = closing,
            )

            val action = OnPersonSheetOpenAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.personSheet shouldBe closing
            stateFlow.value.personDraft shouldBe typedDraft
        }

        @Test
        fun `opening without a page does nothing`() = runTest {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(page = null)
            val action = OnPersonSheetOpenAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.personSheet shouldBe SheetSession.Closed
            stateFlow.value.personDraft shouldBe null
        }
    }
}

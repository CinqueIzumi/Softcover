package nl.rhaydus.softcover.feature.profile.presentation.collector

import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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

class PersonSheetCollectorTest {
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

    private fun PersonDraft.sheet(recommended: Int) = toPersonSheet(
        recommended = recommended,
        people = emptyList(),
        recommenderId = 0L,
    )

    private val draft = PersonDraft(
        savedName = "Sam",
        name = "Sam",
        relation = "",
    )

    private fun pageRecommending(count: Int) = RecommenderPage(
        recommender = Recommender(
            id = 1,
            name = "Sam",
            note = null,
        ),
        record = RecommenderRecord(
            recommended = count,
            read = 0,
            averageRating = null,
            stillOnYourList = 0,
        ),
        stillOnYourList = emptyList(),
        read = emptyList(),
        didNotFinish = emptyList(),
    )

    private fun closedRequested(): SheetSession<PersonSheetUiModel, PersonSheetResult> {
        val open: SheetSession<PersonSheetUiModel, PersonSheetResult> =
            SheetSession.Open(model = draft.sheet(recommended = 0))

        return open.requestClose()
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `no draft leaves the sheet closed`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(personDraft = null)
            val collector = PersonSheetCollector()

            // ----- Act -----
            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Assert -----
            stateFlow.value.personSheet shouldBe SheetSession.Closed
            job.cancel()
        }

        @Test
        fun `an open sheet follows the draft as it is edited`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(
                personDraft = draft,
                personSheet = SheetSession.Open(model = draft.sheet(recommended = 0)),
            )

            val collector = PersonSheetCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            val edited = draft.copy(name = "")
            stateFlow.value = stateFlow.value.copy(personDraft = edited)

            // ----- Assert -----
            stateFlow.value.personSheet shouldBe SheetSession.Open(model = edited.sheet(recommended = 0))
            job.cancel()
        }

        @Test
        fun `the confirm description uses the page's recommended count`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val confirming = draft.copy(confirmingRemove = true)

            stateFlow.value = RecommenderUiState(
                page = pageRecommending(6),
                personDraft = draft,
                personSheet = SheetSession.Open(model = draft.sheet(recommended = 6)),
            )

            val collector = PersonSheetCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(personDraft = confirming)

            // ----- Assert -----
            val sheet = stateFlow.value.personSheet as SheetSession.Open

            sheet.model.scaffold.header.shouldNotBeNull().section.description.shouldNotBeNull()
                .joinToString(separator = "") { it.text } shouldBe
                "Sam comes off the 6 books they recommended, notes and all. The books stay in your library."

            job.cancel()
        }

        @Test
        fun `a close already requested survives a draft change`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(
                personDraft = draft,
                personSheet = closedRequested(),
            )

            val collector = PersonSheetCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(personDraft = draft.copy(name = "Samuel"))

            // ----- Assert -----
            (stateFlow.value.personSheet as SheetSession.Open).model.closeRequested shouldBe true
            job.cancel()
        }
    }
}

package nl.rhaydus.softcover.feature.profile.presentation.action

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderStanding
import nl.rhaydus.softcover.core.profile.domain.model.RecommendersInRange
import nl.rhaydus.softcover.feature.profile.presentation.event.StatsAtlasEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.recommendersSectionUiModel
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.StatsAtlasDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommendersSectionUiModel
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.StatsAtlasUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnRecommenderTappedActionTest {
    private lateinit var dependencies: StatsAtlasDependencies
    private lateinit var stateFlow: MutableStateFlow<StatsAtlasUiState>
    private lateinit var eventChannel: Channel<StatsAtlasEvent>
    private lateinit var scope: ActionScope<StatsAtlasUiState, StatsAtlasEvent, StatsAtlasLocalVariables>

    private val loaded: RecommendersSectionUiModel = recommendersSectionUiModel(
        recommenders = RecommendersInRange(
            baseCount = 10,
            recommendedBookCount = 3,
            hasAnyRecommendation = true,
            people = listOf(
                standing(
                    id = 7,
                    name = "Sam",
                ),
                standing(
                    id = 8,
                    name = "Jun",
                ),
            ),
        ),
        scope = StatsScope.AllTime,
    )

    private fun standing(
        id: Long,
        name: String,
    ) = RecommenderStanding(
        recommender = Recommender(
            id = id,
            name = name,
            note = null,
        ),
        record = RecommenderRecord(
            recommended = 2,
            read = 1,
            averageRating = null,
            stillOnYourList = 0,
        ),
    )

    @BeforeEach
    fun setUp() {
        dependencies = mockk(relaxed = true)
        stateFlow = MutableStateFlow(StatsAtlasUiState())
        eventChannel = Channel(Channel.BUFFERED)

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(StatsAtlasLocalVariables()),
            eventChannel = eventChannel,
        )
    }

    @Nested
    inner class Execute {
        @Test
        fun `opens the recommender for a loaded row`() = runTest {
            // ----- Arrange -----
            stateFlow.value = StatsAtlasUiState(recommendersSection = loaded)

            // ----- Act -----
            OnRecommenderTappedAction(recommenderId = 8).execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            val event = eventChannel.tryReceive().getOrNull()
                .shouldNotBeNull()
                .shouldBeInstanceOf<StatsAtlasEvent.OpenRecommender>()

            event.recommenderId shouldBe 8L
        }

        @Test
        fun `sends nothing for a loading stand-in row`() = runTest {
            // ----- Arrange -----
            val standIn = recommendersSectionUiModel(
                recommenders = null,
                scope = StatsScope.AllTime,
            )

            stateFlow.value = StatsAtlasUiState(recommendersSection = standIn)

            // ----- Act -----
            OnRecommenderTappedAction(recommenderId = standIn.rows.first().key).execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            eventChannel.tryReceive().getOrNull().shouldBeNull()
        }

        @Test
        fun `sends nothing for an id the rows do not hold`() = runTest {
            // ----- Arrange -----
            stateFlow.value = StatsAtlasUiState(recommendersSection = loaded)

            // ----- Act -----
            OnRecommenderTappedAction(recommenderId = 99).execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            eventChannel.tryReceive().getOrNull().shouldBeNull()
        }
    }
}

package nl.rhaydus.softcover.feature.profile.presentation.collector

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.profile.domain.model.RecommendedBook
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderPage
import nl.rhaydus.softcover.core.profile.domain.model.RecommenderRecord
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderGroup
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommenderContentCollectorTest {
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

    private fun pageWithPicks(count: Int): RecommenderPage = RecommenderPage(
        recommender = Recommender(
            id = 1,
            name = "Sam",
            note = null,
        ),
        record = RecommenderRecord(
            recommended = count,
            read = 0,
            averageRating = null,
            stillOnYourList = count,
        ),
        stillOnYourList = List(count) { index ->
            val book = mockk<Book> {
                every {
                    id
                } returns index + 1

                every {
                    displayTitle
                } returns "Book ${index + 1}"

                every {
                    authorString
                } returns "Author"

                every {
                    currentEdition
                } returns null

                every {
                    defaultEdition
                } returns null

                every {
                    coverUrl
                } returns "https://example.com/c.jpg"
            }

            RecommendedBook(
                book = book,
                note = null,
                rating = null,
            )
        },
        read = emptyList(),
        didNotFinish = emptyList(),
    )

    @Nested
    inner class OnLaunch {
        @Test
        fun `no page renders no content and no books`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(page = null)
            val collector = RecommenderContentCollector()

            // ----- Act -----
            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Assert -----
            stateFlow.value.content.shouldBeNull()
            stateFlow.value.books.cards.size shouldBe 0
            job.cancel()
        }

        @Test
        fun `expanding a group re-maps its rows`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(page = pageWithPicks(7))
            val collector = RecommenderContentCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(
                expandedGroups = persistentSetOf(RecommenderGroup.STILL_ON_YOUR_LIST),
            )

            // ----- Assert -----
            stateFlow.value.content.shouldNotBeNull().groups.single().cards.size shouldBe 7
            job.cancel()
        }

        @Test
        fun `the page going away clears the content`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = RecommenderUiState(page = pageWithPicks(2))
            val collector = RecommenderContentCollector()

            val job = launch {
                collector.onLaunch(
                    scope = scope,
                    dependencies = dependencies,
                )
            }

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(page = null)

            // ----- Assert -----
            stateFlow.value.content.shouldBeNull()
            job.cancel()
        }
    }
}

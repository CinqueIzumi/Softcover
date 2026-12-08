package nl.rhaydus.softcover.feature.profile.presentation.action

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.corpus.domain.usecase.UpdateRecommenderUseCase
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.profile.presentation.event.RecommenderEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.RecommenderDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.RecommenderUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnPersonSheetSaveClickActionTest {
    private lateinit var updateRecommenderUseCase: UpdateRecommenderUseCase
    private lateinit var dependencies: RecommenderDependencies
    private lateinit var stateFlow: MutableStateFlow<RecommenderUiState>
    private lateinit var scope: ActionScope<RecommenderUiState, RecommenderEvent, RecommenderLocalVariables>

    private val draft = PersonDraft(
        savedName = "Sam",
        name = " Samuel ",
        relation = " my sister ",
    )

    @BeforeEach
    fun setUp() {
        updateRecommenderUseCase = mockk()
        stateFlow = MutableStateFlow(RecommenderUiState())

        dependencies = mockk(relaxed = true) {
            every {
                recommenderId
            } returns 9L

            every {
                updateRecommenderUseCase
            } returns this@OnPersonSheetSaveClickActionTest.updateRecommenderUseCase
        }

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(RecommenderLocalVariables),
            eventChannel = Channel(Channel.BUFFERED),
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

        mockkObject(SnackBarManager)

        every {
            SnackBarManager.showSnackbar(title = any())
        } returns Unit
    }

    @AfterEach
    fun tearDown() {
        unmockkObject(SnackBarManager)
    }

    @Nested
    inner class Execute {
        @Test
        fun `success updates the trimmed person and requests close`() = runTest {
            // ----- Arrange -----
            coEvery {
                updateRecommenderUseCase(recommender = any())
            } returns Result.success(Unit)

            val action = OnPersonSheetSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 1) {
                updateRecommenderUseCase(
                    recommender = Recommender(
                        id = 9L,
                        name = "Samuel",
                        note = "my sister",
                    ),
                )
            }

            (stateFlow.value.personSheet as SheetSession.Open).model.closeRequested shouldBe true
        }

        @Test
        fun `failure keeps the sheet, clears saving and shows the snackbar`() = runTest {
            // ----- Arrange -----
            coEvery {
                updateRecommenderUseCase(recommender = any())
            } returns Result.failure(RuntimeException("disk"))

            val action = OnPersonSheetSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            (stateFlow.value.personSheet as SheetSession.Open).model.closeRequested shouldBe false
            stateFlow.value.personDraft shouldBe draft
            verify(exactly = 1) { SnackBarManager.showSnackbar(title = any()) }
        }

        @Test
        fun `a blank name does not update the person`() = runTest {
            // ----- Arrange -----
            val blank = draft.copy(name = "   ")
            stateFlow.value = stateFlow.value.copy(personDraft = blank)
            val action = OnPersonSheetSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 0) { updateRecommenderUseCase(recommender = any()) }
            stateFlow.value.personDraft shouldBe blank
        }

        @Test
        fun `a name clashing with another person does not update the person`() = runTest {
            // ----- Arrange -----
            val clashing = draft.copy(name = " pat ")

            stateFlow.value = stateFlow.value.copy(
                personDraft = clashing,
                people = persistentListOf(
                    Recommender(
                        id = 2L,
                        name = "Pat",
                        note = null,
                    ),
                ),
            )

            val action = OnPersonSheetSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 0) { updateRecommenderUseCase(recommender = any()) }
            stateFlow.value.personDraft shouldBe clashing
        }
    }
}

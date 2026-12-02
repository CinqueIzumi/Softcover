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
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.component.sheet.SheetSession
import nl.rhaydus.softcover.core.corpus.domain.usecase.CreateRecommenderUseCase
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.profile.presentation.event.PeopleEvent
import nl.rhaydus.softcover.feature.profile.presentation.mapper.toAddPersonSheet
import nl.rhaydus.softcover.feature.profile.presentation.screenmodel.PeopleDependencies
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleLocalVariables
import nl.rhaydus.softcover.feature.profile.presentation.state.PeopleUiState
import nl.rhaydus.softcover.feature.profile.presentation.state.PersonDraft
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnAddPersonSaveClickActionTest {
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
            } returns this@OnAddPersonSaveClickActionTest.createRecommenderUseCase
        }

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(PeopleLocalVariables),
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

    private fun open(draft: PersonDraft) = PeopleUiState(
        addDraft = draft,
        addSheet = SheetSession.Open(model = draft.toAddPersonSheet(people = emptyList())),
    )

    private fun draft(
        saving: Boolean = false,
        name: String = "  Grace ",
    ) = PersonDraft(
        savedName = "",
        name = name,
        relation = " colleague ",
        saving = saving,
    )

    @Nested
    inner class Execute {
        @Test
        fun `success creates the trimmed person`() = runTest {
            // ----- Arrange -----
            stateFlow.value = open(draft())

            coEvery {
                createRecommenderUseCase(person = any())
            } returns Result.success(Unit)

            val action = OnAddPersonSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 1) {
                createRecommenderUseCase(
                    person = NewRecommender(
                        name = "Grace",
                        note = "colleague",
                    ),
                )
            }
        }

        @Test
        fun `success closes the sheet and sends PersonAdded`() = runTest {
            // ----- Arrange -----
            stateFlow.value = open(draft())

            coEvery {
                createRecommenderUseCase(person = any())
            } returns Result.success(Unit)

            val action = OnAddPersonSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            (stateFlow.value.addSheet as SheetSession.Open).model.closeRequested shouldBe true
            eventChannel.tryReceive().getOrNull().shouldBeInstanceOf<PeopleEvent.PersonAdded>()
        }

        @Test
        fun `failure keeps the sheet and draft, clears saving and shows the snackbar`() = runTest {
            // ----- Arrange -----
            stateFlow.value = open(draft())

            coEvery {
                createRecommenderUseCase(person = any())
            } returns Result.failure(RuntimeException("disk"))

            val action = OnAddPersonSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            (stateFlow.value.addSheet as SheetSession.Open).model.closeRequested shouldBe false
            stateFlow.value.addDraft shouldBe draft(saving = false)
            eventChannel.tryReceive().getOrNull() shouldBe null
            verify(exactly = 1) { SnackBarManager.showSnackbar(title = any()) }
        }

        @Test
        fun `a tap while saving does nothing`() = runTest {
            // ----- Arrange -----
            stateFlow.value = open(draft(saving = true))
            val action = OnAddPersonSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 0) { createRecommenderUseCase(person = any()) }
            stateFlow.value.addDraft shouldBe draft(saving = true)
        }

        @Test
        fun `a blank name does not create anyone`() = runTest {
            // ----- Arrange -----
            stateFlow.value = open(draft(name = "   "))
            val action = OnAddPersonSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 0) { createRecommenderUseCase(person = any()) }
            stateFlow.value.addDraft shouldBe draft(name = "   ")
        }

        @Test
        fun `a name clashing with an existing person does not create anyone`() = runTest {
            // ----- Arrange -----
            stateFlow.value = open(draft(name = " grace ")).copy(
                people = persistentListOf(
                    Recommender(
                        id = 4L,
                        name = "Grace",
                        note = null,
                    ),
                ),
            )

            val action = OnAddPersonSaveClickAction()

            // ----- Act -----
            action.execute(
                dependencies = dependencies,
                scope = scope,
            )

            // ----- Assert -----
            coVerify(exactly = 0) { createRecommenderUseCase(person = any()) }
            stateFlow.value.addDraft shouldBe draft(name = " grace ")
        }
    }
}

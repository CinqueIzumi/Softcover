package nl.rhaydus.softcover.feature.book_detail.presentation.action

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.book.domain.usecase.GetAllUserBooksUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveAllBookRecommendationsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommendersUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.SaveBookRecommendationsUseCase
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.PickedPerson
import nl.rhaydus.softcover.core.domain.model.RecommendationPick
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.book_detail.presentation.buildBookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.buildQuoteBook
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.recommenderKey
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendBody
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendDraft
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendSheetState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnSaveRecommendActionTest {
    private lateinit var getAllUserBooksUseCase: GetAllUserBooksUseCase
    private lateinit var observeAllBookRecommendationsUseCase: ObserveAllBookRecommendationsUseCase
    private lateinit var observeRecommendersUseCase: ObserveRecommendersUseCase
    private lateinit var saveBookRecommendationsUseCase: SaveBookRecommendationsUseCase
    private val saved = mutableListOf<List<RecommendationPick>>()
    private val draftWhenSaving = mutableListOf<RecommendDraft?>()
    private lateinit var stateFlow: MutableStateFlow<BookDetailUiState>
    private lateinit var eventChannel: Channel<BookDetailEvent>
    private lateinit var scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>

    private val ann = Recommender(
        id = 1,
        name = "Ann",
        note = null,
    )
    private val bob = Recommender(
        id = 2,
        name = "Bob",
        note = null,
    )
    private val cy = Recommender(
        id = 3,
        name = "Cy",
        note = null,
    )
    private val dee = Recommender(
        id = 4,
        name = "Dee",
        note = null,
    )

    private fun draft(vararg selected: Recommender) = RecommendDraft(
        selectedKeys = selected.map { recommenderKey(it.id) }.toSet(),
        notes = emptyMap(),
        addedPeople = emptyList(),
        body = RecommendBody.Pick(query = ""),
    )

    private fun open(draft: RecommendDraft?) {
        stateFlow.value = buildBookDetailUiState(bookId = 42).copy(
            recommendSheet = RecommendSheetState(draft = draft),
        )
    }

    @BeforeEach
    fun setUp() {
        saved.clear()
        draftWhenSaving.clear()

        getAllUserBooksUseCase = mockk<GetAllUserBooksUseCase>().also {
            every {
                it()
            } returns flowOf(listOf(buildQuoteBook(id = 7), buildQuoteBook(id = 8)))
        }

        observeAllBookRecommendationsUseCase = mockk<ObserveAllBookRecommendationsUseCase>().also {
            every {
                it()
            } returns flowOf(
                listOf(
                    BookRecommendation(
                        bookId = 7,
                        recommenderId = 2,
                        note = null,
                    ),
                    BookRecommendation(
                        bookId = 8,
                        recommenderId = 2,
                        note = null,
                    ),
                    BookRecommendation(
                        bookId = 7,
                        recommenderId = 1,
                        note = null,
                    ),
                    BookRecommendation(
                        bookId = 99,
                        recommenderId = 3,
                        note = null,
                    ),
                    BookRecommendation(
                        bookId = 99,
                        recommenderId = 3,
                        note = null,
                    ),
                    BookRecommendation(
                        bookId = 98,
                        recommenderId = 3,
                        note = null,
                    ),
                ),
            )
        }

        observeRecommendersUseCase = mockk<ObserveRecommendersUseCase>().also {
            every {
                it()
            } returns flowOf(listOf(dee, cy, ann, bob))
        }

        stateFlow = MutableStateFlow(buildBookDetailUiState(bookId = 42))
        eventChannel = Channel(Channel.BUFFERED)

        saveBookRecommendationsUseCase = mockk<SaveBookRecommendationsUseCase>().also {
            coEvery {
                it(
                    bookId = 42,
                    picks = any(),
                    unpickedPeople = any(),
                )
            } answers {
                saved += secondArg<List<RecommendationPick>>()
                draftWhenSaving += stateFlow.value.recommendSheet.draft
                Result.success(Unit)
            }
        }

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(BookDetailLocalVariables()),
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

    private fun stubDependencies(testScope: TestScope): BookDetailDependencies {
        val dispatcher = UnconfinedTestDispatcher(testScope.testScheduler)

        return mockk<BookDetailDependencies>(relaxed = true).also { mock ->
            every {
                mock.getAllUserBooksUseCase
            } returns getAllUserBooksUseCase

            every {
                mock.observeAllBookRecommendationsUseCase
            } returns observeAllBookRecommendationsUseCase

            every {
                mock.observeRecommendersUseCase
            } returns observeRecommendersUseCase

            every {
                mock.saveBookRecommendationsUseCase
            } returns saveBookRecommendationsUseCase

            every {
                mock.coroutineScope
            } returns testScope

            every {
                mock.mainDispatcher
            } returns dispatcher

            every {
                mock.launch(any())
            } answers { callOriginal() }
        }
    }

    @Nested
    inner class Execute {
        @Test
        fun `does nothing when there is no draft`() = runTest {
            // ----- Arrange -----
            open(draft = null)

            // ----- Act -----
            OnSaveRecommendAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            saved.shouldBeEmpty()
            eventChannel.tryReceive().getOrNull().shouldBeNull()
        }

        @Test
        fun `clears the draft before the write`() = runTest {
            // ----- Arrange -----
            open(draft = draft(ann))

            // ----- Act -----
            OnSaveRecommendAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            saved.size shouldBe 1
            draftWhenSaving.single().shouldBeNull()
            stateFlow.value.recommendSheet.draft.shouldBeNull()
        }

        @Test
        fun `saves the picks ordered by library-only count then name`() = runTest {
            // ----- Arrange -----
            open(
                draft = draft(
                    ann,
                    bob,
                    cy,
                    dee,
                ),
            )

            // ----- Act -----
            OnSaveRecommendAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            saved.single().map { it.person } shouldBe listOf(
                PickedPerson.Existing(id = 2),
                PickedPerson.Existing(id = 1),
                PickedPerson.Existing(id = 3),
                PickedPerson.Existing(id = 4),
            )
        }

        @Test
        fun `sends MutationSucceededEvent after a successful save`() = runTest {
            // ----- Arrange -----
            open(draft = draft(ann))

            // ----- Act -----
            OnSaveRecommendAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            eventChannel.tryReceive().getOrNull().shouldBeInstanceOf<BookDetailEvent.MutationSucceededEvent>()
        }

        @Test
        fun `sends MutationFailedEvent when the save fails`() = runTest {
            // ----- Arrange -----
            coEvery {
                saveBookRecommendationsUseCase(
                    bookId = 42,
                    picks = any(),
                    unpickedPeople = any(),
                )
            } returns Result.failure(RuntimeException("save failed"))

            open(draft = draft(ann))

            // ----- Act -----
            OnSaveRecommendAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            eventChannel.tryReceive().getOrNull().shouldBeInstanceOf<BookDetailEvent.MutationFailedEvent>()
        }

        @Test
        fun `sends MutationFailedEvent without saving when the ordering inputs cannot be read`() = runTest {
            // ----- Arrange -----
            every {
                getAllUserBooksUseCase()
            } returns flow { throw RuntimeException("read failed") }

            open(draft = draft(ann))

            // ----- Act -----
            OnSaveRecommendAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            saved.shouldBeEmpty()
            eventChannel.tryReceive().getOrNull().shouldBeInstanceOf<BookDetailEvent.MutationFailedEvent>()
        }
    }
}

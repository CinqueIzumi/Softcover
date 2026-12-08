package nl.rhaydus.softcover.feature.book_detail.presentation.action

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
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
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveBookRecommendationsUseCase
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.feature.book_detail.presentation.buildBookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.buildQuoteBook
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.toRecommendDraft
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnOpenRecommendSheetActionTest {
    private lateinit var observeBookRecommendationsUseCase: ObserveBookRecommendationsUseCase
    private lateinit var stateFlow: MutableStateFlow<BookDetailUiState>
    private lateinit var scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>

    @BeforeEach
    fun setUp() {
        observeBookRecommendationsUseCase = mockk()

        stateFlow = MutableStateFlow(buildBookDetailUiState(bookId = 42))

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(BookDetailLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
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
                mock.observeBookRecommendationsUseCase
            } returns observeBookRecommendationsUseCase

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
        fun `opens no draft when the book has not loaded`() = runTest {
            // ----- Arrange -----
            every {
                observeBookRecommendationsUseCase(bookId = 42)
            } returns flowOf(emptyList())

            // ----- Act -----
            OnOpenRecommendSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.recommendSheet.draft.shouldBeNull()
        }

        @Test
        fun `seeds the draft from the recommendations of this book`() = runTest {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState(bookId = 42).copy(book = buildQuoteBook())

            val recommendations = listOf(
                BookRecommendation(
                    bookId = 42,
                    recommenderId = 2,
                    note = "Loved it",
                ),
                BookRecommendation(
                    bookId = 42,
                    recommenderId = 5,
                    note = null,
                ),
            )

            every {
                observeBookRecommendationsUseCase(bookId = 42)
            } returns flowOf(recommendations)

            // ----- Act -----
            OnOpenRecommendSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.recommendSheet.draft shouldBe recommendations.toRecommendDraft().asOpened()
        }

        @Test
        fun `leaves the draft null when the recommendations cannot be read`() = runTest {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState(bookId = 42).copy(book = buildQuoteBook())

            every {
                observeBookRecommendationsUseCase(bookId = 42)
            } returns flow { throw RuntimeException("read failed") }

            // ----- Act -----
            OnOpenRecommendSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.recommendSheet.draft.shouldBeNull()
        }
    }
}

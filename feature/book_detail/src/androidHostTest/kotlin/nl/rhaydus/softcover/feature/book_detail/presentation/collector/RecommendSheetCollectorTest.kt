package nl.rhaydus.softcover.feature.book_detail.presentation.collector

import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.usecase.GetAllUserBooksUseCase
import nl.rhaydus.softcover.core.component.sheet.isClosing
import nl.rhaydus.softcover.core.component.sheet.isOpen
import nl.rhaydus.softcover.core.component.sheet.modelOrNull
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveAllBookRecommendationsUseCase
import nl.rhaydus.softcover.core.corpus.domain.usecase.ObserveRecommendersUseCase
import nl.rhaydus.softcover.core.domain.model.BookRecommendation
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.feature.book_detail.presentation.buildBookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.buildQuoteBook
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.recommenderKey
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.toRecommendSheet
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendBody
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendDraft
import nl.rhaydus.softcover.feature.book_detail.presentation.state.RecommendSheetState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendSheetCollectorTest {
    private val sam = Recommender(
        id = 1,
        name = "Sam",
        note = null,
    )
    private val mum = Recommender(
        id = 2,
        name = "Mum",
        note = null,
    )
    private val counts = mapOf(2L to 1)

    private lateinit var dependencies: BookDetailDependencies
    private lateinit var stateFlow: MutableStateFlow<BookDetailUiState>
    private lateinit var scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>

    private fun draft(query: String = "") = RecommendDraft(
        selectedKeys = setOf(recommenderKey(1)),
        notes = emptyMap(),
        addedPeople = emptyList(),
        body = RecommendBody.Pick(query = query),
    )

    private fun withDraft(draft: RecommendDraft?) = buildBookDetailUiState().copy(
        book = buildQuoteBook(title = "Piranesi"),
        recommendSheet = RecommendSheetState(draft = draft),
    )

    @BeforeEach
    fun setUp() {
        stateFlow = MutableStateFlow(buildBookDetailUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(BookDetailLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )

        val observeRecommendersUseCase = mockk<ObserveRecommendersUseCase>().also {
            every {
                it()
            } returns MutableStateFlow(listOf(sam, mum))
        }

        val observeAllBookRecommendationsUseCase = mockk<ObserveAllBookRecommendationsUseCase>().also {
            every {
                it()
            } returns MutableStateFlow(
                listOf(
                    BookRecommendation(
                        bookId = 7,
                        recommenderId = 2,
                        note = null,
                    ),
                    BookRecommendation(
                        bookId = 99,
                        recommenderId = 1,
                        note = null,
                    ),
                ),
            )
        }

        val getAllUserBooksUseCase = mockk<GetAllUserBooksUseCase>().also {
            every {
                it()
            } returns MutableStateFlow(listOf(buildQuoteBook(id = 7)))
        }

        dependencies = mockk<BookDetailDependencies>(relaxed = true).also {
            every {
                it.observeRecommendersUseCase
            } returns observeRecommendersUseCase

            every {
                it.observeAllBookRecommendationsUseCase
            } returns observeAllBookRecommendationsUseCase

            every {
                it.getAllUserBooksUseCase
            } returns getAllUserBooksUseCase
        }
    }

    private fun TestScope.launchCollector() {
        backgroundScope.launch {
            RecommendSheetCollector().onLaunch(
                scope = scope,
                dependencies = dependencies,
            )
        }
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `opens the sheet with a model of the draft and the people ordered by library count`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            val draft = draft()
            stateFlow.value = withDraft(draft)

            // ----- Act -----
            launchCollector()

            // ----- Assert -----
            stateFlow.value.recommendSheet.sheet.modelOrNull shouldBe draft.toRecommendSheet(
                bookTitle = "Piranesi",
                recommenders = listOf(sam, mum),
                counts = counts,
            )
        }

        @Test
        fun `follows the draft as the reader edits it`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = withDraft(draft())
            launchCollector()
            val edited = draft(query = "mu")

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(
                recommendSheet = RecommendSheetState(
                    draft = edited,
                    sheet = stateFlow.value.recommendSheet.sheet,
                ),
            )

            // ----- Assert -----
            stateFlow.value.recommendSheet.sheet.modelOrNull shouldBe edited.toRecommendSheet(
                bookTitle = "Piranesi",
                recommenders = listOf(sam, mum),
                counts = counts,
            )
        }

        @Test
        fun `asks the sheet to hide once the draft is cleared`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = withDraft(draft())
            launchCollector()

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(
                recommendSheet = stateFlow.value.recommendSheet.copy(draft = null),
            )

            // ----- Assert -----
            stateFlow.value.recommendSheet.sheet.isOpen shouldBe true
            stateFlow.value.recommendSheet.sheet.isClosing shouldBe true
        }

        @Test
        fun `keeps the sheet closed while the book has not loaded`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState().copy(recommendSheet = RecommendSheetState(draft = draft()))

            // ----- Act -----
            launchCollector()

            // ----- Assert -----
            stateFlow.value.recommendSheet.sheet.isOpen shouldBe false
        }
    }
}

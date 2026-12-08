package nl.rhaydus.softcover.feature.book_detail.presentation.action

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.designsystem.util.SnackBarManager
import nl.rhaydus.softcover.core.corpus.domain.usecase.GetBookCopyUseCase
import nl.rhaydus.softcover.core.domain.model.AcquisitionKind
import nl.rhaydus.softcover.core.domain.model.AcquisitionSource
import nl.rhaydus.softcover.core.domain.model.BookCopy
import nl.rhaydus.softcover.core.domain.model.PricePaid
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetCurrenciesUseCase
import nl.rhaydus.softcover.core.preferences.domain.usecase.GetUsualCurrencyAsFlowUseCase
import nl.rhaydus.softcover.feature.book_detail.presentation.EURO
import nl.rhaydus.softcover.feature.book_detail.presentation.TEST_CURRENCIES
import nl.rhaydus.softcover.feature.book_detail.presentation.YEN
import nl.rhaydus.softcover.feature.book_detail.presentation.buildBookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.buildQuoteBook
import nl.rhaydus.softcover.feature.book_detail.presentation.buildWhereYouGotItDraft
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.mapper.toKey
import nl.rhaydus.softcover.feature.book_detail.presentation.screenmodel.BookDetailDependencies
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.state.WhereYouGotItSource
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class OnOpenWhereYouGotItSheetActionTest {
    private lateinit var getBookCopyUseCase: GetBookCopyUseCase
    private lateinit var getCurrenciesUseCase: GetCurrenciesUseCase
    private lateinit var getUsualCurrencyAsFlowUseCase: GetUsualCurrencyAsFlowUseCase
    private lateinit var stateFlow: MutableStateFlow<BookDetailUiState>
    private lateinit var scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>

    @BeforeEach
    fun setUp() {
        getBookCopyUseCase = mockk()

        getCurrenciesUseCase = mockk<GetCurrenciesUseCase>().also {
            every {
                it()
            } returns TEST_CURRENCIES
        }

        getUsualCurrencyAsFlowUseCase = mockk<GetUsualCurrencyAsFlowUseCase>().also {
            every {
                it()
            } returns flowOf(EURO)
        }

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
                mock.getBookCopyUseCase
            } returns getBookCopyUseCase

            every {
                mock.getCurrenciesUseCase
            } returns getCurrenciesUseCase

            every {
                mock.getUsualCurrencyAsFlowUseCase
            } returns getUsualCurrencyAsFlowUseCase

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
        fun `seeds the draft from the stored copy of this book`() = runTest {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState(bookId = 42).copy(book = buildQuoteBook())

            coEvery {
                getBookCopyUseCase(bookId = 42)
            } returns Result.success(
                BookCopy(
                    bookId = 42,
                    source = AcquisitionSource.Preset(kind = AcquisitionKind.GIFT),
                ),
            )

            // ----- Act -----
            OnOpenWhereYouGotItSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.whereYouGotItDraft shouldBe buildWhereYouGotItDraft(
                source = WhereYouGotItSource.Preset(key = AcquisitionKind.GIFT.toKey()),
                currencyCode = EURO.code,
            ).asOpened()
        }

        @Test
        fun `seeds the usual currency and an empty amount when the copy has no price`() = runTest {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState(bookId = 42).copy(book = buildQuoteBook())

            every {
                getUsualCurrencyAsFlowUseCase()
            } returns flowOf(YEN)

            coEvery {
                getBookCopyUseCase(bookId = 42)
            } returns Result.success(BookCopy(bookId = 42))

            // ----- Act -----
            OnOpenWhereYouGotItSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.whereYouGotItDraft shouldBe buildWhereYouGotItDraft(currencyCode = YEN.code).asOpened()
        }

        @Test
        fun `seeds the stored price in its own currency even when the usual currency differs`() = runTest {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState(bookId = 42).copy(book = buildQuoteBook())

            every {
                getUsualCurrencyAsFlowUseCase()
            } returns flowOf(YEN)

            coEvery {
                getBookCopyUseCase(bookId = 42)
            } returns Result.success(
                BookCopy(
                    bookId = 42,
                    price = PricePaid(
                        amountThousandths = 14_500,
                        currencyCode = EURO.code,
                    ),
                ),
            )

            // ----- Act -----
            OnOpenWhereYouGotItSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.whereYouGotItDraft shouldBe buildWhereYouGotItDraft(
                amountText = "14.50",
                currencyCode = EURO.code,
            ).asOpened()
        }

        @Test
        fun `leaves no draft and shows a message when the copy cannot be read`() = runTest {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState(bookId = 42).copy(book = buildQuoteBook())

            coEvery {
                getBookCopyUseCase(bookId = 42)
            } returns Result.failure(RuntimeException("read failed"))

            // ----- Act -----
            OnOpenWhereYouGotItSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.whereYouGotItDraft.shouldBeNull()

            verify(exactly = 1) {
                SnackBarManager.showSnackbar(title = "Couldn't load where you got it. Try again.")
            }
        }

        @Test
        fun `leaves no draft and shows a message when the usual currency cannot be read`() = runTest {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState(bookId = 42).copy(book = buildQuoteBook())

            every {
                getUsualCurrencyAsFlowUseCase()
            } returns flow { throw RuntimeException("settings failed") }

            coEvery {
                getBookCopyUseCase(bookId = 42)
            } returns Result.success(BookCopy(bookId = 42))

            // ----- Act -----
            OnOpenWhereYouGotItSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.whereYouGotItDraft.shouldBeNull()

            verify(exactly = 1) {
                SnackBarManager.showSnackbar(title = "Couldn't load where you got it. Try again.")
            }
        }

        @Test
        fun `leaves no draft and shows a message when there is no usual currency`() = runTest {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState(bookId = 42).copy(book = buildQuoteBook())

            every {
                getUsualCurrencyAsFlowUseCase()
            } returns emptyFlow()

            coEvery {
                getBookCopyUseCase(bookId = 42)
            } returns Result.success(BookCopy(bookId = 42))

            // ----- Act -----
            OnOpenWhereYouGotItSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.whereYouGotItDraft.shouldBeNull()

            verify(exactly = 1) {
                SnackBarManager.showSnackbar(title = "Couldn't load where you got it. Try again.")
            }
        }

        @Test
        fun `seeds no draft while the book has not loaded`() = runTest {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState(bookId = 42)

            // ----- Act -----
            OnOpenWhereYouGotItSheetAction().execute(
                dependencies = stubDependencies(this),
                scope = scope,
            )

            // ----- Assert -----
            stateFlow.value.whereYouGotItDraft.shouldBeNull()
        }
    }
}

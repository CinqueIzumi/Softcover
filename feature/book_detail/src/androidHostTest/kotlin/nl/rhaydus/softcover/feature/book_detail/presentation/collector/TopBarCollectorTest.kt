package nl.rhaydus.softcover.feature.book_detail.presentation.collector

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.mockk
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.preview.PreviewData
import nl.rhaydus.softcover.feature.book_detail.presentation.buildBookDetailUiState
import nl.rhaydus.softcover.feature.book_detail.presentation.event.BookDetailEvent
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailLocalVariables
import nl.rhaydus.softcover.feature.book_detail.presentation.state.BookDetailUiState
import nl.rhaydus.toad.ActionScope
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class TopBarCollectorTest {
    private lateinit var stateFlow: MutableStateFlow<BookDetailUiState>
    private lateinit var scope: ActionScope<BookDetailUiState, BookDetailEvent, BookDetailLocalVariables>

    private val offShelfBook = PreviewData.baseBook.copy(
        bookTitle = "The Shadow of the Wind",
        userBook = null,
    )

    @BeforeEach
    fun setUp() {
        stateFlow = MutableStateFlow(buildBookDetailUiState())

        scope = ActionScope(
            stateFlow = stateFlow,
            localVariablesFlow = MutableStateFlow(BookDetailLocalVariables()),
            eventChannel = Channel(Channel.BUFFERED),
        )
    }

    private fun TestScope.launchCollector() {
        backgroundScope.launch {
            TopBarCollector().onLaunch(
                scope = scope,
                dependencies = mockk(relaxed = true),
            )
        }
    }

    @Nested
    inner class OnLaunch {
        @Test
        fun `titles the top bar with the book`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState().copy(book = offShelfBook)

            // ----- Act -----
            launchCollector()

            // ----- Assert -----
            stateFlow.value.topBar.title shouldBe "The Shadow of the Wind"
        }

        @Test
        fun `follows a previewed edition's title`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState().copy(book = offShelfBook)

            launchCollector()

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(
                previewEdition = PreviewData.baseEdition.copy(
                    id = 77,
                    title = "A Sombra do Vento",
                ),
            )

            // ----- Assert -----
            stateFlow.value.topBar.title shouldBe "A Sombra do Vento"
        }

        @Test
        fun `clears the title when the book goes away`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            stateFlow.value = buildBookDetailUiState().copy(book = offShelfBook)

            launchCollector()

            // ----- Act -----
            stateFlow.value = stateFlow.value.copy(book = null)

            // ----- Assert -----
            stateFlow.value.topBar.title.shouldBeNull()
        }
    }
}

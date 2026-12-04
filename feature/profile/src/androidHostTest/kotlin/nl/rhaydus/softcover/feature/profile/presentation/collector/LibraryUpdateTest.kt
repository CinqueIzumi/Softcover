package nl.rhaydus.softcover.feature.profile.presentation.collector

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.usecase.FillUnfetchedUserBooksUseCase
import nl.rhaydus.softcover.core.book.domain.usecase.ObserveUnfetchedUserBookCountUseCase
import nl.rhaydus.softcover.core.component.callout.CalloutActionUiModel
import nl.rhaydus.softcover.core.component.callout.CalloutUiModel
import nl.rhaydus.softcover.feature.profile.presentation.mapper.libraryUpdateFailedCallout
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class LibraryUpdateTest {
    private lateinit var unfetchedCount: MutableStateFlow<Int>
    private lateinit var observeUnfetchedUserBookCountUseCase: ObserveUnfetchedUserBookCountUseCase
    private lateinit var fillUnfetchedUserBooksUseCase: FillUnfetchedUserBooksUseCase
    private val callouts = mutableListOf<CalloutUiModel?>()

    @BeforeEach
    fun setUp() {
        unfetchedCount = MutableStateFlow(0)
        observeUnfetchedUserBookCountUseCase = mockk()
        fillUnfetchedUserBooksUseCase = mockk()

        every {
            observeUnfetchedUserBookCountUseCase()
        } returns unfetchedCount
    }

    private suspend fun run() = runLibraryUpdate(
        observeUnfetchedUserBookCountUseCase = observeUnfetchedUserBookCountUseCase,
        fillUnfetchedUserBooksUseCase = fillUnfetchedUserBooksUseCase,
        onCallout = { callout -> callouts += callout },
    )

    @Nested
    inner class RunLibraryUpdate {
        @Test
        fun `shows nothing and fetches nothing when every book is fully fetched`() = runTest {
            // ----- Arrange -----

            // ----- Act -----
            run()

            // ----- Assert -----
            callouts.shouldBeEmpty()

            coVerify(exactly = 0) {
                fillUnfetchedUserBooksUseCase()
            }
        }

        @Test
        fun `moves the progress as the unfetched count drops, then clears`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            unfetchedCount.value = 4
            val gate = CompletableDeferred<Unit>()

            coEvery {
                fillUnfetchedUserBooksUseCase()
            } coAnswers {
                gate.await()
                Result.success(Unit)
            }

            val job = launch { run() }

            // ----- Act -----
            unfetchedCount.value = 2
            unfetchedCount.value = 0
            gate.complete(Unit)

            // ----- Assert -----
            callouts.dropLast(1).map { callout ->
                (callout?.callToAction as CalloutActionUiModel.Progress).fraction
            } shouldBe listOf(0f, 0.5f, 1f)

            callouts.last() shouldBe null
            job.join()
        }

        @Test
        fun `shows the failure callout when books are still unfetched after the fill`() = runTest(UnconfinedTestDispatcher()) {
            // ----- Arrange -----
            unfetchedCount.value = 3

            coEvery {
                fillUnfetchedUserBooksUseCase()
            } returns Result.failure(IllegalStateException("offline"))

            // ----- Act -----
            run()

            // ----- Assert -----
            callouts.last() shouldBe libraryUpdateFailedCallout()
        }
    }
}

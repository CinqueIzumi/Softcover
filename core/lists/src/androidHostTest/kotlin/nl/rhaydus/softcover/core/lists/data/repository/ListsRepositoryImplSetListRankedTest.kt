package nl.rhaydus.softcover.core.lists.data.repository

import io.kotest.assertions.throwables.shouldThrow
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.book.domain.repository.BooksRepository
import nl.rhaydus.softcover.core.domain.connectivity.ListWriteDrainer
import nl.rhaydus.softcover.core.domain.connectivity.ListWriteQueue
import nl.rhaydus.softcover.core.domain.model.ApplicationScope
import nl.rhaydus.softcover.core.domain.model.PrivacySetting
import nl.rhaydus.softcover.core.lists.data.datasource.ListsLocalDataSource
import nl.rhaydus.softcover.core.lists.data.datasource.ListsRemoteDataSource
import nl.rhaydus.softcover.core.lists.data.model.ListMetadata
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ListsRepositoryImplSetListRankedTest {
    private lateinit var listsRemoteDataSource: ListsRemoteDataSource
    private lateinit var listsLocalDataSource: ListsLocalDataSource
    private val booksRepository = mockk<BooksRepository>()
    private lateinit var listWriteQueue: ListWriteQueue
    private lateinit var listWriteDrainer: ListWriteDrainer
    private lateinit var repository: ListsRepositoryImpl

    @BeforeEach
    fun setUp() {
        listsRemoteDataSource = mockk(relaxed = true)
        listsLocalDataSource = mockk(relaxed = true)
        listWriteQueue = mockk(relaxed = true)
        listWriteDrainer = mockk(relaxed = true)

        repository = ListsRepositoryImpl(
            listsRemoteDataSource = listsRemoteDataSource,
            listsLocalDataSource = listsLocalDataSource,
            booksRepository = booksRepository,
            applicationScope = ApplicationScope(scope = CoroutineScope(UnconfinedTestDispatcher())),
            listWriteQueue = listWriteQueue,
            listWriteDrainer = listWriteDrainer,
        )
    }

    private fun stubListMetadata(): ListMetadata = ListMetadata(
        id = 1,
        name = "my list",
        slug = "my-list",
        ranked = false,
        privacy = PrivacySetting.PUBLIC,
        signature = "signature",
    )

    @Nested
    inner class SetListRanked {
        @Test
        fun `sets ranked locally, sends it to Hardcover and stores the refreshed list metadata on success`() = runTest {
            // ----- Arrange -----
            val listId = 5
            val ranked = true
            val refreshed = stubListMetadata()

            coJustRun {
                listsLocalDataSource.setListRanked(
                    listId = listId,
                    ranked = ranked,
                )
            }

            coEvery {
                listsRemoteDataSource.setListRanked(
                    listId = listId,
                    ranked = ranked,
                )
            } returns refreshed

            coJustRun {
                listsLocalDataSource.updateListMetadata(metadata = refreshed)
            }

            // ----- Act -----
            repository.setListRanked(
                listId = listId,
                ranked = ranked,
            )

            // ----- Assert -----
            coVerify(exactly = 1) {
                listsLocalDataSource.setListRanked(
                    listId = listId,
                    ranked = ranked,
                )
            }

            coVerify(exactly = 1) {
                listsRemoteDataSource.setListRanked(
                    listId = listId,
                    ranked = ranked,
                )
            }

            coVerify(exactly = 1) {
                listsLocalDataSource.updateListMetadata(metadata = refreshed)
            }
        }

        @Test
        fun `rolls back local with ranked inverted and rethrows when remote fails`() = runTest {
            // ----- Arrange -----
            val listId = 5
            val ranked = true
            val remoteError = RuntimeException("network error")

            coJustRun {
                listsLocalDataSource.setListRanked(
                    listId = any(),
                    ranked = any(),
                )
            }

            coEvery {
                listsRemoteDataSource.setListRanked(
                    listId = listId,
                    ranked = ranked,
                )
            } throws remoteError

            // ----- Act & Assert -----
            shouldThrow<RuntimeException> {
                repository.setListRanked(
                    listId = listId,
                    ranked = ranked,
                )
            }

            coVerify(exactly = 1) {
                listsLocalDataSource.setListRanked(
                    listId = listId,
                    ranked = ranked,
                )
            }

            coVerify(exactly = 1) {
                listsLocalDataSource.setListRanked(
                    listId = listId,
                    ranked = ranked.not(),
                )
            }

            coVerify(exactly = 0) {
                listsLocalDataSource.updateListMetadata(metadata = any())
            }
        }
    }
}

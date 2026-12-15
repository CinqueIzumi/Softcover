package nl.rhaydus.softcover.feature.widget.presentation.mapper

import android.graphics.Bitmap
import app.cash.turbine.test
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.mockk
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.domain.model.Author
import nl.rhaydus.softcover.core.domain.model.Book
import nl.rhaydus.softcover.core.domain.model.BookEdition
import nl.rhaydus.softcover.core.domain.model.BookListSummary
import nl.rhaydus.softcover.core.domain.model.PoolSummary
import nl.rhaydus.softcover.core.domain.model.ThemeConfiguration
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickBook
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickCandidates
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickResolution
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickSettings
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickSettingsChange
import nl.rhaydus.softcover.feature.widget.domain.model.RandomPickSource
import nl.rhaydus.softcover.feature.widget.presentation.model.BookArtworkUiModel
import nl.rhaydus.softcover.feature.widget.presentation.model.RandomPickWidgetUiModel
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.seconds

class RandomPickWidgetModelsTest {
    private val requestedBookIds = mutableListOf<Int>()
    private val requestedHeights = mutableListOf<Int>()

    private fun book(id: Int): Book = realBook().copy(
        id = id,
        bookTitle = "Title $id",
        authors = listOf(
            Author(
                id = id,
                name = "Author $id",
            ),
        ),
    )

    private fun edition(
        title: String,
        authorName: String,
    ): BookEdition = BookEdition(
        id = 50,
        canonicalId = null,
        bookId = 4,
        publisher = null,
        title = title,
        url = null,
        localImagePath = null,
        isbn10 = null,
        isbn13 = null,
        pages = null,
        audioSeconds = null,
        authors = listOf(
            Author(
                id = 1,
                name = authorName,
            ),
        ),
        releaseYear = 2000,
        format = "",
        owned = false,
    )

    private fun realBook(): Book = Book(
        id = 4,
        bookTitle = "Book title",
        editions = emptyList(),
        defaultEdition = null,
        rating = 0.0,
        description = "",
        releaseYear = 2000,
        coverUrl = "",
        authors = listOf(
            Author(
                id = 2,
                name = "Book author",
            ),
        ),
        usersCount = 0,
        ratingsCount = 0,
        bookSeries = null,
        positionsInSeries = emptyList(),
        isCompilation = false,
        userBook = null,
    )

    private fun pick(id: Int): RandomPickBook = RandomPickBook(
        book = book(id),
        listEdition = null,
    )

    private fun list(
        id: Int,
        name: String,
    ): BookListSummary = BookListSummary(
        id = id,
        name = name,
        slug = "list-$id",
        ranked = false,
        bookCount = 0,
    )

    private val noCandidates = RandomPickCandidates(
        lists = emptyList(),
        wantToRead = PoolSummary.Empty,
        unreadOnLists = emptyMap(),
    )

    private val bitmap = mockk<Bitmap>()

    private val artwork = BookArtworkUiModel(
        backdrop = null,
        veil = bitmap,
        veilLift = bitmap,
        washPrimary = bitmap,
        washTertiary = bitmap,
    )

    private fun models(
        isSignedIn: Boolean = true,
        resolution: Result<RandomPickResolution>,
        candidates: Flow<RandomPickCandidates> = flowOf(noCandidates),
        observePick: (Int) -> Flow<RandomPickBook?> = { flowOf(pick(it)) },
        changes: Flow<Unit> = flowOf(Unit),
        settingsChanges: Flow<RandomPickSettingsChange> = emptyFlow(),
        coverHeightDp: Flow<Int> = flowOf(200),
        coverBitmap: suspend (RandomPickBook) -> Bitmap? = { null },
        artwork: suspend (RandomPickBook) -> BookArtworkUiModel? = { null },
    ): Flow<RandomPickWidgetUiModel> = randomPickWidgetModels(
        isSignedIn = flowOf(isSignedIn),
        themeConfiguration = flowOf(ThemeConfiguration()),
        candidates = candidates,
        changes = changes,
        settingsChanges = settingsChanges,
        resolve = { resolution },
        observePick = { _, bookId, _ -> observePick(bookId) },
        coverBitmap = { pick, heightDp ->
            requestedBookIds += pick.book.id
            requestedHeights += heightDp
            coverBitmap(pick)
        },
        coverHeightDp = coverHeightDp,
        artwork = { pick -> artwork(pick) },
    )

    @Nested
    inner class EyebrowFor {
        @Test
        fun `labels each source in upper case`() {
            // ----- Arrange -----
            val lists = listOf(
                list(
                    id = 5,
                    name = "Beach reads",
                ),
            )

            // ----- Act -----
            val labels = listOf(
                RandomPickSource.WantToRead,
                RandomPickSource.Owned,
                RandomPickSource.UserList(listId = 5),
            ).map {
                eyebrowFor(
                    source = it,
                    lists = lists,
                )
            }

            // ----- Assert -----
            labels shouldContainExactly listOf(
                "WHAT NEXT? · WANT TO READ",
                "WHAT NEXT? · OWNED",
                "WHAT NEXT? · BEACH READS",
            )
        }
    }

    @Nested
    inner class RandomPickWidgetModels {
        @Test
        fun `signed out shows the signed out content`() = runTest {
            // ----- Arrange -----
            val flow = models(
                isSignedIn = false,
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 1,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
            )

            // ----- Act -----
            flow.test {
                // ----- Assert -----
                awaitItem().content shouldBe RandomPickWidgetUiModel.Content.SignedOut
                awaitComplete()
            }
        }

        @Test
        fun `an unavailable source shows the source unavailable content`() = runTest {
            // ----- Arrange -----
            val flow = models(resolution = Result.success(RandomPickResolution.SourceUnavailable))

            // ----- Act -----
            flow.test {
                // ----- Assert -----
                awaitItem().content shouldBe RandomPickWidgetUiModel.Content.SourceUnavailable
                awaitComplete()
            }
        }

        @Test
        fun `an empty pool shows the empty pool content with the source eyebrow`() = runTest {
            // ----- Arrange -----
            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = null,
                        source = RandomPickSource.Owned,
                    ),
                ),
            )

            // ----- Act -----
            flow.test {
                // ----- Assert -----
                val content = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.EmptyPool>()

                content.eyebrow shouldBe "WHAT NEXT? · OWNED"
                awaitComplete()
            }

            requestedBookIds shouldContainExactly emptyList()
        }

        @Test
        fun `a pick from a list shows the list edition's title and author`() = runTest {
            // ----- Arrange -----
            val listPick = RandomPickBook(
                book = realBook(),
                listEdition = edition(
                    title = "Edition title",
                    authorName = "Edition author",
                ),
            )

            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = listPick.book.id,
                        source = RandomPickSource.Owned,
                    ),
                ),
                observePick = { flowOf(listPick) },
            )

            // ----- Act -----
            flow.test {
                // ----- Assert -----
                val content = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                content.title shouldBe "Edition title"
                content.author shouldBe "Edition author"
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `a failed resolve emits nothing`() = runTest {
            // ----- Arrange -----
            val flow = models(resolution = Result.failure(IllegalStateException("boom")))

            // ----- Act & Assert -----
            flow.test {
                awaitComplete()
            }
        }

        @Test
        fun `a picked book that is no longer stored shows the empty pool content`() = runTest {
            // ----- Arrange -----
            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 3,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
                observePick = { flowOf(null) },
            )

            // ----- Act -----
            flow.test {
                // ----- Assert -----
                awaitItem().content.shouldBeInstanceOf<RandomPickWidgetUiModel.Content.EmptyPool>()
                awaitComplete()
            }
        }

        @Test
        fun `a change to the picked book shows it again`() = runTest {
            // ----- Arrange -----
            val picked = MutableStateFlow<RandomPickBook?>(pick(3))

            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 3,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
                observePick = { picked },
            )

            // ----- Act -----
            val titles = mutableListOf<String>()

            flow.test {
                titles += awaitItem().content.shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>().title

                picked.value = RandomPickBook(
                    book = book(3).copy(bookTitle = "Retitled"),
                    listEdition = null,
                )

                titles += awaitItem().content.shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>().title
                cancelAndIgnoreRemainingEvents()
            }

            // ----- Assert -----
            titles shouldContainExactly listOf("Title 3", "Retitled")
        }

        @Test
        fun `images that resolve at once skip the pending step`() = runTest {
            // ----- Arrange -----
            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 3,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
                coverBitmap = { bitmap },
                artwork = { artwork },
            )

            // ----- Act -----
            flow.test {
                // ----- Assert -----
                val content = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                content.bookId shouldBe 3
                content.title shouldBe "Title 3"
                content.author shouldBe "Author 3"
                content.eyebrow shouldBe "WHAT NEXT? · WANT TO READ"
                content.cover shouldBe RandomPickWidgetUiModel.Cover.Loaded(bitmap = bitmap)
                content.artwork shouldBe artwork
                awaitComplete()
            }

            requestedBookIds shouldContainExactly listOf(3)
        }

        @Test
        fun `slow images emit the text first with a pending cover then the finished model`() = runTest {
            // ----- Arrange -----
            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 3,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
                coverBitmap = {
                    delay(1.seconds)
                    bitmap
                },
                artwork = { artwork },
            )

            // ----- Act -----
            flow.test {
                // ----- Assert -----
                val first = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                first.title shouldBe "Title 3"
                first.cover shouldBe RandomPickWidgetUiModel.Cover.Pending
                first.artwork.shouldBeNull()

                val second = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                second.cover shouldBe RandomPickWidgetUiModel.Cover.Loaded(bitmap = bitmap)
                second.artwork shouldBe artwork
                awaitComplete()
            }
        }

        @Test
        fun `the text stage has its images pending and the stage after a book without a cover does not`() = runTest {
            // ----- Arrange -----
            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 3,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
                coverBitmap = {
                    delay(1.seconds)
                    null
                },
                artwork = { null },
            )

            // ----- Act -----
            flow.test {
                // ----- Assert -----
                val first = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                first.imagesPending shouldBe true

                val second = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                second.cover shouldBe RandomPickWidgetUiModel.Cover.Missing
                second.imagesPending shouldBe false
                awaitComplete()
            }
        }

        @Test
        fun `a book without a cover file shows the missing cover`() = runTest {
            // ----- Arrange -----
            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 3,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
            )

            // ----- Act -----
            flow.test {
                // ----- Assert -----
                val content = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                content.cover shouldBe RandomPickWidgetUiModel.Cover.Missing
                awaitComplete()
            }
        }

        @Test
        fun `a new cover height produces the cover again at that height and emits it`() = runTest {
            // ----- Arrange -----
            val heights = MutableStateFlow(200)

            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 3,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
                coverHeightDp = heights,
                coverBitmap = { bitmap },
            )

            flow.test {
                awaitItem()

                // ----- Act -----
                heights.value = 320

                val content = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                // ----- Assert -----
                content.cover shouldBe RandomPickWidgetUiModel.Cover.Loaded(bitmap = bitmap)
                requestedHeights shouldContainExactly listOf(200, 320)
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `a height change does not emit the pending cover again`() = runTest {
            // ----- Arrange -----
            val heights = MutableStateFlow(200)

            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 3,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
                coverHeightDp = heights,
                coverBitmap = {
                    delay(1.seconds)
                    bitmap
                },
            )

            flow.test {
                awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()
                    .cover shouldBe RandomPickWidgetUiModel.Cover.Pending

                awaitItem()

                // ----- Act -----
                heights.value = 320

                val content = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                // ----- Assert -----
                content.cover shouldBe RandomPickWidgetUiModel.Cover.Loaded(bitmap = bitmap)
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `a cover height that never arrives still shows the book with a pending cover`() = runTest {
            // ----- Arrange -----
            val flow = models(
                resolution = Result.success(
                    RandomPickResolution.Resolved(
                        bookId = 3,
                        source = RandomPickSource.WantToRead,
                    ),
                ),
                coverHeightDp = flow { awaitCancellation() },
            )

            // ----- Act -----
            flow.test {
                val content = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                // ----- Assert -----
                content.cover shouldBe RandomPickWidgetUiModel.Cover.Pending
                requestedHeights.shouldBeEmpty()
                cancelAndIgnoreRemainingEvents()
            }
        }
    }

    @Nested
    inner class SettingsChanges {
        private fun changeTo(source: RandomPickSource) = RandomPickSettingsChange(
            appWidgetId = 1,
            settings = RandomPickSettings(source = source),
        )

        private fun resolved(source: RandomPickSource) = Result.success(
            RandomPickResolution.Resolved(
                bookId = 3,
                source = source,
            ),
        )

        @Test
        fun `a settings change shows the new eyebrow as switching before the resolved content`() = runTest {
            // ----- Arrange -----
            val settingsChanges = MutableSharedFlow<RandomPickSettingsChange>(replay = 1)
            settingsChanges.tryEmit(changeTo(RandomPickSource.Owned))

            val flow = models(
                resolution = resolved(RandomPickSource.Owned),
                settingsChanges = settingsChanges,
            )

            // ----- Act & Assert -----
            flow.test {
                awaitItem().content shouldBe
                    RandomPickWidgetUiModel.Content.Switching(eyebrow = "WHAT NEXT? · OWNED")

                val picked = awaitItem().content
                    .shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()

                picked.eyebrow shouldBe "WHAT NEXT? · OWNED"
                cancelAndIgnoreRemainingEvents()
            }
        }

        @Test
        fun `a shuffle after a settings change does not show switching again`() = runTest {
            // ----- Arrange -----
            val settingsChanges = MutableSharedFlow<RandomPickSettingsChange>(replay = 1)
            settingsChanges.tryEmit(changeTo(RandomPickSource.Owned))
            val shuffles = MutableSharedFlow<Unit>(replay = 1)
            shuffles.tryEmit(Unit)

            val flow = models(
                resolution = resolved(RandomPickSource.Owned),
                changes = shuffles,
                settingsChanges = settingsChanges,
            )

            // ----- Act -----
            val contents = mutableListOf<RandomPickWidgetUiModel.Content>()

            flow.test {
                contents += awaitItem().content
                contents += awaitItem().content
                shuffles.emit(Unit)
                contents += awaitItem().content
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }

            // ----- Assert -----
            contents.map { it::class } shouldContainExactly listOf(
                RandomPickWidgetUiModel.Content.Switching::class,
                RandomPickWidgetUiModel.Content.Picked::class,
                RandomPickWidgetUiModel.Content.Picked::class,
            )
        }

        @Test
        fun `a data refresh after a settings change does not show switching again`() = runTest {
            // ----- Arrange -----
            val settingsChanges = MutableSharedFlow<RandomPickSettingsChange>(replay = 1)
            settingsChanges.tryEmit(changeTo(RandomPickSource.Owned))
            val candidates = MutableStateFlow(noCandidates)

            val flow = models(
                resolution = resolved(RandomPickSource.Owned),
                candidates = candidates,
                settingsChanges = settingsChanges,
            )

            // ----- Act -----
            val contents = mutableListOf<RandomPickWidgetUiModel.Content>()

            flow.test {
                contents += awaitItem().content
                contents += awaitItem().content

                candidates.value = noCandidates.copy(
                    wantToRead = PoolSummary(
                        size = 1,
                        idSum = 9,
                    ),
                )

                contents += awaitItem().content
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }

            // ----- Assert -----
            contents.map { it::class } shouldContainExactly listOf(
                RandomPickWidgetUiModel.Content.Switching::class,
                RandomPickWidgetUiModel.Content.Picked::class,
                RandomPickWidgetUiModel.Content.Picked::class,
            )
        }

        @Test
        fun `a second settings change shows switching again with its own eyebrow`() = runTest {
            // ----- Arrange -----
            val settingsChanges = MutableSharedFlow<RandomPickSettingsChange>(replay = 1)
            settingsChanges.tryEmit(changeTo(RandomPickSource.Owned))
            val shuffles = MutableSharedFlow<Unit>(replay = 1)
            shuffles.tryEmit(Unit)

            val flow = models(
                resolution = resolved(RandomPickSource.WantToRead),
                changes = shuffles,
                settingsChanges = settingsChanges,
            )

            // ----- Act -----
            val contents = mutableListOf<RandomPickWidgetUiModel.Content>()

            flow.test {
                contents += awaitItem().content
                contents += awaitItem().content
                settingsChanges.emit(changeTo(RandomPickSource.WantToRead))
                shuffles.emit(Unit)
                contents += awaitItem().content
                contents += awaitItem().content
                cancelAndIgnoreRemainingEvents()
            }

            // ----- Assert -----
            contents[2] shouldBe RandomPickWidgetUiModel.Content.Switching(eyebrow = "WHAT NEXT? · WANT TO READ")
            contents[3].shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()
        }

        @Test
        fun `a settings change while signed out shows no switching`() = runTest {
            // ----- Arrange -----
            val settingsChanges = MutableSharedFlow<RandomPickSettingsChange>(replay = 1)
            settingsChanges.tryEmit(changeTo(RandomPickSource.Owned))

            val flow = models(
                isSignedIn = false,
                resolution = resolved(RandomPickSource.Owned),
                settingsChanges = settingsChanges,
            )

            // ----- Act & Assert -----
            flow.test {
                awaitItem().content shouldBe RandomPickWidgetUiModel.Content.SignedOut
                cancelAndIgnoreRemainingEvents()
            }
        }

        private fun failingAfter(
            successes: Int,
            source: RandomPickSource,
        ): suspend (RandomPickCandidates) -> Result<RandomPickResolution> {
            var calls = 0

            return {
                calls++

                if (calls <= successes) {
                    resolved(source)
                } else {
                    Result.failure(IllegalStateException("resolve failed"))
                }
            }
        }

        @Test
        fun `a failed resolve after switching restores the previous model`() = runTest {
            // ----- Arrange -----
            val settingsChanges = MutableSharedFlow<RandomPickSettingsChange>()

            val flow = randomPickWidgetModels(
                isSignedIn = flowOf(true),
                themeConfiguration = flowOf(ThemeConfiguration()),
                candidates = flowOf(noCandidates),
                changes = flowOf(Unit),
                settingsChanges = settingsChanges,
                resolve = failingAfter(
                    successes = 1,
                    source = RandomPickSource.WantToRead,
                ),
                observePick = { _, bookId, _ -> flowOf(pick(bookId)) },
                coverBitmap = { _, _ -> null },
                coverHeightDp = flowOf(200),
                artwork = { null },
            )

            // ----- Act -----
            val contents = mutableListOf<RandomPickWidgetUiModel.Content>()

            flow.test {
                contents += awaitItem().content
                settingsChanges.emit(changeTo(RandomPickSource.Owned))
                contents += awaitItem().content
                contents += awaitItem().content
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }

            // ----- Assert -----
            contents[0].shouldBeInstanceOf<RandomPickWidgetUiModel.Content.Picked>()
            contents[1] shouldBe RandomPickWidgetUiModel.Content.Switching(eyebrow = "WHAT NEXT? · OWNED")
            contents[2] shouldBe contents[0]
        }

        @Test
        fun `a failed resolve after switching with no previous model shows loading`() = runTest {
            // ----- Arrange -----
            val settingsChanges = MutableSharedFlow<RandomPickSettingsChange>(replay = 1)
            settingsChanges.tryEmit(changeTo(RandomPickSource.Owned))

            val flow = models(
                resolution = Result.failure(IllegalStateException("resolve failed")),
                settingsChanges = settingsChanges,
            )

            // ----- Act -----
            val contents = mutableListOf<RandomPickWidgetUiModel.Content>()

            flow.test {
                contents += awaitItem().content
                contents += awaitItem().content
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }

            // ----- Assert -----
            contents shouldContainExactly listOf(
                RandomPickWidgetUiModel.Content.Switching(eyebrow = "WHAT NEXT? · OWNED"),
                RandomPickWidgetUiModel.Content.Loading,
            )
        }
    }
}

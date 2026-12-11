package nl.rhaydus.softcover.core.corpus.data.repository

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.corpus.data.datasource.RecommendersLocalDataSource
import nl.rhaydus.softcover.core.corpus.domain.exception.RecommenderNameTakenException
import nl.rhaydus.softcover.core.database.model.BookRecommendationEntity
import nl.rhaydus.softcover.core.database.model.NewRecommenderLink
import nl.rhaydus.softcover.core.database.model.RecommenderCountRow
import nl.rhaydus.softcover.core.database.model.RecommenderEntity
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.PickedPerson
import nl.rhaydus.softcover.core.domain.model.RecommendationPick
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendersRepositoryImplTest {
    private class FakeDataSource : RecommendersLocalDataSource {
        var savedBookId: Int? = null
        var savedExisting: List<BookRecommendationEntity> = emptyList()
        var savedNewPeople: List<NewRecommenderLink> = emptyList()
        var savedUnlinkedPeople: List<RecommenderEntity> = emptyList()
        var updated: RecommenderEntity? = null
        var inserted: RecommenderEntity? = null
        var storedPeople: List<RecommenderEntity> = emptyList()

        override fun observeAll(): Flow<List<RecommenderEntity>> = emptyFlow()

        override fun observe(id: Long): Flow<RecommenderEntity?> = emptyFlow()

        override fun observeAllBookRecommendations(): Flow<List<BookRecommendationEntity>> = emptyFlow()

        override fun observeLibraryRecommendationCounts(): Flow<List<RecommenderCountRow>> = emptyFlow()

        override fun observeForBook(bookId: Int): Flow<List<BookRecommendationEntity>> = emptyFlow()

        override fun observeForRecommender(recommenderId: Long): Flow<List<BookRecommendationEntity>> = emptyFlow()

        override suspend fun saveForBook(
            bookId: Int,
            existing: List<BookRecommendationEntity>,
            newPeople: List<NewRecommenderLink>,
            unlinkedPeople: List<RecommenderEntity>,
        ) {
            savedBookId = bookId
            savedExisting = existing
            savedNewPeople = newPeople
            savedUnlinkedPeople = unlinkedPeople
        }

        override suspend fun insert(entity: RecommenderEntity) {
            inserted = entity
        }

        override suspend fun update(entity: RecommenderEntity) {
            updated = entity
        }

        override suspend fun isNameTaken(
            name: String,
            excludedId: Long,
        ): Boolean = storedPeople.any {
            it.id != excludedId && it.nameKey == recommenderNameKey(name)
        }

        override suspend fun delete(id: Long) = Unit
    }

    private lateinit var dataSource: FakeDataSource
    private lateinit var repository: RecommendersRepositoryImpl

    @BeforeEach
    fun setUp() {
        dataSource = FakeDataSource()
        repository = RecommendersRepositoryImpl(localDataSource = dataSource)
    }

    @Nested
    inner class SaveForBook {
        @Test
        fun `picks are split into existing links and new people`() = runTest {
            // ----- Arrange -----
            val picks = listOf(
                RecommendationPick(
                    person = PickedPerson.Existing(id = 4L),
                    note = "for the winter",
                ),
                RecommendationPick(
                    person = PickedPerson.New(
                        person = NewRecommender(
                            name = "Grace",
                            note = "colleague",
                        ),
                    ),
                    note = "a must",
                ),
            )

            // ----- Act -----
            repository.saveForBook(
                bookId = 9,
                picks = picks,
                unpickedPeople = emptyList(),
            )

            // ----- Assert -----
            dataSource.savedBookId shouldBe 9

            dataSource.savedExisting shouldBe listOf(
                BookRecommendationEntity(
                    bookId = 9,
                    recommenderId = 4L,
                    note = "for the winter",
                ),
            )

            dataSource.savedNewPeople shouldBe listOf(
                NewRecommenderLink(
                    recommender = RecommenderEntity(
                        name = "Grace",
                        nameKey = "grace",
                        note = "colleague",
                    ),
                    note = "a must",
                ),
            )
        }

        @Test
        fun `duplicate existing ids collapse to the first pick`() = runTest {
            // ----- Arrange -----
            val picks = listOf(
                RecommendationPick(
                    person = PickedPerson.Existing(id = 4L),
                    note = "first",
                ),
                RecommendationPick(
                    person = PickedPerson.Existing(id = 7L),
                    note = null,
                ),
                RecommendationPick(
                    person = PickedPerson.Existing(id = 4L),
                    note = "second",
                ),
            )

            // ----- Act -----
            repository.saveForBook(
                bookId = 1,
                picks = picks,
                unpickedPeople = emptyList(),
            )

            // ----- Assert -----
            dataSource.savedExisting.map { it.recommenderId to it.note } shouldBe listOf(4L to "first", 7L to null)
        }

        @Test
        fun `names and notes are trimmed and blank notes become null`() = runTest {
            // ----- Arrange -----
            val picks = listOf(
                RecommendationPick(
                    person = PickedPerson.Existing(id = 2L),
                    note = "   ",
                ),
                RecommendationPick(
                    person = PickedPerson.New(
                        person = NewRecommender(
                            name = "  Grace \n",
                            note = " ",
                        ),
                    ),
                    note = "  keep  ",
                ),
            )

            // ----- Act -----
            repository.saveForBook(
                bookId = 1,
                picks = picks,
                unpickedPeople = emptyList(),
            )

            // ----- Assert -----
            dataSource.savedExisting.single().note shouldBe null

            dataSource.savedNewPeople shouldBe listOf(
                NewRecommenderLink(
                    recommender = RecommenderEntity(
                        name = "Grace",
                        nameKey = "grace",
                        note = null,
                    ),
                    note = "keep",
                ),
            )
        }

        @Test
        fun `a blank new name is rejected before anything is saved`() = runTest {
            // ----- Arrange -----
            val picks = listOf(
                RecommendationPick(
                    person = PickedPerson.Existing(id = 2L),
                    note = null,
                ),
                RecommendationPick(
                    person = PickedPerson.New(
                        person = NewRecommender(
                            name = "  ",
                            note = null,
                        ),
                    ),
                    note = null,
                ),
            )

            // ----- Act & Assert -----
            shouldThrow<IllegalArgumentException> {
                repository.saveForBook(
                    bookId = 1,
                    picks = picks,
                    unpickedPeople = emptyList(),
                )
            }

            dataSource.savedBookId shouldBe null
        }

        @Test
        fun `unpicked people are trimmed and blank notes become null`() = runTest {
            // ----- Arrange -----
            val unpicked = listOf(
                NewRecommender(
                    name = "  Alex \n",
                    note = " ",
                ),
                NewRecommender(
                    name = "Sam",
                    note = "  friend ",
                ),
            )

            // ----- Act -----
            repository.saveForBook(
                bookId = 1,
                picks = emptyList(),
                unpickedPeople = unpicked,
            )

            // ----- Assert -----
            dataSource.savedUnlinkedPeople shouldBe listOf(
                RecommenderEntity(
                    name = "Alex",
                    nameKey = "alex",
                    note = null,
                ),
                RecommenderEntity(
                    name = "Sam",
                    nameKey = "sam",
                    note = "friend",
                ),
            )
        }

        @Test
        fun `a new linked person whose name is taken is rejected and nothing is saved`() = runTest {
            // ----- Arrange -----
            dataSource.storedPeople = listOf(
                RecommenderEntity(
                    id = 1L,
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            val picks = listOf(
                RecommendationPick(
                    person = PickedPerson.New(
                        person = NewRecommender(
                            name = " SAM ",
                            note = null,
                        ),
                    ),
                    note = null,
                ),
            )

            // ----- Act & Assert -----
            shouldThrow<RecommenderNameTakenException> {
                repository.saveForBook(
                    bookId = 1,
                    picks = picks,
                    unpickedPeople = emptyList(),
                )
            }

            dataSource.savedBookId shouldBe null
        }

        @Test
        fun `an unpicked person whose name is taken is rejected and nothing is saved`() = runTest {
            // ----- Arrange -----
            dataSource.storedPeople = listOf(
                RecommenderEntity(
                    id = 1L,
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            val unpicked = listOf(
                NewRecommender(
                    name = "Alex",
                    note = null,
                ),
                NewRecommender(
                    name = "sam",
                    note = null,
                ),
            )

            // ----- Act & Assert -----
            shouldThrow<RecommenderNameTakenException> {
                repository.saveForBook(
                    bookId = 1,
                    picks = emptyList(),
                    unpickedPeople = unpicked,
                )
            }

            dataSource.savedBookId shouldBe null
        }

        @Test
        fun `two new names that clash in different case are rejected and nothing is saved`() = runTest {
            // ----- Arrange -----
            val picks = listOf(
                RecommendationPick(
                    person = PickedPerson.New(
                        person = NewRecommender(
                            name = "Sam",
                            note = null,
                        ),
                    ),
                    note = null,
                ),
            )

            val unpicked = listOf(
                NewRecommender(
                    name = " sam ",
                    note = null,
                ),
            )

            // ----- Act & Assert -----
            shouldThrow<RecommenderNameTakenException> {
                repository.saveForBook(
                    bookId = 1,
                    picks = picks,
                    unpickedPeople = unpicked,
                )
            }

            dataSource.savedBookId shouldBe null
        }
    }

    @Nested
    inner class Update {
        @Test
        fun `the stored recommender is cleaned`() = runTest {
            // ----- Arrange -----
            val recommender = Recommender(
                id = 3L,
                name = " Grace ",
                note = "  ",
            )

            // ----- Act -----
            repository.update(recommender = recommender)

            // ----- Assert -----
            dataSource.updated shouldBe RecommenderEntity(
                id = 3L,
                name = "Grace",
                nameKey = "grace",
                note = null,
            )
        }

        @Test
        fun `a blank name is rejected and nothing is stored`() = runTest {
            // ----- Arrange -----
            val recommender = Recommender(
                id = 3L,
                name = " ",
                note = null,
            )

            // ----- Act & Assert -----
            shouldThrow<IllegalArgumentException> { repository.update(recommender = recommender) }
            dataSource.updated shouldBe null
        }

        @Test
        fun `a name another person holds is rejected and nothing is stored`() = runTest {
            // ----- Arrange -----
            dataSource.storedPeople = listOf(
                RecommenderEntity(
                    id = 3L,
                    name = "Grace",
                    nameKey = "grace",
                    note = null,
                ),
                RecommenderEntity(
                    id = 4L,
                    name = "Sam",
                    nameKey = "sam",
                    note = null,
                ),
            )

            val recommender = Recommender(
                id = 3L,
                name = "sam",
                note = null,
            )

            // ----- Act & Assert -----
            shouldThrow<RecommenderNameTakenException> { repository.update(recommender = recommender) }
            dataSource.updated shouldBe null
        }

        @Test
        fun `keeping the person's own name in a different case succeeds`() = runTest {
            // ----- Arrange -----
            dataSource.storedPeople = listOf(
                RecommenderEntity(
                    id = 3L,
                    name = "grace",
                    nameKey = "grace",
                    note = null,
                ),
            )

            val recommender = Recommender(
                id = 3L,
                name = "Grace",
                note = null,
            )

            // ----- Act -----
            repository.update(recommender = recommender)

            // ----- Assert -----
            dataSource.updated shouldBe RecommenderEntity(
                id = 3L,
                name = "Grace",
                nameKey = "grace",
                note = null,
            )
        }
    }

    @Nested
    inner class Create {
        @Test
        fun `the name and note are trimmed and a blank note becomes null`() = runTest {
            // ----- Arrange -----
            val person = NewRecommender(
                name = "  Grace ",
                note = "   ",
            )

            // ----- Act -----
            repository.create(person = person)

            // ----- Assert -----
            dataSource.inserted shouldBe RecommenderEntity(
                name = "Grace",
                nameKey = "grace",
                note = null,
            )
        }

        @Test
        fun `a blank name is rejected and nothing is stored`() = runTest {
            // ----- Arrange -----
            val person = NewRecommender(
                name = " ",
                note = null,
            )

            // ----- Act & Assert -----
            shouldThrow<IllegalArgumentException> { repository.create(person = person) }
            dataSource.inserted shouldBe null
        }

        @Test
        fun `a taken name is rejected and nothing is stored`() = runTest {
            // ----- Arrange -----
            dataSource.storedPeople = listOf(
                RecommenderEntity(
                    id = 1L,
                    name = "Grace",
                    nameKey = "grace",
                    note = null,
                ),
            )

            val person = NewRecommender(
                name = " GRACE ",
                note = null,
            )

            // ----- Act & Assert -----
            shouldThrow<RecommenderNameTakenException> { repository.create(person = person) }
            dataSource.inserted shouldBe null
        }
    }
}

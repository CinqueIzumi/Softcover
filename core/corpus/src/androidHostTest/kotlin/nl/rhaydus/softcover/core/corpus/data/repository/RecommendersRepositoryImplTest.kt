package nl.rhaydus.softcover.core.corpus.data.repository

import app.cash.turbine.test
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import nl.rhaydus.softcover.core.corpus.data.datasource.RecommendersLocalDataSource
import nl.rhaydus.softcover.core.corpus.domain.exception.RecommenderNameTakenException
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookRecommendationEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateNewRecommenderLink
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateRecommenderEntity
import nl.rhaydus.softcover.core.domain.exception.NoUserIdFoundException
import nl.rhaydus.softcover.core.domain.model.NewRecommender
import nl.rhaydus.softcover.core.domain.model.PickedPerson
import nl.rhaydus.softcover.core.domain.model.RecommendationPick
import nl.rhaydus.softcover.core.domain.model.Recommender
import nl.rhaydus.softcover.core.domain.model.recommenderNameKey
import nl.rhaydus.softcover.core.identity.domain.repository.UserIdentityRepository
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class RecommendersRepositoryImplTest {
    private class FakeDataSource : RecommendersLocalDataSource {
        var savedUserId: Int? = null
        var savedBookId: Int? = null
        var savedExisting: List<PrivateBookRecommendationEntity> = emptyList()
        var savedNewPeople: List<PrivateNewRecommenderLink> = emptyList()
        var savedUnlinkedPeople: List<PrivateRecommenderEntity> = emptyList()
        var updated: PrivateRecommenderEntity? = null
        var inserted: PrivateRecommenderEntity? = null
        var storedPeople: List<PrivateRecommenderEntity> = emptyList()
        val countsByUser = mutableMapOf<Int, Map<Long, Int>>()

        override fun observeAll(userId: Int): Flow<List<PrivateRecommenderEntity>> = emptyFlow()

        override fun observe(
            userId: Int,
            id: Long,
        ): Flow<PrivateRecommenderEntity?> = emptyFlow()

        override fun observeAllBookRecommendations(userId: Int): Flow<List<PrivateBookRecommendationEntity>> =
            emptyFlow()

        override fun observeLibraryRecommendationCounts(userId: Int): Flow<Map<Long, Int>> =
            MutableStateFlow(countsByUser[userId].orEmpty())

        override fun observeForBook(
            userId: Int,
            bookId: Int,
        ): Flow<List<PrivateBookRecommendationEntity>> = emptyFlow()

        override fun observeForRecommender(
            userId: Int,
            recommenderId: Long,
        ): Flow<List<PrivateBookRecommendationEntity>> = emptyFlow()

        override suspend fun saveForBook(
            userId: Int,
            bookId: Int,
            existing: List<PrivateBookRecommendationEntity>,
            newPeople: List<PrivateNewRecommenderLink>,
            unlinkedPeople: List<PrivateRecommenderEntity>,
        ) {
            savedUserId = userId
            savedBookId = bookId
            savedExisting = existing
            savedNewPeople = newPeople
            savedUnlinkedPeople = unlinkedPeople
        }

        override suspend fun insert(entity: PrivateRecommenderEntity) {
            inserted = entity
        }

        override suspend fun update(entity: PrivateRecommenderEntity) {
            updated = entity
        }

        override suspend fun isNameTaken(
            userId: Int,
            name: String,
            excludedId: Long,
        ): Boolean = storedPeople.any {
            it.userId == userId && it.id != excludedId && it.nameKey == recommenderNameKey(name)
        }

        override suspend fun delete(
            userId: Int,
            id: Long,
        ) = Unit
    }

    private lateinit var activeUserId: MutableStateFlow<Int?>
    private lateinit var userIdentityRepository: UserIdentityRepository
    private lateinit var dataSource: FakeDataSource
    private lateinit var repository: RecommendersRepositoryImpl

    @BeforeEach
    fun setUp() {
        activeUserId = MutableStateFlow(1)
        userIdentityRepository = mockk()

        every {
            userIdentityRepository.observeActiveUserId()
        } returns activeUserId

        coEvery {
            userIdentityRepository.requireActiveUserId()
        } answers { activeUserId.value ?: throw NoUserIdFoundException() }

        dataSource = FakeDataSource()

        repository = RecommendersRepositoryImpl(
            localDataSource = dataSource,
            userIdentityRepository = userIdentityRepository,
        )
    }

    @Nested
    inner class ObserveLibraryRecommendationCounts {
        @Test
        fun `emits counts for the active user and emptyMap when signed out`() = runTest {
            // ----- Arrange -----
            dataSource.countsByUser[1] = mapOf(10L to 2)
            dataSource.countsByUser[2] = mapOf(20L to 5)

            // ----- Act & Assert -----
            repository.observeLibraryRecommendationCounts().test {
                awaitItem() shouldBe mapOf(10L to 2)

                activeUserId.value = null
                awaitItem() shouldBe emptyMap()

                activeUserId.value = 2
                awaitItem() shouldBe mapOf(20L to 5)
            }
        }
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
            dataSource.savedUserId shouldBe 1
            dataSource.savedBookId shouldBe 9

            dataSource.savedExisting shouldBe listOf(
                PrivateBookRecommendationEntity(
                    userId = 1,
                    bookId = 9,
                    recommenderId = 4L,
                    note = "for the winter",
                ),
            )

            dataSource.savedNewPeople shouldBe listOf(
                PrivateNewRecommenderLink(
                    recommender = PrivateRecommenderEntity(
                        userId = 1,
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
                PrivateNewRecommenderLink(
                    recommender = PrivateRecommenderEntity(
                        userId = 1,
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
                PrivateRecommenderEntity(
                    userId = 1,
                    name = "Alex",
                    nameKey = "alex",
                    note = null,
                ),
                PrivateRecommenderEntity(
                    userId = 1,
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
                PrivateRecommenderEntity(
                    id = 1L,
                    userId = 1,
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
                PrivateRecommenderEntity(
                    id = 1L,
                    userId = 1,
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

        @Test
        fun `throws NoUserIdFoundException when signed out`() = runTest {
            // ----- Arrange -----
            activeUserId.value = null

            // ----- Act & Assert -----
            shouldThrow<NoUserIdFoundException> {
                repository.saveForBook(
                    bookId = 1,
                    picks = emptyList(),
                    unpickedPeople = emptyList(),
                )
            }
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
            dataSource.updated shouldBe PrivateRecommenderEntity(
                id = 3L,
                userId = 1,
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
                PrivateRecommenderEntity(
                    id = 3L,
                    userId = 1,
                    name = "Grace",
                    nameKey = "grace",
                    note = null,
                ),
                PrivateRecommenderEntity(
                    id = 4L,
                    userId = 1,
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
                PrivateRecommenderEntity(
                    id = 3L,
                    userId = 1,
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
            dataSource.updated shouldBe PrivateRecommenderEntity(
                id = 3L,
                userId = 1,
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
            dataSource.inserted shouldBe PrivateRecommenderEntity(
                userId = 1,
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
                PrivateRecommenderEntity(
                    id = 1L,
                    userId = 1,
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

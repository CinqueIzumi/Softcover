package nl.rhaydus.softcover.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import nl.rhaydus.softcover.core.database.dao.BookCopyDao
import nl.rhaydus.softcover.core.database.dao.BookDao
import nl.rhaydus.softcover.core.database.dao.BookDeadlineDao
import nl.rhaydus.softcover.core.database.dao.BookMoodsDao
import nl.rhaydus.softcover.core.database.dao.BookTraitsDao
import nl.rhaydus.softcover.core.database.dao.BookUserTagDao
import nl.rhaydus.softcover.core.database.dao.DidNotFinishReasonsDao
import nl.rhaydus.softcover.core.database.dao.DismissedContinueSeriesDao
import nl.rhaydus.softcover.core.database.dao.HiddenRecommendationDao
import nl.rhaydus.softcover.core.database.dao.MoodMomentsDao
import nl.rhaydus.softcover.core.database.dao.PendingListWriteDao
import nl.rhaydus.softcover.core.database.dao.PendingQuoteWriteDao
import nl.rhaydus.softcover.core.database.dao.PendingUserBookWriteDao
import nl.rhaydus.softcover.core.database.dao.ProgressHistoryDao
import nl.rhaydus.softcover.core.database.dao.PublishedDocumentDao
import nl.rhaydus.softcover.core.database.dao.QuoteDao
import nl.rhaydus.softcover.core.database.dao.ReadingSessionDao
import nl.rhaydus.softcover.core.database.dao.RecommendersDao
import nl.rhaydus.softcover.core.database.dao.UserTagVocabularyDao
import nl.rhaydus.softcover.core.database.migration.SoftcoverMigrations
import nl.rhaydus.softcover.core.database.model.AuthorEntity
import nl.rhaydus.softcover.core.database.model.BookAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.BookCopyEntity
import nl.rhaydus.softcover.core.database.model.BookDeadlineEntity
import nl.rhaydus.softcover.core.database.model.BookEditionEntity
import nl.rhaydus.softcover.core.database.model.BookEditionView
import nl.rhaydus.softcover.core.database.model.BookEntity
import nl.rhaydus.softcover.core.database.model.BookListEntity
import nl.rhaydus.softcover.core.database.model.BookMoodEntity
import nl.rhaydus.softcover.core.database.model.BookRecommendationEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesEntity
import nl.rhaydus.softcover.core.database.model.BookSeriesMembershipEntity
import nl.rhaydus.softcover.core.database.model.BookTagCrossRef
import nl.rhaydus.softcover.core.database.model.BookTraitsEntity
import nl.rhaydus.softcover.core.database.model.BookUserTagEntity
import nl.rhaydus.softcover.core.database.model.DidNotFinishReasonsEntity
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesBookEntity
import nl.rhaydus.softcover.core.database.model.DismissedContinueSeriesEntity
import nl.rhaydus.softcover.core.database.model.EditionAuthorCrossRef
import nl.rhaydus.softcover.core.database.model.HiddenRecommendationEntity
import nl.rhaydus.softcover.core.database.model.JournalSyncStateEntity
import nl.rhaydus.softcover.core.database.model.ListBookEntity
import nl.rhaydus.softcover.core.database.model.MoodMomentEntity
import nl.rhaydus.softcover.core.database.model.PendingListWriteEntity
import nl.rhaydus.softcover.core.database.model.PendingQuoteWriteEntity
import nl.rhaydus.softcover.core.database.model.PendingUserBookWriteEntity
import nl.rhaydus.softcover.core.database.model.ProgressHistoryEntity
import nl.rhaydus.softcover.core.database.model.PublishedDocumentEntity
import nl.rhaydus.softcover.core.database.model.QuoteEntity
import nl.rhaydus.softcover.core.database.model.RankedBookEntity
import nl.rhaydus.softcover.core.database.model.RankedListMetaEntity
import nl.rhaydus.softcover.core.database.model.ReadingJournalEntity
import nl.rhaydus.softcover.core.database.model.ReadingSessionEntity
import nl.rhaydus.softcover.core.database.model.RecommenderEntity
import nl.rhaydus.softcover.core.database.model.ShelfManualOrderEntity
import nl.rhaydus.softcover.core.database.model.SystemVibeEntity
import nl.rhaydus.softcover.core.database.model.TagEntity
import nl.rhaydus.softcover.core.database.model.UserBookEntity
import nl.rhaydus.softcover.core.database.model.UserBookReadEntity
import nl.rhaydus.softcover.core.database.model.UserTagVocabularyEntity
import kotlin.coroutines.CoroutineContext

@Database(
    entities = [
        BookEntity::class,
        UserBookEntity::class,
        UserBookReadEntity::class,
        BookEditionEntity::class,
        AuthorEntity::class,
        BookAuthorCrossRef::class,
        EditionAuthorCrossRef::class,
        ReadingJournalEntity::class,
        BookListEntity::class,
        ListBookEntity::class,
        BookSeriesEntity::class,
        BookDeadlineEntity::class,
        PendingUserBookWriteEntity::class,
        PendingListWriteEntity::class,
        DismissedContinueSeriesBookEntity::class,
        DismissedContinueSeriesEntity::class,
        QuoteEntity::class,
        PendingQuoteWriteEntity::class,
        ReadingSessionEntity::class,
        TagEntity::class,
        BookTagCrossRef::class,
        BookSeriesMembershipEntity::class,
        ShelfManualOrderEntity::class,
        UserTagVocabularyEntity::class,
        BookUserTagEntity::class,
        PublishedDocumentEntity::class,
        ProgressHistoryEntity::class,
        JournalSyncStateEntity::class,
        RankedBookEntity::class,
        RankedListMetaEntity::class,
        HiddenRecommendationEntity::class,
        BookTraitsEntity::class,
        BookCopyEntity::class,
        DidNotFinishReasonsEntity::class,
        BookMoodEntity::class,
        MoodMomentEntity::class,
        RecommenderEntity::class,
        BookRecommendationEntity::class,
        SystemVibeEntity::class,
    ],
    views = [
        BookEditionView::class
    ],
    version = 79,
)
@ConstructedBy(SoftcoverDatabaseConstructor::class)
abstract class SoftcoverDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    abstract fun bookDeadlineDao(): BookDeadlineDao

    abstract fun pendingUserBookWriteDao(): PendingUserBookWriteDao

    abstract fun pendingListWriteDao(): PendingListWriteDao

    abstract fun dismissedContinueSeriesDao(): DismissedContinueSeriesDao

    abstract fun hiddenRecommendationDao(): HiddenRecommendationDao

    abstract fun bookTraitsDao(): BookTraitsDao

    abstract fun bookCopyDao(): BookCopyDao

    abstract fun didNotFinishReasonsDao(): DidNotFinishReasonsDao

    abstract fun bookMoodsDao(): BookMoodsDao

    abstract fun moodMomentsDao(): MoodMomentsDao

    abstract fun recommendersDao(): RecommendersDao

    abstract fun quoteDao(): QuoteDao

    abstract fun pendingQuoteWriteDao(): PendingQuoteWriteDao

    abstract fun readingSessionDao(): ReadingSessionDao

    abstract fun userTagVocabularyDao(): UserTagVocabularyDao

    abstract fun bookUserTagDao(): BookUserTagDao

    abstract fun publishedDocumentDao(): PublishedDocumentDao

    abstract fun progressHistoryDao(): ProgressHistoryDao

    companion object {
        internal fun build(
            builder: RoomDatabase.Builder<SoftcoverDatabase>,
            queryContext: CoroutineContext,
        ): SoftcoverDatabase =
            builder
                .addMigrations(migrations = SoftcoverMigrations.ALL.toTypedArray())
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(queryContext)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}

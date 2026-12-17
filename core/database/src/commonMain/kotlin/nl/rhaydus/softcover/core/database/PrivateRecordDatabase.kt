package nl.rhaydus.softcover.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import nl.rhaydus.softcover.core.database.privaterecord.PrivateRecordBackfillCallback
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateBookCopyDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateBookDeadlineDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateBookMoodsDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateBookTraitsDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateDidNotFinishReasonsDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateMoodMomentsDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateReadingSessionDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateRecommendersDao
import nl.rhaydus.softcover.core.database.privaterecord.dao.PrivateRecordOwnershipDao
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookCopyEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookDeadlineEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookMoodEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookRecommendationEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookTraitsEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateDidNotFinishReasonsEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateMoodMomentEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateReadingSessionEntity
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateRecommenderEntity
import kotlin.coroutines.CoroutineContext

@Database(
    entities = [
        PrivateBookTraitsEntity::class,
        PrivateBookCopyEntity::class,
        PrivateDidNotFinishReasonsEntity::class,
        PrivateBookMoodEntity::class,
        PrivateMoodMomentEntity::class,
        PrivateRecommenderEntity::class,
        PrivateBookRecommendationEntity::class,
        PrivateBookDeadlineEntity::class,
        PrivateReadingSessionEntity::class,
    ],
    version = 1,
)
@ConstructedBy(PrivateRecordDatabaseConstructor::class)
abstract class PrivateRecordDatabase : RoomDatabase() {
    abstract fun bookTraitsDao(): PrivateBookTraitsDao

    abstract fun bookCopyDao(): PrivateBookCopyDao

    abstract fun didNotFinishReasonsDao(): PrivateDidNotFinishReasonsDao

    abstract fun bookMoodsDao(): PrivateBookMoodsDao

    abstract fun moodMomentsDao(): PrivateMoodMomentsDao

    abstract fun recommendersDao(): PrivateRecommendersDao

    abstract fun bookDeadlineDao(): PrivateBookDeadlineDao

    abstract fun readingSessionDao(): PrivateReadingSessionDao

    abstract fun ownershipDao(): PrivateRecordOwnershipDao

    companion object {
        const val DATABASE_FILE_NAME: String = "private_records.db"
        const val LEGACY_UNCLAIMED_USER_ID: Int = 0

        internal fun build(
            builder: RoomDatabase.Builder<PrivateRecordDatabase>,
            queryContext: CoroutineContext,
            legacyDatabasePath: String? = null,
            legacyUserId: Int = LEGACY_UNCLAIMED_USER_ID,
        ): PrivateRecordDatabase = builder
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(queryContext)
            .apply {
                if (legacyDatabasePath != null) {
                    addCallback(
                        PrivateRecordBackfillCallback(
                            legacyDatabasePath = legacyDatabasePath,
                            legacyUserId = legacyUserId,
                        ),
                    )
                }
            }
            .build()
    }
}

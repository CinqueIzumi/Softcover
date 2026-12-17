package nl.rhaydus.softcover.core.database.privaterecord.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import nl.rhaydus.softcover.core.database.PrivateRecordDatabase

@Dao
interface PrivateRecordOwnershipDao {
    @Query(
        """
        SELECT EXISTS(SELECT 1 FROM book_traits WHERE userId = :legacyUserId)
            OR EXISTS(SELECT 1 FROM book_copies WHERE userId = :legacyUserId)
            OR EXISTS(SELECT 1 FROM did_not_finish_reasons WHERE userId = :legacyUserId)
            OR EXISTS(SELECT 1 FROM book_moods WHERE userId = :legacyUserId)
            OR EXISTS(SELECT 1 FROM mood_moments WHERE userId = :legacyUserId)
            OR EXISTS(SELECT 1 FROM recommenders WHERE userId = :legacyUserId)
            OR EXISTS(SELECT 1 FROM book_recommendations WHERE userId = :legacyUserId)
            OR EXISTS(SELECT 1 FROM book_deadlines WHERE userId = :legacyUserId)
            OR EXISTS(SELECT 1 FROM reading_sessions WHERE userId = :legacyUserId)
        """,
    )
    suspend fun hasUnclaimedLegacyRows(
        legacyUserId: Int = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID,
    ): Boolean

    @Query("UPDATE OR IGNORE recommenders SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimRecommenders(
        userId: Int,
        legacyUserId: Int,
    )

    @Query(
        """
        UPDATE OR IGNORE book_recommendations
        SET userId = :userId
        WHERE userId = :legacyUserId
        AND recommenderId IN (SELECT id FROM recommenders WHERE userId = :userId)
        """,
    )
    suspend fun claimBookRecommendations(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_recommendations WHERE userId = :legacyUserId")
    suspend fun deleteLegacyBookRecommendations(legacyUserId: Int)

    @Query("DELETE FROM recommenders WHERE userId = :legacyUserId")
    suspend fun deleteLegacyRecommenders(legacyUserId: Int)

    @Query("UPDATE OR IGNORE book_traits SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimBookTraits(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_traits WHERE userId = :legacyUserId")
    suspend fun deleteLegacyBookTraits(legacyUserId: Int)

    @Query("UPDATE OR IGNORE book_copies SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimBookCopies(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_copies WHERE userId = :legacyUserId")
    suspend fun deleteLegacyBookCopies(legacyUserId: Int)

    @Query("UPDATE OR IGNORE did_not_finish_reasons SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimDidNotFinishReasons(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM did_not_finish_reasons WHERE userId = :legacyUserId")
    suspend fun deleteLegacyDidNotFinishReasons(legacyUserId: Int)

    @Query("UPDATE OR IGNORE book_moods SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimBookMoods(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_moods WHERE userId = :legacyUserId")
    suspend fun deleteLegacyBookMoods(legacyUserId: Int)

    @Query("UPDATE OR IGNORE mood_moments SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimMoodMoments(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM mood_moments WHERE userId = :legacyUserId")
    suspend fun deleteLegacyMoodMoments(legacyUserId: Int)

    @Query("UPDATE OR IGNORE book_deadlines SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimBookDeadlines(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_deadlines WHERE userId = :legacyUserId")
    suspend fun deleteLegacyBookDeadlines(legacyUserId: Int)

    @Query("UPDATE OR IGNORE reading_sessions SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimReadingSessions(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM reading_sessions WHERE userId = :legacyUserId")
    suspend fun deleteLegacyReadingSessions(legacyUserId: Int)

    @Transaction
    suspend fun claimLegacyRows(
        userId: Int,
        legacyUserId: Int = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID,
    ) {
        require(userId > 0) { "userId must be positive, was $userId" }
        require(userId != legacyUserId) { "userId must differ from legacyUserId ($userId)" }

        claimRecommenders(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        claimBookRecommendations(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteLegacyBookRecommendations(legacyUserId = legacyUserId)
        deleteLegacyRecommenders(legacyUserId = legacyUserId)

        claimBookTraits(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteLegacyBookTraits(legacyUserId = legacyUserId)

        claimBookCopies(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteLegacyBookCopies(legacyUserId = legacyUserId)

        claimDidNotFinishReasons(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteLegacyDidNotFinishReasons(legacyUserId = legacyUserId)

        claimBookMoods(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteLegacyBookMoods(legacyUserId = legacyUserId)

        claimMoodMoments(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteLegacyMoodMoments(legacyUserId = legacyUserId)

        claimBookDeadlines(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteLegacyBookDeadlines(legacyUserId = legacyUserId)

        claimReadingSessions(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteLegacyReadingSessions(legacyUserId = legacyUserId)
    }
}

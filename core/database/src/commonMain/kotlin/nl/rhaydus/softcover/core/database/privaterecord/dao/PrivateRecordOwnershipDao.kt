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

    @Query(
        """
        UPDATE OR IGNORE book_recommendations
        SET userId = :userId,
            recommenderId = (
                SELECT claimed.id
                FROM recommenders legacy
                INNER JOIN recommenders claimed ON claimed.nameKey = legacy.nameKey
                WHERE legacy.id = book_recommendations.recommenderId
                AND claimed.userId = :userId
            )
        WHERE userId = :legacyUserId
        AND recommenderId IN (
            SELECT legacy.id
            FROM recommenders legacy
            INNER JOIN recommenders claimed ON claimed.nameKey = legacy.nameKey
            WHERE legacy.userId = :legacyUserId
            AND claimed.userId = :userId
        )
        """,
    )
    suspend fun relinkBookRecommendations(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_recommendations WHERE userId = :userId")
    suspend fun deleteBookRecommendations(userId: Int)

    @Query("DELETE FROM recommenders WHERE userId = :userId")
    suspend fun deleteRecommenders(userId: Int)

    @Query("UPDATE OR IGNORE book_traits SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimBookTraits(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_traits WHERE userId = :userId")
    suspend fun deleteBookTraits(userId: Int)

    @Query("UPDATE OR IGNORE book_copies SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimBookCopies(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_copies WHERE userId = :userId")
    suspend fun deleteBookCopies(userId: Int)

    @Query("UPDATE OR IGNORE did_not_finish_reasons SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimDidNotFinishReasons(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM did_not_finish_reasons WHERE userId = :userId")
    suspend fun deleteDidNotFinishReasons(userId: Int)

    @Query("UPDATE OR IGNORE book_moods SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimBookMoods(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_moods WHERE userId = :userId")
    suspend fun deleteBookMoods(userId: Int)

    @Query("UPDATE OR IGNORE mood_moments SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimMoodMoments(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM mood_moments WHERE userId = :userId")
    suspend fun deleteMoodMoments(userId: Int)

    @Query("UPDATE OR IGNORE book_deadlines SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimBookDeadlines(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM book_deadlines WHERE userId = :userId")
    suspend fun deleteBookDeadlines(userId: Int)

    @Query("UPDATE OR IGNORE reading_sessions SET userId = :userId WHERE userId = :legacyUserId")
    suspend fun claimReadingSessions(
        userId: Int,
        legacyUserId: Int,
    )

    @Query("DELETE FROM reading_sessions WHERE userId = :userId")
    suspend fun deleteReadingSessions(userId: Int)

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

        relinkBookRecommendations(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteBookRecommendations(userId = legacyUserId)
        deleteRecommenders(userId = legacyUserId)

        claimBookTraits(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteBookTraits(userId = legacyUserId)

        claimBookCopies(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteBookCopies(userId = legacyUserId)

        claimDidNotFinishReasons(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteDidNotFinishReasons(userId = legacyUserId)

        claimBookMoods(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteBookMoods(userId = legacyUserId)

        claimMoodMoments(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteMoodMoments(userId = legacyUserId)

        claimBookDeadlines(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteBookDeadlines(userId = legacyUserId)

        claimReadingSessions(
            userId = userId,
            legacyUserId = legacyUserId,
        )

        deleteReadingSessions(userId = legacyUserId)
    }

    /**
     * Deletes the rows of [userId] and also the unclaimed [legacyUserId] rows, which [claimLegacyRows] would
     * otherwise hand to the next account that signs in.
     */
    @Transaction
    suspend fun deleteUserRows(
        userId: Int,
        legacyUserId: Int = PrivateRecordDatabase.LEGACY_UNCLAIMED_USER_ID,
    ) {
        require(userId > 0) { "userId must be positive, was $userId" }

        listOf(userId, legacyUserId).forEach { ownerId ->
            deleteBookRecommendations(userId = ownerId)
            deleteRecommenders(userId = ownerId)
            deleteBookTraits(userId = ownerId)
            deleteBookCopies(userId = ownerId)
            deleteDidNotFinishReasons(userId = ownerId)
            deleteBookMoods(userId = ownerId)
            deleteMoodMoments(userId = ownerId)
            deleteBookDeadlines(userId = ownerId)
            deleteReadingSessions(userId = ownerId)
        }
    }
}

package nl.rhaydus.softcover.konsist

import com.lemonappdev.konsist.api.Konsist
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class DaoQueryBoundsTest {
    @Nested
    inner class Project {
        @Test
        fun `every DAO collection query is paged, limited, keyed by ids or allowlisted`() {
            // ----- Arrange -----
            val scope = Konsist.scopeFromDirectory("core/database/src/commonMain")

            // ----- Act -----
            val unbounded = scope.unboundedDaoCollectionQueries(allowlist = DAO_COLLECTION_ALLOWLIST)

            // ----- Assert -----
            assertEquals(
                emptyList<String>(),
                unbounded,
            )
        }

        @Test
        fun `every allowlist entry names a DAO query that still needs it`() {
            // ----- Arrange -----
            val scope = Konsist.scopeFromDirectory("core/database/src/commonMain")

            // ----- Act -----
            val unbounded = scope.unboundedDaoCollectionQueries(allowlist = emptyMap())

            // ----- Assert -----
            assertEquals(
                emptyList<String>(),
                DAO_COLLECTION_ALLOWLIST.keys.filterNot { it in unbounded },
            )
        }
    }

    @Nested
    inner class Fixture {
        @Test
        fun `only the unbounded collection queries are reported`() {
            // ----- Arrange -----
            val scope = Konsist.scopeFromFile("konsist/src/test/resources/dao-bounds/FixtureDao.kt")

            // ----- Act -----
            val unbounded = scope.unboundedDaoCollectionQueries(allowlist = mapOf("FixtureDao.allowlisted" to "test"))

            // ----- Assert -----
            assertEquals(
                listOf(
                    "FixtureDao.unbounded",
                    "FixtureDao.unboundedRaw",
                    "FixtureDao.innerLimitOnly",
                    "FixtureDao.byStatuses",
                ),
                unbounded,
            )
        }
    }
}

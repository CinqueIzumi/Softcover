package nl.rhaydus.softcover.core.database.sort

import io.kotest.assertions.throwables.shouldThrow
import nl.rhaydus.softcover.core.domain.model.LibrarySortMode
import nl.rhaydus.softcover.core.domain.model.SortDirection
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SortSqlTest {
    @Nested
    inner class ErrorModes {
        @Test
        fun `MANUAL throws an error`() {
            // ----- Arrange -----
            val sortMode = LibrarySortMode.MANUAL

            // ----- Act & Assert -----
            shouldThrow<IllegalStateException> {
                sortMode.toOrderByFragment(SortDirection.ASCENDING)
            }
        }

        @Test
        fun `ORDER throws an error`() {
            // ----- Arrange -----
            val sortMode = LibrarySortMode.ORDER

            // ----- Act & Assert -----
            shouldThrow<IllegalStateException> {
                sortMode.toOrderByFragment(SortDirection.ASCENDING)
            }
        }
    }
}

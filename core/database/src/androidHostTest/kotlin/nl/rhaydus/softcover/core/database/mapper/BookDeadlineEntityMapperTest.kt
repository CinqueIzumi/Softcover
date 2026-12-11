package nl.rhaydus.softcover.core.database.mapper

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.database.model.BookDeadlineEntity
import nl.rhaydus.softcover.core.domain.model.DeadlineUnit
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDeadlineEntityMapperTest {
    private fun buildEntity(
        bookId: Int = 1,
        deadlineDate: String = "2026-05-01",
        setAt: String = "2026-04-01",
        initialPerDay: Float = 10f,
        unit: String = "PAGES",
    ) = BookDeadlineEntity(
        bookId = bookId,
        deadlineDate = deadlineDate,
        setAt = setAt,
        initialPerDay = initialPerDay,
        unit = unit,
    )

    @Nested
    inner class ToModel {
        @Test
        fun `maps all fields correctly for a standard date`() {
            // ----- Arrange -----
            val entity = buildEntity(
                bookId = 42,
                deadlineDate = "2026-07-15",
                setAt = "2026-04-20",
                initialPerDay = 12.5f,
                unit = "PAGES",
            )

            // ----- Act -----
            val result = entity.toModel()

            // ----- Assert -----
            result.bookId shouldBe 42

            result.deadlineDate shouldBe LocalDate(
                2026,
                7,
                15,
            )

            result.setAt shouldBe LocalDate(
                2026,
                4,
                20,
            )

            result.initialPerDay shouldBe 12.5f
            result.unit shouldBe DeadlineUnit.PAGES
        }

        @Test
        fun `maps unit SECONDS string to DeadlineUnit SECONDS`() {
            // ----- Arrange -----
            val entity = buildEntity(unit = "SECONDS")

            // ----- Act -----
            val result = entity.toModel()

            // ----- Assert -----
            result.unit shouldBe DeadlineUnit.SECONDS
        }

        @Test
        fun `bogus unit string falls back to DeadlineUnit PAGES`() {
            // ----- Arrange -----
            val entity = buildEntity(unit = "UNKNOWN_VALUE")

            // ----- Act -----
            val result = entity.toModel()

            // ----- Assert -----
            result.unit shouldBe DeadlineUnit.PAGES
        }
    }
}

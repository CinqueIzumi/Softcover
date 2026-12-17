package nl.rhaydus.softcover.core.deadlines.data.mapper

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import nl.rhaydus.softcover.core.database.privaterecord.model.PrivateBookDeadlineEntity
import nl.rhaydus.softcover.core.domain.model.BookDeadline
import nl.rhaydus.softcover.core.domain.model.DeadlineUnit
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class BookDeadlineMappersTest {
    private fun buildEntity(
        userId: Int = 1,
        bookId: Int = 1,
        deadlineDate: String = "2026-05-01",
        setAt: String = "2026-04-01",
        initialPerDay: Float = 10f,
        unit: String = "PAGES",
    ) = PrivateBookDeadlineEntity(
        userId = userId,
        bookId = bookId,
        deadlineDate = deadlineDate,
        setAt = setAt,
        initialPerDay = initialPerDay,
        unit = unit,
    )

    private fun buildDomain(
        bookId: Int = 1,
        deadlineDate: LocalDate = LocalDate(
            2026,
            5,
            1,
        ),
        setAt: LocalDate = LocalDate(
            2026,
            4,
            1,
        ),
        initialPerDay: Float = 10f,
        unit: DeadlineUnit = DeadlineUnit.PAGES,
    ) = BookDeadline(
        bookId = bookId,
        deadlineDate = deadlineDate,
        setAt = setAt,
        initialPerDay = initialPerDay,
        unit = unit,
    )

    @Nested
    inner class ToEntity {
        @Test
        fun `maps all fields correctly for a standard date`() {
            // ----- Arrange -----
            val domain = buildDomain(
                bookId = 7,
                deadlineDate = LocalDate(
                    2026,
                    8,
                    10,
                ),
                setAt = LocalDate(
                    2026,
                    4,
                    5,
                ),
                initialPerDay = 8f,
                unit = DeadlineUnit.PAGES,
            )

            // ----- Act -----
            val result = domain.toEntity(userId = 42)

            // ----- Assert -----
            result.userId shouldBe 42
            result.bookId shouldBe 7
            result.deadlineDate shouldBe "2026-08-10"
            result.setAt shouldBe "2026-04-05"
            result.initialPerDay shouldBe 8f
            result.unit shouldBe "PAGES"
        }
    }

    @Nested
    inner class ToDomain {
        @Test
        fun `falls back to PAGES when stored unit is unrecognized`() {
            // ----- Arrange -----
            val entity = buildEntity(unit = "CHAPTERS")

            // ----- Act -----
            val result = entity.toDomain()

            // ----- Assert -----
            result.unit shouldBe DeadlineUnit.PAGES
        }
    }

    @Nested
    inner class RoundTrip {
        @Test
        fun `entity to domain to entity preserves all fields including PAGES unit`() {
            // ----- Arrange -----
            val original = buildEntity(
                userId = 9,
                bookId = 99,
                deadlineDate = "2026-11-30",
                setAt = "2026-04-20",
                initialPerDay = 15.75f,
                unit = "PAGES",
            )

            // ----- Act -----
            val result = original.toDomain().toEntity(userId = 9)

            // ----- Assert -----
            result shouldBe original
        }

        @Test
        fun `domain to entity to domain preserves SECONDS unit`() {
            // ----- Arrange -----
            val original = buildDomain(
                bookId = 56,
                deadlineDate = LocalDate(
                    2026,
                    3,
                    31,
                ),
                setAt = LocalDate(
                    2026,
                    1,
                    15,
                ),
                initialPerDay = 600f,
                unit = DeadlineUnit.SECONDS,
            )

            // ----- Act -----
            val result = original.toEntity(userId = 1).toDomain()

            // ----- Assert -----
            result shouldBe original
        }
    }
}

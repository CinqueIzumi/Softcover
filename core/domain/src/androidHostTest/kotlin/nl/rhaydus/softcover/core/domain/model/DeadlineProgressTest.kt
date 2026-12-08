package nl.rhaydus.softcover.core.domain.model

import io.kotest.matchers.shouldBe
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class DeadlineProgressTest {
    private fun buildDeadline(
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
    inner class Compute {
        @Test
        fun `no units read — requiredPerDay equals total divided by daysRemaining`() {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    5,
                    20,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 0,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.unitsRemaining shouldBe 300
            result.daysRemaining shouldBe 30L
            result.requiredPerDay shouldBe 10f
            result.isExpired shouldBe false
            result.unitsBehindSchedule shouldBe 0
        }

        @Test
        fun `fully read — unitsRemaining is zero and requiredPerDay is zero`() {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    5,
                    20,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 300,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.unitsRemaining shouldBe 0
            result.requiredPerDay shouldBe 0f
            result.isExpired shouldBe false
            result.isOnTrack shouldBe true
            result.unitsBehindSchedule shouldBe 0
        }

        @Test
        fun `expired past — deadline was yesterday and units still remaining`() {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    4,
                    19,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 100,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.isExpired shouldBe true
            result.daysRemaining shouldBe -1L
            result.unitsRemaining shouldBe 200
            // daysRemaining < 0 → expectedRemaining = 0 → unitsBehindSchedule = unitsRemaining = 200
            result.unitsBehindSchedule shouldBe 200
        }

        @Test
        fun `expired same-day — deadline is today and units remaining`() {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    4,
                    20,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 50,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.isExpired shouldBe true
            result.daysRemaining shouldBe 0L
            result.unitsRemaining shouldBe 250
            result.requiredPerDay shouldBe 250f
            // daysRemaining == 0 → expectedRemaining = 0 → unitsBehindSchedule = unitsRemaining = 250
            result.unitsBehindSchedule shouldBe 250
        }

        @Test
        fun `on track — requiredPerDay is less than or equal to initialPerDay`() {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    5,
                    20,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 0,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.isOnTrack shouldBe true
            result.requiredPerDay shouldBe 10f
            result.unitsBehindSchedule shouldBe 0
        }

        @Test
        fun `behind — requiredPerDay is greater than initialPerDay`() {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            // Initial was 10/day; now behind — need more than 10/day
            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    5,
                    20,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 0,
                total = 600,  // double units → 20/day needed, initial was 10
                today = today,
            )

            // ----- Assert -----
            result.isOnTrack shouldBe false
            result.requiredPerDay shouldBe 20f
            // expected = 10 * 30 = 300; unitsRemaining = 600 → 600 - 300 = 300
            result.unitsBehindSchedule shouldBe 300
        }

        @Test
        fun `deadline today with zero units remaining — not expired and requiredPerDay is zero`() {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    4,
                    20,
                ),
                initialPerDay = 5f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 300,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.unitsRemaining shouldBe 0
            result.requiredPerDay shouldBe 0f
            result.isExpired shouldBe false
            result.unitsBehindSchedule shouldBe 0
        }

        @Test
        fun `total zero — unitsRemaining clamps to zero and requiredPerDay is zero`() {
            // ----- Arrange -----
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    5,
                    20,
                ),
                initialPerDay = 0f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 0,
                total = 0,
                today = today,
            )

            // ----- Assert -----
            result.unitsRemaining shouldBe 0
            result.requiredPerDay shouldBe 0f
            result.isExpired shouldBe false
            result.unitsBehindSchedule shouldBe 0
        }
    }

    @Nested
    inner class UnitsBehindSchedule {
        @Test
        fun `reader is exactly on schedule — unitsBehindSchedule is zero`() {
            // ----- Arrange -----
            // 20 days remaining, initialPerDay=10 → expected=200; reader has exactly 200 units left
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    5,
                    10,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 100,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.unitsRemaining shouldBe 200
            result.unitsBehindSchedule shouldBe 0
        }

        @Test
        fun `reader is behind schedule — unitsBehindSchedule matches the arithmetic`() {
            // ----- Arrange -----
            // 10 days remaining, initialPerDay=10 → expected=100; reader still has 150 units left
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    4,
                    30,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 150,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.unitsRemaining shouldBe 150
            // expected = 10 * 10 = 100; behind by 150 - 100 = 50
            result.unitsBehindSchedule shouldBe 50
        }

        @Test
        fun `reader is ahead of schedule — unitsBehindSchedule is zero not negative`() {
            // ----- Arrange -----
            // 10 days remaining, initialPerDay=10 → expected=100; reader only has 40 units left (ahead)
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    4,
                    30,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 260,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.unitsRemaining shouldBe 40
            // expected = 100; ahead by 60 → max(0, 40-100) = 0
            result.unitsBehindSchedule shouldBe 0
        }

        @Test
        fun `deadline in the past — unitsBehindSchedule equals unitsRemaining`() {
            // ----- Arrange -----
            // daysRemaining < 0 → expectedRemaining collapses to 0
            // unitsBehindSchedule = max(0, unitsRemaining - 0) = unitsRemaining
            val today = LocalDate(
                2026,
                4,
                20,
            )

            val deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    4,
                    15,
                ),
                initialPerDay = 10f,
            )

            // ----- Act -----
            val result = DeadlineProgress.compute(
                deadline = deadline,
                current = 200,
                total = 300,
                today = today,
            )

            // ----- Assert -----
            result.isExpired shouldBe true
            result.unitsRemaining shouldBe 100
            result.unitsBehindSchedule shouldBe 100
        }
    }

    @Nested
    inner class ExpectedFraction {
        private val today = LocalDate(
            2026,
            4,
            20,
        )

        private fun compute(
            daysUntilDeadline: Int,
            current: Int,
            total: Int = 300,
            initialPerDay: Float = 10f,
        ): DeadlineProgress = DeadlineProgress.compute(
            deadline = buildDeadline(
                deadlineDate = LocalDate(
                    2026,
                    4,
                    20 + daysUntilDeadline,
                ),
                initialPerDay = initialPerDay,
            ),
            current = current,
            total = total,
            today = today,
        )

        @Test
        fun `ten days left at ten a day — the plan expects two thirds of 300 read`() {
            // ----- Arrange -----
            val daysUntilDeadline = 10

            // ----- Act -----
            val result = compute(
                daysUntilDeadline = daysUntilDeadline,
                current = 100,
            )

            // ----- Assert -----
            result.expectedFraction shouldBe (200f / 300f)
        }

        @Test
        fun `the expected point does not move with the reader's own position`() {
            // ----- Arrange -----
            val daysUntilDeadline = 10

            // ----- Act -----
            val behind = compute(
                daysUntilDeadline = daysUntilDeadline,
                current = 50,
            )

            val ahead = compute(
                daysUntilDeadline = daysUntilDeadline,
                current = 250,
            )

            // ----- Assert -----
            behind.expectedFraction shouldBe ahead.expectedFraction
        }

        @Test
        fun `a plan that needs more days than the book has pages for expects nothing read yet`() {
            // ----- Arrange -----
            val daysUntilDeadline = 10

            // ----- Act -----
            val result = compute(
                daysUntilDeadline = daysUntilDeadline,
                current = 0,
                total = 50,
            )

            // ----- Assert -----
            result.expectedFraction shouldBe 0f
        }

        @Test
        fun `deadline day with the book finished — the whole book is expected`() {
            // ----- Arrange -----
            val daysUntilDeadline = 0

            // ----- Act -----
            val result = compute(
                daysUntilDeadline = daysUntilDeadline,
                current = 300,
            )

            // ----- Assert -----
            result.expectedFraction shouldBe 1f
        }

        @Test
        fun `an expired deadline has no expected point`() {
            // ----- Arrange -----
            val daysUntilDeadline = -5

            // ----- Act -----
            val result = compute(
                daysUntilDeadline = daysUntilDeadline,
                current = 200,
            )

            // ----- Assert -----
            result.expectedFraction shouldBe null
        }

        @Test
        fun `a book with no known length has no expected point`() {
            // ----- Arrange -----
            val daysUntilDeadline = 10

            // ----- Act -----
            val result = compute(
                daysUntilDeadline = daysUntilDeadline,
                current = 0,
                total = 0,
            )

            // ----- Assert -----
            result.expectedFraction shouldBe null
        }
    }
}

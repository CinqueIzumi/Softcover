package nl.rhaydus.softcover.feature.profile.presentation.state

import io.kotest.matchers.shouldBe
import nl.rhaydus.softcover.core.domain.model.StatsScope
import nl.rhaydus.softcover.core.profile.domain.model.RatingsDistribution
import nl.rhaydus.softcover.core.profile.domain.model.ReadingHistory
import nl.rhaydus.softcover.core.profile.domain.model.ReadingStats
import nl.rhaydus.softcover.feature.profile.presentation.mapper.ALL_TIME_SCOPE_KEY
import nl.rhaydus.softcover.feature.profile.presentation.mapper.atlasScopeChips
import nl.rhaydus.softcover.feature.profile.presentation.mapper.statsScopeKey
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class StatsAtlasUiStateTest {
    @Nested
    inner class IsReadingLifeLoadingProperty {
        @Test
        fun `is true while the profile is still loading even with stats and history`() {
            // ----- Arrange -----
            val state = StatsAtlasUiState(
                isLoading = true,
                readingStats = ReadingStats(),
                readingHistory = ReadingHistory(),
            )

            // ----- Act -----
            val result = state.isReadingLifeLoading

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `is true when the reading stats are missing`() {
            // ----- Arrange -----
            val state = StatsAtlasUiState(
                isLoading = false,
                readingStats = null,
                readingHistory = ReadingHistory(),
            )

            // ----- Act -----
            val result = state.isReadingLifeLoading

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `is true when the reading history is missing`() {
            // ----- Arrange -----
            val state = StatsAtlasUiState(
                isLoading = false,
                readingStats = ReadingStats(),
                readingHistory = null,
            )

            // ----- Act -----
            val result = state.isReadingLifeLoading

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `is false once all of them have loaded`() {
            // ----- Arrange -----
            val state = StatsAtlasUiState(
                isLoading = false,
                readingStats = ReadingStats(),
                readingHistory = ReadingHistory(),
            )

            // ----- Act -----
            val result = state.isReadingLifeLoading

            // ----- Assert -----
            result shouldBe false
        }
    }

    @Nested
    inner class RatingsTotalProperty {
        @Test
        fun `is zero while the reading stats are missing`() {
            // ----- Arrange -----
            val state = StatsAtlasUiState(readingStats = null)

            // ----- Act -----
            val result = state.ratingsTotal

            // ----- Assert -----
            result shouldBe 0
        }

        @Test
        fun `reads the total from the reading stats ratings`() {
            // ----- Arrange -----
            val stats = ReadingStats(ratings = RatingsDistribution(totalRatings = 17))
            val state = StatsAtlasUiState(readingStats = stats)

            // ----- Act -----
            val result = state.ratingsTotal

            // ----- Assert -----
            result shouldBe 17
        }
    }

    @Nested
    inner class SelectedScopeProperty {
        @Test
        fun `resolves the selected key through the chip set`() {
            // ----- Arrange -----
            val key = statsScopeKey(StatsScope.CalendarYear(2025))

            val state = StatsAtlasUiState(
                selectedScopeKey = key,
                scopeChips = atlasScopeChips(
                    yearsRead = listOf(2026, 2025),
                    selectedKey = key,
                ),
            )

            // ----- Act -----
            val result = state.selectedScope

            // ----- Assert -----
            result shouldBe StatsScope.CalendarYear(2025)
        }

        @Test
        fun `falls back to all time while the chip set does not hold the key`() {
            // ----- Arrange -----
            val state = StatsAtlasUiState(
                selectedScopeKey = statsScopeKey(StatsScope.CalendarYear(2025)),
                scopeChips = atlasScopeChips(
                    yearsRead = emptyList(),
                    selectedKey = ALL_TIME_SCOPE_KEY,
                ),
            )

            // ----- Act -----
            val result = state.selectedScope

            // ----- Assert -----
            result shouldBe StatsScope.AllTime
        }
    }
}

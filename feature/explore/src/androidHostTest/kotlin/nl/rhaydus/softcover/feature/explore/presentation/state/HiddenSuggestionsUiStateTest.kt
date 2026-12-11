package nl.rhaydus.softcover.feature.explore.presentation.state

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class HiddenSuggestionsUiStateTest {
    // ----- isLoadingBooks / isLoadingSeries -----

    @Nested
    inner class IsLoading {
        @Test
        fun `reports both lists loading before any data lands`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState()

            // ----- Act -----
            val books = state.isLoadingBooks
            val series = state.isLoadingSeries

            // ----- Assert -----
            books shouldBe true
            series shouldBe true
        }

        @Test
        fun `reports recommendations not loading once their count has loaded`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(hiddenRecommendationsCount = 3)

            // ----- Act -----
            val result = state.isLoadingRecommendations

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `keeps recommendations loading while only the books count has loaded`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(hiddenBooksCount = 1)

            // ----- Act -----
            val result = state.isLoadingRecommendations

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `reports books not loading once their count has loaded`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(hiddenBooksCount = 1)

            // ----- Act -----
            val result = state.isLoadingBooks

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `reports books not loading when their count is zero`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(hiddenBooksCount = 0)

            // ----- Act -----
            val result = state.isLoadingBooks

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `reports series not loading once their count has loaded`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(hiddenSeriesCount = 1)

            // ----- Act -----
            val result = state.isLoadingSeries

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `keeps series loading while only the books count has loaded`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(hiddenBooksCount = 0)

            // ----- Act -----
            val result = state.isLoadingSeries

            // ----- Assert -----
            result shouldBe true
        }
    }

    // ----- isLoading -----

    @Nested
    inner class IsAnyListLoading {
        @Test
        fun `is true when only the books are still loading`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(
                hiddenSeriesCount = 0,
                hiddenRecommendationsCount = 0,
            )

            // ----- Act -----
            val result = state.isLoading

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `is true when only the series are still loading`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(
                hiddenBooksCount = 0,
                hiddenRecommendationsCount = 0,
            )

            // ----- Act -----
            val result = state.isLoading

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `is true when only the recommendations are still loading`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(
                hiddenBooksCount = 0,
                hiddenSeriesCount = 0,
            )

            // ----- Act -----
            val result = state.isLoading

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `is false when every count has loaded`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(
                hiddenBooksCount = 1,
                hiddenSeriesCount = 0,
                hiddenRecommendationsCount = 0,
            )

            // ----- Act -----
            val result = state.isLoading

            // ----- Assert -----
            result shouldBe false
        }
    }

    // ----- isEmpty -----

    @Nested
    inner class IsEmpty {
        @Test
        fun `is false while no count has loaded`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState()

            // ----- Act -----
            val result = state.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `is false while only the books count has loaded, at zero`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(hiddenBooksCount = 0)

            // ----- Act -----
            val result = state.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `is true when every count has loaded at zero`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(
                hiddenBooksCount = 0,
                hiddenSeriesCount = 0,
                hiddenRecommendationsCount = 0,
            )

            // ----- Act -----
            val result = state.isEmpty

            // ----- Assert -----
            result shouldBe true
        }

        @Test
        fun `is false while only the recommendations are still loading`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(
                hiddenBooksCount = 0,
                hiddenSeriesCount = 0,
            )

            // ----- Act -----
            val result = state.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `is false when every count has loaded but a recommendation is hidden`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(
                hiddenBooksCount = 0,
                hiddenSeriesCount = 0,
                hiddenRecommendationsCount = 3,
            )

            // ----- Act -----
            val result = state.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `is false when every count has loaded but a book is hidden`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(
                hiddenBooksCount = 1,
                hiddenSeriesCount = 0,
                hiddenRecommendationsCount = 0,
            )

            // ----- Act -----
            val result = state.isEmpty

            // ----- Assert -----
            result shouldBe false
        }

        @Test
        fun `is false when every count has loaded but a series is hidden`() {
            // ----- Arrange -----
            val state = HiddenSuggestionsUiState(
                hiddenBooksCount = 0,
                hiddenSeriesCount = 2,
                hiddenRecommendationsCount = 0,
            )

            // ----- Act -----
            val result = state.isEmpty

            // ----- Assert -----
            result shouldBe false
        }
    }
}

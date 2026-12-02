package nl.rhaydus.softcover.feature.book_detail.presentation.state

internal sealed interface RecommendBody {
    data class Pick(val query: String) : RecommendBody

    data class AddPerson(
        val name: String,
        val relation: String,
        val note: String,
        val query: String,
    ) : RecommendBody
}

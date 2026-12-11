package nl.rhaydus.softcover.konsist

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

private val COLLECTION_TYPE = Regex("""\b(List|Set|Map|Collection|Array|IntArray|LongArray)\b""")
private val ID_LIST_NAME = Regex("""(\w*Ids|ids)""")

private val TRAILING_LIMIT = Regex(
    """\bLIMIT\s+(:\w+|\d+)(\s+OFFSET\s+(:\w+|\d+))?\s*$""",
    RegexOption.IGNORE_CASE,
)

internal fun KoScope.unboundedDaoCollectionQueries(allowlist: Map<String, String>): List<String> {
    return interfaces()
        .filter { it.hasAnnotationWithName("Dao") }
        .flatMap { dao -> dao.functions().map { dao.name to it } }
        .filter { (_, function) -> function.isCollectionQuery() && function.isBounded().not() }
        .map { (dao, function) -> "$dao.${function.name}" }
        .filterNot { it in allowlist }
}

private fun KoFunctionDeclaration.isCollectionQuery(): Boolean {
    val isQuery = hasAnnotationWithName("Query") || hasAnnotationWithName("RawQuery")
    val returnType = returnType?.text.orEmpty()

    return isQuery && "PagingSource" !in returnType && COLLECTION_TYPE.containsMatchIn(returnType)
}

private fun KoFunctionDeclaration.isBounded(): Boolean {
    val takesIds = parameters.any { parameter ->
        COLLECTION_TYPE.containsMatchIn(parameter.type.text) && ID_LIST_NAME.matches(parameter.name)
    }

    val sql = annotations.firstOrNull { it.name == "Query" }?.text.orEmpty()
        .substringAfter('"')
        .substringBeforeLast('"')
        .trim { it == '"' || it.isWhitespace() }

    return takesIds || TRAILING_LIMIT.containsMatchIn(sql)
}

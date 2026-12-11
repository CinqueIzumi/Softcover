package nl.rhaydus.softcover.core.database.sort

import androidx.room.RoomRawQuery

internal class SqlStatement {
    private val text = StringBuilder()
    private val args = mutableListOf<Any>()

    fun sql(fragment: String): SqlStatement = apply { text.append(fragment) }

    fun arg(value: Int): SqlStatement = appendArg(value = value.toLong())

    fun arg(value: Double): SqlStatement = appendArg(value = value)

    fun arg(value: String): SqlStatement = appendArg(value = value)

    fun intArgs(values: Collection<Int>): SqlStatement = argList(values = values.map { it.toLong() })

    fun textArgs(values: Collection<String>): SqlStatement = argList(values = values)

    fun build(): RoomRawQuery {
        val boundArgs = args.toList()

        return RoomRawQuery(sql = text.toString()) { statement ->
            boundArgs.forEachIndexed { index, value ->
                when (value) {
                    is Long -> statement.bindLong(
                        index = index + 1,
                        value = value,
                    )

                    is Double -> statement.bindDouble(
                        index = index + 1,
                        value = value,
                    )

                    is String -> statement.bindText(
                        index = index + 1,
                        value = value,
                    )

                    else -> error("Unsupported SQL argument type: ${value::class}")
                }
            }
        }
    }

    private fun appendArg(value: Any): SqlStatement = apply {
        text.append('?')
        args += value
    }

    private fun argList(values: Collection<Any>): SqlStatement = apply {
        text.append('(')

        values.forEachIndexed { index, value ->
            if (index > 0) text.append(", ")
            appendArg(value = value)
        }

        text.append(')')
    }
}

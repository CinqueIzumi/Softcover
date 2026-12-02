package nl.rhaydus.softcover.core.diagnostics.data

import co.touchlab.kermit.LogWriter
import co.touchlab.kermit.Severity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import nl.rhaydus.softcover.core.diagnostics.data.datasource.DiagnosticLogLocalDataSource
import kotlin.time.Clock
import kotlin.time.Instant

class DiagnosticLogWriter internal constructor(
    private val localDataSource: DiagnosticLogLocalDataSource,
    private val clock: Clock,
    private val timeZone: TimeZone,
    private val ioDispatcher: CoroutineDispatcher,
) : LogWriter() {
    private val pending = Channel<PendingEntry>(capacity = Channel.UNLIMITED)

    override fun isLoggable(
        tag: String,
        severity: Severity,
    ): Boolean = localDataSource.isRecording && severity >= Severity.Info

    override fun log(
        severity: Severity,
        message: String,
        tag: String,
        throwable: Throwable?,
    ) {
        pending.trySend(
            PendingEntry(
                at = clock.now(),
                severity = severity,
                message = message,
                throwable = throwable,
            ),
        )
    }

    fun start(scope: CoroutineScope) {
        scope.launch(ioDispatcher) {
            for (entry in pending) {
                appendWithQueued(first = entry)
            }
        }
    }

    fun flush() {
        val first = pending.tryReceive().getOrNull() ?: return

        appendWithQueued(first = first)
    }

    private fun appendWithQueued(first: PendingEntry) {
        val batch = StringBuilder(format(entry = first))

        while (true) {
            val next = pending.tryReceive().getOrNull() ?: break

            batch.append(format(entry = next))
        }

        runCatching { localDataSource.append(batch.toString()) }
    }

    private fun format(entry: PendingEntry): String {
        val stamp = STAMP_FORMAT.format(entry.at.toLocalDateTime(timeZone))

        val trace = entry.throwable
            ?.stackTraceToString()
            ?.lines()
            ?.filter(String::isNotBlank)
            ?.joinToString(separator = "") { "\n  ${it.trim()}" }
            .orEmpty()

        val text = "$stamp ${entry.severity.name.first()} ${entry.message.lines().joinToString(separator = " ")}$trace\n"

        return LineRedactor.redact(text)
    }

    private class PendingEntry(
        val at: Instant,
        val severity: Severity,
        val message: String,
        val throwable: Throwable?,
    )

    private companion object {
        val STAMP_FORMAT = LocalDateTime.Format {
            date(LocalDate.Formats.ISO)
            char(' ')
            hour()
            char(':')
            minute()
            char(':')
            second()
            char('.')
            secondFraction(fixedLength = 3)
        }
    }
}

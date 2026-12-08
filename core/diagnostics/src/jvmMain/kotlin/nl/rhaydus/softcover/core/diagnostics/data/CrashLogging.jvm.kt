package nl.rhaydus.softcover.core.diagnostics.data

import nl.rhaydus.common.AppLog

actual fun installCrashLogging(diagnosticLog: DiagnosticLogWriter) {
    val previous = Thread.getDefaultUncaughtExceptionHandler()

    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
        try {
            AppLog.e(
                throwable = throwable,
                message = "Crashed on ${thread.name}",
            )

            diagnosticLog.flush()
        } finally {
            if (previous != null) {
                previous.uncaughtException(
                    thread,
                    throwable,
                )
            } else {
                throwable.printStackTrace()
            }
        }
    }
}

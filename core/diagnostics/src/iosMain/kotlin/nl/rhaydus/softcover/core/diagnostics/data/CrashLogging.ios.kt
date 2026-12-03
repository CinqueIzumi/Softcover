package nl.rhaydus.softcover.core.diagnostics.data

import nl.rhaydus.common.AppLog
import kotlin.experimental.ExperimentalNativeApi

@OptIn(ExperimentalNativeApi::class)
actual fun installCrashLogging(diagnosticLog: DiagnosticLogWriter) {
    val previous = getUnhandledExceptionHook()

    setUnhandledExceptionHook { throwable ->
        try {
            AppLog.e(
                throwable = throwable,
                message = "Crashed",
            )

            diagnosticLog.flush()
        } finally {
            if (previous != null) previous(throwable) else terminateWithUnhandledException(throwable)
        }
    }
}

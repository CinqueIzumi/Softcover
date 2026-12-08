package nl.rhaydus.softcover.core.diagnostics.data

internal object LineRedactor {
    private val replacements = listOf(
        Regex("(?i)\\b((?:set-)?cookie|(?:proxy-)?authorization)([\"']?\\s*:\\s*).*") to "$1$2[redacted]",
        Regex("(?i)\\b([a-z][a-z0-9+.-]{0,20}://)[^\\s/@:]+:[^\\s/@]+@") to "$1[redacted]@",
        Regex("(?i)bearer\\s+[^\\s\"',;]+") to "Bearer [redacted]",
        Regex(
            "(?i)\\b([a-z_-]{0,40}(?:token|api[_-]?key|secret|password|cookie|authorization)[\"']?\\s*[:=]\\s*[\"']?)" +
                "[^\\s\"',;&]+",
        ) to "$1[redacted]",
        Regex("(?i)\\b(code(?:_verifier)?=)[^\\s\"',;&#]+") to "$1[redacted]",
        Regex("\\bhc_[ar]t_[A-Za-z0-9._~-]+") to "[redacted token]",
        Regex("eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]*") to "[redacted token]",
        Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}") to "[redacted email]",
    )

    fun redact(text: String): String = replacements.fold(text) { redacted, (pattern, replacement) ->
        pattern.replace(
            input = redacted,
            replacement = replacement,
        )
    }
}

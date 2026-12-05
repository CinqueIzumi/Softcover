package nl.rhaydus.softcover.core.auth.launcher

import nl.rhaydus.softcover.core.network.helper.queryParameters

internal object SignInDonePage {
    /**
     * Chosen from the redirect alone, before the code is exchanged, so the approved page does not mean the
     * sign-in succeeded.
     */
    fun forRedirect(redirect: String): String {
        val parameters = redirect.queryParameters()
        val isApproved = parameters.containsKey("code") && parameters.containsKey("error").not()

        return if (isApproved) {
            html(
                headline = "You’re signed in",
                body = "You can close this tab and go back to Softcover.",
            )
        } else {
            html(
                headline = "Sign-in didn’t finish",
                body = "Close this tab and try again from Softcover.",
            )
        }
    }

    private fun html(
        headline: String,
        body: String,
    ): String = """
        <!doctype html>
        <html lang="en">
        <head>
        <meta charset="utf-8">
        <meta name="viewport" content="width=device-width, initial-scale=1">
        <title>Softcover</title>
        <style>
        :root { --background: #fff8f6; --ink: #231917; --quiet: #53433f; --accent: #8f4c38; }
        @media (prefers-color-scheme: dark) {
          :root { --background: #1a110f; --ink: #f1dfda; --quiet: #d8c2bc; --accent: #ffb5a0; }
        }
        body {
          margin: 0; min-height: 100vh; display: flex; align-items: center; justify-content: center;
          background: var(--background); color: var(--ink);
        }
        main { width: 400px; max-width: calc(100vw - 48px); }
        .eyebrow {
          display: flex; align-items: center; gap: 8px; color: var(--accent);
          font: 600 12px/16px Inter, system-ui, sans-serif; letter-spacing: 1.2px; text-transform: uppercase;
        }
        .eyebrow::before { content: ""; width: 24px; height: 2px; background: var(--accent); }
        h1 { margin: 12px 0 0; font: 500 28px/36px Fraunces, Georgia, serif; }
        p { margin: 12px 0 0; color: var(--quiet); font: 400 16px/24px Inter, system-ui, sans-serif; }
        </style>
        </head>
        <body>
        <main>
        <div class="eyebrow">Softcover</div>
        <h1>$headline</h1>
        <p>$body</p>
        </main>
        </body>
        </html>
        """.trimIndent()
}

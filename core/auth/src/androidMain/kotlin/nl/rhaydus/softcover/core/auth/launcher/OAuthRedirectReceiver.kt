package nl.rhaydus.softcover.core.auth.launcher

interface OAuthRedirectReceiver {
    fun onRedirect(url: String): Boolean

    /**
     * Ends a waiting sign-in as not finished. Activity.onNewIntent runs before onResume, so a redirect
     * delivered with the return always reaches [onRedirect] first and wins.
     */
    fun onAppResumed()
}

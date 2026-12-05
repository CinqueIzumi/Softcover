package nl.rhaydus.softcover.core.auth.data.security

/**
 * Read-and-delete access to the API key's **pre-foundation** secure location, so an upgrading install keeps
 * its sign-in instead of bouncing to the login screen. The foundation store addresses the secret elsewhere
 * on two platforms:
 *
 * - **Android** — ciphertext in `api_key.enc`, encrypted under Keystore alias `softcover_api_key`. The
 *   foundation store's Keystore key differs, so it cannot decrypt these bytes.
 * - **iOS** — Keychain item `("nl.rhaydus.softcover", "softcover_api_key")`.
 *
 * Desktop has no implementation: its key string and store are unchanged.
 */
internal interface LegacySecureApiKeyStorage {
    suspend fun read(): String?

    suspend fun delete()
}

package nl.rhaydus.softcover.core.network.di

import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.interceptor.ApolloInterceptor
import com.apollographql.apollo.network.http.DefaultHttpEngine
import com.apollographql.cache.normalized.api.TypePolicyCacheKeyGenerator
import com.apollographql.cache.normalized.memory.MemoryCacheFactory
import com.apollographql.cache.normalized.normalizedCache
import nl.rhaydus.softcover.cache.Cache
import nl.rhaydus.softcover.core.domain.cache.NetworkCacheCleaner
import nl.rhaydus.softcover.core.domain.di.dispatcherModule
import nl.rhaydus.softcover.core.network.cache.ApolloNetworkCacheCleaner
import nl.rhaydus.softcover.core.network.cache.SoftcoverCacheResolver
import nl.rhaydus.softcover.core.network.cache.apolloMemoryCacheBytes
import nl.rhaydus.softcover.core.network.cache.platformMemoryLimitBytes
import nl.rhaydus.softcover.core.network.interceptor.API_REFILL_TOKENS_PER_SECOND
import nl.rhaydus.softcover.core.network.interceptor.AuthInterceptor
import nl.rhaydus.softcover.core.network.interceptor.RateLimitInterceptor
import org.koin.dsl.module
import kotlin.time.TimeSource

private const val NETWORK_TIMEOUT_MILLIS = 60_000L

val apolloModule = module {
    includes(dispatcherModule)

    single {
        AuthInterceptor(authTokenProvider = get())
    }

    // Bound rather than left to the constructor default so the graph is honest about what the
    // interceptor depends on: Koin's `verify()` reflects over the primary constructor and cannot see
    // that a parameter has a default, so an unbound TimeSource fails module verification. Mirrors
    // how `Clock` / `TimeZone` are bound in profileModule.
    single<TimeSource> { TimeSource.Monotonic }

    single {
        RateLimitInterceptor(
            authTokenProvider = get(),
            refillTokensPerSecond = API_REFILL_TOKENS_PER_SECOND,
            timeSource = get(),
        )
    }

    single {
        ApolloClient.Builder()
            .serverUrl("https://api.hardcover.app/v1/graphql")
            .httpEngine(DefaultHttpEngine(timeoutMillis = NETWORK_TIMEOUT_MILLIS))
            .addInterceptor(get<AuthInterceptor>())
            // BeforeNetwork, not the default BeforeCache. Apollo's built-in order is
            // cache -> APQ -> retryOnError -> network, so a BeforeCache interceptor also runs for a
            // request the cache answers on its own. The bucket exists to model the *server's* budget,
            // and the server is not consulted by a CacheFirst hit — charging a token for one would
            // throttle the app against budget it never spent. Sitting immediately before the network
            // interceptor means a token is spent exactly when a request actually goes out, including
            // for each attempt Apollo's own retryOnError makes.
            .addInterceptor(
                get<RateLimitInterceptor>(),
                ApolloInterceptor.InsertionPoint.BeforeNetwork,
            )
            .normalizedCache(
                normalizedCacheFactory = MemoryCacheFactory(
                    maxSizeBytes = apolloMemoryCacheBytes(memoryLimitBytes = platformMemoryLimitBytes()),
                ),
                cacheKeyGenerator = TypePolicyCacheKeyGenerator(typePolicies = Cache.typePolicies),
                cacheResolver = SoftcoverCacheResolver,
            )
            .build()
    }

    single<NetworkCacheCleaner> {
        ApolloNetworkCacheCleaner(apolloClient = get())
    }
}

# Architecture

Clean Architecture layering, the core/feature/orchestration tiers, the TOAD pattern, DI, navigation, and dispatchers are governed by the foundation [`foundation/docs/architecture.md`](../../foundation/docs/architecture.md) and [`foundation/docs/toad-architecture.md`](../../foundation/docs/toad-architecture.md). Read those first — they are the source of truth for the two axes, the layer rules, placing a new type, the generic TOAD framework + per-feature boilerplate, Koin wiring, the `AppNavigator` contract, and the `AppDispatchers` abstraction.

This file keeps only Softcover's concrete deltas.

Softcover is a Kotlin Multiplatform / Compose Multiplatform client for [Hardcover.app](https://hardcover.app/) (Android, iOS, desktop).

## Project Structure

The app is a **multi-module Gradle build**. Modules depend only on lower tiers
(`:app → :orchestration → :feature:* → :core:*`). The tier rules, the authoritative full module
roster, and build-setup conventions live in
[module-structure.md](module-structure.md) — consult it rather than duplicating
the roster here. Modules are Kotlin Multiplatform: shared source lives under
`<module>/src/commonMain/kotlin/nl/rhaydus/softcover/…` with platform source sets
(`androidMain` / `iosMain` / `jvmMain` / `mobileMain`) for the platform seams.

```
:app                  # Application shell: SoftCoverApp, launcher manifest + resources, Koin startup
:orchestration        # Nav host (MainActivity, RootScreen, bottom bars), AppNavigator / AppEntryPoint
                      #   impls, cross-feature orchestration use cases, the softcoverModules aggregate
:feature:*            # Leaf features: lists, profile, onboarding, explore, library, book_detail,
                      #   reading, session, scan, settings, app_update, widget
:core:*               # domain, database, network, designsystem, presentation, component, uibinding,
                      #   notification, preferences, identity, book, lists, corpus, deadlines, personal,
                      #   profile, connectivity, progresssheet
```

## TOAD — Softcover-specific notes

The generic TOAD framework, the five generic parameters, and the per-feature boilerplate are covered
by [`toad-architecture.md`](../../foundation/docs/toad-architecture.md). Softcover deltas:

- **TOAD is per-Voyager-screen only.** `MainActivityViewModel` is a plain `ViewModel`, not a TOAD
  `ScreenModel`. It is the one app-level view model and lives in `:orchestration`
  (`presentation/viewmodel/`); features that only need to flip the authenticated flag depend on the
  `SessionAuthenticator` contract in `:core:presentation`, which the view model implements (mirroring
  the `AppNavigator` / `ActiveSessionController` seams).
- The Koin aggregate is named `softcoverModules`; `:app`'s `SoftCoverApp` starts Koin with
  `modules(softcoverModules + appModule)`. Each module self-declares its DI dependencies via
  `includes(...)`; `orchestrationModule` is the composition root that includes the whole graph, so
  `softcoverModules = listOf(orchestrationModule)` (order-independent). A Koin `verify()` test
  (`SoftcoverModulesVerificationTest`) gates that every binding resolves across the aggregate.
- The TOAD runtime is the foundation library `nl.rhaydus:toad` (`nl.rhaydus.toad.*`).
  Softcover's per-feature flow-collector interfaces are named `XxxCollector`
  (e.g. `BookDetailCollector`, in each feature's `presentation/collector/`) and implement the foundation
  `nl.rhaydus.toad.Collector` role.
- **UI models are mapped off the composition.** A `UiState` exposes presentation-ready values; the
  domain -> UI mapping that produced them runs in the ScreenModel, an `Action`, a `Collector`, or a
  dependency injected into one of those — never in a `@Composable`. A render forwards
  `state.verdictBlock`; it does not call `state.book?.userBook?.reviewDocument?.toRichTextUiModel()`.
  The reverse direction follows the same rule: an editor's output travels out through the `Action`,
  which maps it back to the domain type before the use case sees it, so the mapping lives in one place
  rather than at every call site. Shared mappings live in `:core:uibinding` (promoted on their second
  consumer); a feature's own live in its `presentation/mapper/`. This is **R9** in
  [`design-system/component-contract.md`](design-system/component-contract.md), where the reasoning and
  the one carve-out (reading a *platform* signal in composition — `isSystemInDarkTheme()`, a window
  size class, a `CompositionLocal` — is not mapping) are written out. **R10** there goes one step
  further — a composable does not *construct* a UI model either, even from literals; it arrives on the
  `UiState`. That rule is normative for new work and has a scheduled retrofit for the call sites that
  predate it.
- **Collectors deriving a model off `scope.state` dedupe with a `*Snapshot`.** Map the state into a
  private `*Snapshot` data class first, then `distinctUntilChanged()` on that snapshot before mapping to
  the UI model — the snapshot's structural equality decides whether the derived work re-runs, not the
  raw state. A `coerceIn`/`clamp` inside that mapping is a decision about which states the domain can
  represent, not defensive hygiene: clamping a count to a minimum of one to avoid a "zero" case can
  erase the exact state a component needs to render its own empty variant. Narrow a range only when the
  render genuinely cannot tell the narrowed states apart.
- **Error-slot convention.** A screen that can fail a load/submit follows the foundation TOAD error-slot
  convention ([`../../foundation/docs/toad-architecture.md`](../../foundation/docs/toad-architecture.md) §Conventions):
  a nullable `String?` error slot on its `UiState` (e.g. `ExploreScreenUiState.searchError`,
  `OnboardingUiState.signInNotice`), set by the action, cleared on any invalidating edit and on retry,
  and rendered with `InlineErrorState` whose retry re-dispatches the screen's own action. Do **not**
  re-handle `CancellationException` in the fold: `runCatchingLogged` guarantees it at the use-case boundary,
  so the slot only holds a real failure. The Softcover-specific bindings: the copy is authored in
  presentation via `Throwable.toUserMessage()` plus a screen-specific fallback, and the renderer is the
  foundation `nl.rhaydus.designsystem.component.InlineErrorState` (call sites pass the editorial `bodySmall`
  as `textStyle`).
- **`init` calls only `startInitializers()`.** One-shot startup work runs in a `Collector.onLaunch` or a
  dispatched Action, never a raw `dependencies.launch {}`.
- **A load-more / pagination Action shares the fresh-query cancellation Job.** It launches its fetch
  through `dependencies.launch` and stores the Job in the same `LocalVariables` field the fresh-query
  Actions cancel.
- **A loading flag driven by a `distinctUntilChanged` flow needs a same-value guard.** An Action that
  sets the flag and relies on that flow to clear it returns early when the chosen value equals the
  current one — an unchanged value never re-emits, so the flag would stick.
- **A once-per-session gate holds a `Mutex` across its check-then-act.** A shared singleton gate (e.g.
  `ProfileRefreshGate`) runs its check, the guarded work and the mark inside `mutex.withLock`; a bare
  boolean lets two screens that mount together both pass the check.

## Network Layer

- **Apollo GraphQL** communicates with the Hardcover API. GraphQL operations live in
  `core/network/src/commonMain/graphql/`.
- `safeQuery()` and `safeMutation()` extension functions wrap Apollo calls with error handling.
  `safeQuery` takes an optional `FetchPolicy` (defaults to `NetworkOnly`); a `safeQueryFlow` variant
  exists for `CacheAndNetwork` rendering.
- An in-memory normalized cache is configured on `ApolloClient` (10 MiB), keyed by `@typePolicy`
  declarations on entity types in `core/network/src/commonMain/graphql/extra.graphqls`. Session-stable
  queries (book detail, editions, reviews, series lookups, books-by-ids hydration) are served
  `CacheFirst` for instant revisits. Lists that should refresh on screen entry stay on `NetworkOnly`.
  Mutations write through the cache automatically — Room remains the source of truth for user-book
  state, so Apollo cache writes on `user_books` rows are currently inert observers.
- **Plain HTTP** (a raw file rather than a GraphQL operation — today the Roadmap and What's new
  screens' `ROADMAP.md` and `CHANGELOG.md`) goes through `HttpEngine.safeGetText(url)`, the sibling of `safeQuery` in the same
  `helper/` package. It rides Apollo's multiplatform `HttpEngine` (`apollo-runtime` already ships one
  on every target, so the app carries no second HTTP stack) and raises the *same* sealed
  `ApiException` kinds as the GraphQL seam, sharing its `isTransientHttpStatus` /
  `retryableTransportFailureOrNull` classifiers so the two cannot drift. The engine is bound by
  `httpModule`, separate from the `ApolloClient`'s own. There is no 401 re-auth path: the seam
  sends no credentials.
- `AuthInterceptor` sends `AuthTokenProvider.accessToken()` as the bearer header. On a 401 it asks the
  provider for a refreshed token once and replays the request; a refresh that cannot reach Hardcover
  surfaces as a transport failure, not as a rejected token. Only a 401 raises `InvalidTokenException`:
  a 403 is a missing scope, a refused operation or an oversized document, never a bad token.
- **Session caching is the repository's job, not a use case's.** Editorial reads that turn over at most
  daily (trending, featured upcoming release, mood tags, books-by-genre) are served from a
  process-lifetime `SessionValueCache` held as a **private field of the `*RepositoryImpl`** — the
  repository is what decides which source answers a read and how fresh that answer must be, exactly as
  it already does with `inflightRefreshes` and `hydrateReferencedBooks`' existence check. Do not inject
  a cache into a use case: a use case is a `factory` and a cache is session state, so that combination
  needs a Koin qualifier to smuggle shared mutable state into an object whose convention is that it has
  none. Freshness overrides ride on the repository method as a parameter (`fetchTrendingBooks(forceRefresh)`,
  `hydrateReferencedBooks(forceNetwork)`), and only an explicit user action (pull-to-refresh) may pass one —
  a fetch on screen mount is not user intent. `SessionValueCache` caches on success only, so a transient
  failure never sticks and blanks a shelf for the rest of the session.
- Apollo errors are thrown as typed, sealed `ApiException` subtypes (`RetryableSyncException` ⊃
  `OfflineException` / `ServerUnavailableException`, `InvalidTokenException`, `UnexpectedApiException`)
  in `:core:domain/exception`. The seam does **not** author user-facing copy; presentation maps the
  kind via `Throwable.toUserMessage()` + the `Result.onApiFailure()` fold helper in `:core:designsystem`
  (see [code-style.md](code-style.md)).

### Rate limits — what a request costs

The API bills **per top-level query field, not per HTTP request**: `me { username }` plus
`m2: me { name }` in one document is 2 requests; `me { name username }` is 1. Exceeding the burst
bucket returns **429 immediately with no server-side queue** — over-budget requests fail rather than
arriving late — and a document carrying more than 5 top-level queries (or 5 mutations, or more than
1 `search`) is a flat 403. Free plan: 10 burst / 5,000 daily, refilling at 1/sec; Supporter: 15 /
50,000. A legacy API key (the outdated JWT format) caps the burst at **5** regardless of plan; an OAuth
token gets the plan's burst. Until the first response reports a limit, `RateLimitInterceptor` takes its
ceiling from the `ApiRateLimitTier` of the stored credential kind (legacy key 5, OAuth 10).

Request count is therefore a **correctness** concern here, not a performance one. Four rules follow,
and a change that breaks one is a defect even if it compiles:

- **Batching is worthless.** Five operations in one HTTP request cost the same five requests, buy one
  round trip, and couple five independent failures together. Do **not** add `HttpBatchingInterceptor`
  or hand-rolled multi-operation documents.
- **Folding under a shared root is the only real lever.** Aliased siblings *nested under one*
  top-level field count once — `me { a: user_books(…) b: user_books(…) }` is 1 request. The shape of
  a query, not its size, is what to optimise.
- **Fewer, fatter queries.** A top-level field costs the same regardless of payload, so adding a field
  to an existing query is free and **splitting one query into two doubles its cost**. This inverts the
  usual instinct toward small focused queries; flag any change that splits one.
- **Page-size and fan-out constants are budget, not tuning.** The library sync's `pageSize` is a request
  multiplier, but its page count is bounded by the server's row count fetched in the same request
  (`fetchAllPagesCounted`, below); every other paged fetch ends on the first empty page and throws when a
  page adds no new row, so a server ignoring the offset cannot loop. Every uncapped `async`/`awaitAll`
  fan-out is the same hazard with no ceiling at all.

`search` accepts exactly one per request and cannot be merged with anything, so `GetIdsForQuery` is
already optimal and must stay standalone.

`RateLimitInterceptor` (`:core:network`, registered at `InsertionPoint.BeforeNetwork`) paces requests
against this budget closed-loop, adopting the server's own `X-Ratelimit-*` headers rather than
simulating its accounting, and `safeQuery` retries 429/408/5xx with backoff. **Read that class's KDoc
before changing it** — it records why an open-loop token bucket built from the documented numbers
above still drew 429s.

### Paginating list queries — the server row cap

The Hardcover API cuts an unbounded list query off at a per-request row cap in the **high hundreds**
(observed live: an account with 1,582 taggings got back ~1,000 before the response stopped). A query
that needs the *complete* set must therefore paginate — a single unbounded query is silently
truncated, and if it carries an `order_by`, whichever rows sort last simply never arrive (this is the
exact bug that hid a user's Mood/Content-Warning tags: ordered by ascending category id, the Genre
and Tag taggings filled the whole capped response and the later categories fell off the end). A large
fixed `limit:` is **not** a fix either — it just moves the ceiling: any client `limit` below a
collection's true size truncates it (a per-book journal `limit: 200` dropped the recent progress of
books with more than 200 updates).

- **Use the shared `fetchAllPagesOrThrow` helper** in `core/network/.../helper/Pagination.kt` rather than
  hand-rolling a loop: `fetchAllPagesOrThrow(pageSize, key = { it.id }) { limit, offset -> … .rows }`.
  Only an empty page ends paging, because the server may return fewer rows than asked; the offset
  advances by the page's *actual* row count, rows are deduped by `key`, and a page adding no new key
  throws. The `fetchPage` lambda must return the **raw** query rows (with their `id` selected); do any
  `map`/`filter`/`mapNotNull`/aggregation on the returned list *after* it completes.
- The GraphQL query it drives needs an `$limit`/`$offset` and a **stable, unique `order_by`** (e.g. the
  row's own `id`) so offset windows don't overlap or skip rows. If a consumer depends on a meaningful
  order (e.g. chronological), make it a composite key with `id` as the tiebreaker
  (`order_by: [{ updated_at: asc }, { id: asc }]`).
- **`fetchAllPagesCounted`** bounds the library sync by data, not a constant: the query carries an aliased
  `user_books_aggregate` count under the same `me` root (one billed request), paging runs until that many
  rows arrive (past short pages), and an empty page below the count throws, so the prune never runs on an
  incomplete fetch. `BooksRemoteDataSource.initializeBooks` is its only caller.
- `fetchAllPagesOrThrow` callers: `UserTagVocabularyRemoteDataSource.fetchUserVocabulary`,
  `ReadingJournalHistoryRemoteDataSource.getAllReadingJournalHistory`, `QuoteRemoteDataSource.getQuotes` /
  `getAllQuotes`, `ListsRemoteDataSource.fetchListSignatures` / `fetchUserLists`,
  `SearchRemoteDataSourceImpl.fetchNextBooksInSeries`.
- **`fetchAllPagesAfter`** pages by keyset instead of offset, for a feed of changes whose rows move while it
  is read: the query filters on rows after a `(updated_at, id)` cursor, and `cursorOf` must match its
  `order_by`. Its only caller is `ReadingJournalHistoryRemoteDataSource.getReadingJournalChanges`: the
  journal sync pulls everything on its first run, when the last full pass is over 7 days old, or on the
  Library All tab's pull-to-refresh, and otherwise only the rows changed since the newest one seen, minus a
  1-hour look-back, merged by `remoteId`.

### Unresolvable API enums

Some Hardcover columns are integer foreign keys with **no corresponding lookup type in the GraphQL
schema**, so they cannot be resolved through the API and must be mapped in our own code. Treat each as
an external contract that can drift without notice: define the mapping in exactly one place, never
inline the integers at call sites, and re-confirm with the Hardcover team before relying on a new value.

- **`gender_id`** (on `authors` as `Int`, on `characters` as `bigint`) — **`1` = male, `2` = female,
  `3` = other.** Confirmed by the Hardcover team; there is no `genders` type anywhere in the schema to
  derive it from. Three rules apply wherever this surfaces to users:
  - Render `3` as **"other"**, Hardcover's own word. Do not translate it into a specific identity —
    the bucket contains both non-binary authors and at least one trans woman, so a narrower label
    misgenders real people.
  - **`null` is the unknown case and is distinct from `3`.** A statistic must never merge them or
    relabel unknown as "other". Unknown may be surfaced as its own clearly-distinct segment — rendered
    muted, in a neutral role, and labelled "Unknown" (as the profile diversity chapter does,
    where it is a share of *all* finished books) — but it is never counted as, blended into, or
    renamed to the "other" category, which is a real gender bucket in its own right.
  - The bucket also contains **non-person entities** (publishers, design studios, collective
    pseudonyms). Filter them out before charting, or the "other" share reads inflated.
- **`vibe_type`** (on `vibes`) — **`0` = made by the reader, `1` = Recommendations, `3` = Top Picks,
  `4` = book club.** Observed in the data, not confirmed by Hardcover; no vibe has type `2`. System vibes are
  identified by type and slug: `SystemVibe` (`:core:domain`), mapped in one place, `:core:book`'s `RecommendationsMapper`.
- **`finished_at_precision`** (on `user_book_reads`) — **`1` = day, `2` = month (stored as the 1st), `3` = year
  (stored as 1 January), `0` = no date.** Observed in live data, not confirmed by Hardcover; mapped in one
  place, `DatePrecision.fromCode` (`:core:domain`).

## Platform seams from the foundation

Three non-visual seams are **not** app-local — they come from `nl.rhaydus:core-platform` and
`nl.rhaydus:offline-sync`. Reach for these rather than re-deriving them:

- **Connectivity** — `nl.rhaydus.platform.NetworkAvailabilityProvider` (`isOnline: StateFlow<Boolean>`,
  `awaitOnline()`) plus the `NetworkAvailability` instant-check singleton, which `startAppServices` installs.
  `:core:connectivity`'s `platformModule` binds the foundation provider per platform; on jvm it is also bound as
  `AutoCloseable` so desktop shutdown stops the reachability poll loop. There is no app-local connectivity data
  source or repository.
- **Secure storage** — `nl.rhaydus.platform.SecureStorage`, a **keyed** `read`/`write`/`delete` store. Softcover
  keeps one credential in it, bound by `:core:auth`: a pasted API key under `"api_key"` or an OAuth token pair
  under `"oauth_credential"`, never both. A sign-in in progress keeps its PKCE verifier and `state` under
  `"pending_authorization"`, so it survives process death while the browser is open. On Android the browser
  returns through `softcover://oauth/callback`, which `MainActivity` hands to `OAuthRedirectReceiver`. On desktop the app constructs the namespaced `KSafe` and
  injects it: the OS secret store is user-scoped, so cross-app isolation is the caller's responsibility there
  (unlike Android's per-UID Keystore and iOS's per-bundle Keychain access group).
- **Offline write queue** — `nl.rhaydus.offlinesync.DefaultOfflineWriteDrainer` owns the drain loop, the
  online-triggered restart, the mutex, the poison cap and the in-drain backoff. The app supplies only what is
  genuinely its own: a `PendingWriteStore<P>` backed by Room (which is also the `WriteQueue<P>` — enqueue and
  drain-ops live on one type), a `replay` dispatch (`UserBookWriteReplay` / `ListWriteReplay`), a `hintKey`, and an
  `isTransient` classifier. `:core:domain`'s `UserBookWriteDrainer` / `ListWriteDrainer` are **named subinterfaces**
  of the foundation's generic `OfflineWriteDrainer`, because its two instantiations erase to one class and Koin
  could not otherwise tell them apart. The drain→fetch→reconcile composition and `preserveOwnedFields` stay
  app-side, in `OfflineUserBookSyncImpl`. Every user-book row write goes through `UserBookCacheGate`, which
  serialises writes against the refresh's merge and save and records each write made while a refresh is in
  flight; the reconcile re-applies those records, so a write made mid-refresh survives the stale server snapshot.
  Every user-book write with local state is **write-ahead**: `BooksRepositoryImpl.writeUserBook` appends its queue
  row before sending, and the send runs under the per-book `UserBookWriteLock` on the application scope, so it
  outlives the caller. Success removes exactly its own row; a transient error keeps it and restarts the retry
  drains; a rejection removes it and rolls the cache back. A write behind an older queued write of another kind
  stays queued. Replays (`UserBookWriteReplay`) take the same lock and skip rows that are no longer current, and
  the refresh keeps the owned fields of still-queued writes. Replays first fetch Hardcover's current state and
  finish a write it already applied as synced without sending, so at-least-once delivery stays idempotent. A
  same-kind write replaces an older queued one: if Hardcover rejects the newer, the older value is not re-queued
  and the server value wins on the next refresh. Lock order is drainer mutex, then book lock, then gate mutex;
  never drain or refresh inside the book lock.

## Local Storage

- **Room**: relational data (books, user books, editions) with migration support. The Room database,
  migrations, and **all** persisted entities + DAOs live in `:core:database` (not in the feature whose
  data source uses them — see the vertical-slice rule in module-structure.md).
- **DataStore**: simple key-value preferences (app settings, search history).
- **Ranked lists** live in the `ranked_books` / `ranked_list_meta` Room tables, keyed by a free-form `listKey`
  with a fetched-at stamp. Trending is cached per `TrendingPeriod`; `ObserveTrendingBooksUseCase` and
  `RefreshTrendingBooksUseCase` (`maxAge`) are the one source for Explore, Reading and the widget. Upcoming,
  recent and system vibes (recommendations, top picks) share the same tables under prefixed or named keys.
  Each system vibe's Hardcover title and description are stored with its ranking in `system_vibes`, and Explore
  and Library head their rails with them.
- **External navigation.** A surface outside the app (a widget) opens it through
  `ExternalNavigationRequest` (tab, book, book verdict, Focus Mode), encoded by `AppEntryPoint.intent` as a
  `softcover://open/...` URI whose wire names are never derived from enum names. `ExternalNavigationRequests`
  holds the one pending request as state; `BottomBarScreen` consumes tab and book requests and `RootScreen`
  Focus Mode. A tab or book request never pops Focus Mode: it applies underneath and shows once Focus Mode
  is left. Sign-out clears it. A screen pushed over the shell uses the same `OpenTab` request to reach a
  tab; the Stats Atlas pairs it with a `LibraryFilterRequests` tag request, which Library applies.
- Replacing all rows for a key (clear then insert) is one `@Transaction` DAO method, never two
  data-source calls.

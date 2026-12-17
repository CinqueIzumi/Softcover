# Module Structure Guidelines

The two-axes / tier model, what goes in `core` vs `feature` vs `orchestration`, cross-feature
navigation, the placing-a-new-thing decision flow, the review checklist, and the naming / folder
conventions are governed by the foundation
[`foundation/docs/architecture.md`](../../foundation/docs/architecture.md) (§1–3, §5, §8–10). Read it
first — it is the source of truth for how code is categorized, grouped, and placed across the Gradle
modules, and for the allowed dependency directions (`:app → :orchestration → :feature:* → :core:*`,
gated so the graph stays an acyclic DAG).

This file keeps only Softcover's concrete module roster and build setup.

## Current feature roster and tier

**Every feature is a leaf** — there are no sibling `feature → feature` edges, so `book_detail` and
`reading`, though they compose many concepts, import only `core` and need no separate T2 tier in
practice. T2 remains the *sanctioned position* for a future aggregator that genuinely must import
another feature's screen; `book_detail` is the canonical candidate for that slot.

| Tier | Features |
|------|----------|
| T1 (leaf) | `library`, `reading`, `explore`, `book_detail`, `lists`, `profile`, `scan`, `session`, `onboarding`, `settings`, `app_update`, `widget` |

Notes on features that are leaves only for their *screens*:

- `settings` is a T1 feature for its **screens** only — its shared value types, preference readers,
  and identity use cases belong in `core`, and its cross-feature orchestration belongs in T3.
- `profile` and `explore` keep their **screens** as features; their cross-feature **services** moved
  to `core:profile` / `core:book` (trending).
- `lists` is a T1 feature for its **CreateList surface** only (`CreateListUseCase` +
  `CreateListScreen`) — its repository and the operation use cases the rest of the app calls live in
  `core:lists`, and the shared list UI (`ChooseListsBottomSheet`, `ListMembership`) in
  `core:designsystem`. The remaining `* → lists` edges are `CreateListScreen` *navigation* imports,
  resolved by the foundation's navigation contract.
- `app_update` stays a feature (its Play-`AppUpdateManager` domain is the sanctioned `androidMain`
  exception), but its pure `AppUpdateState` and the `AppUpdateSimulator` and `ObserveAppUpdateStateUseCase` contracts live in
  `core:domain`.
- `widget` (the Glance home-screen widgets) is Android-only: all its code sits in `androidMain`, and it is
  wired from `:orchestration`'s `androidMain`, the edge through which its manifest receivers reach `:app`:
  `PlatformOrchestrationModule.android.kt` includes `widgetModule`, and `startPlatformAppServices` starts
  `WidgetRefresher`.
  - **State.** Per-instance settings live in Glance preferences behind `domain/repository` and use cases; the
    keys sit in `data/mapper` and are never renamed, so placed widgets keep their settings.
  - **Contract.** `HomeScreenWidgets` (`:core:presentation`) is what Settings reads: placed instances,
    `canPin`, `openSettings`, `requestPin`. The widget module implements it (`AndroidHomeScreenWidgets`);
    iOS and desktop bind `UnsupportedHomeScreenWidgets`.
  - **Refresh.** `WidgetRefresher` repaints every widget on debounced signals (theme, sign-in, the Reading
    and Want-to-Read shelves, lists, every trending period), and only while one is placed. A write to
    per-instance state reaches a live Glance session through its repository change flow, and an instance
    with no session through `WidgetRepainter`. Background repaints go through `BackgroundWidgetRenderer`, which
    pushes models without a Glance session; `WidgetRepainter` serves interactive repaints.
    `WidgetMaintenanceWorker` runs daily, plus a one-off repaint at the earliest Weekly Random pick expiry;
    `TrendingRefreshWorker` runs for the periods in use at the shortest placed
    cadence, network-constrained. `QuoteRefreshWorker` refetches the quotes daily while a Quote widget is
    placed, and once on placement and on sign-in; the quotes also feed a repaint signal.

`deadlines`, `personal`, and `connectivity` were kernels in disguise and are now `core` modules —
they are **not** features.

`session` is a small feature (a Focus-Mode overlay over the shared `ActiveSessionController`) but
**stays its own module**: it contributes an Android foreground `ReadingSessionService` and its manifest
entry, which is a genuine module boundary (manifests merge upward — see below), not presentation glue
that belongs in `:orchestration`.

## The module roster and build setup

The build is split into the following Gradle modules (see `settings.gradle.kts`). A module may depend
only on modules **below** its tier.

| Tier | Modules |
|------|---------|
| T3 app shell | `:app`, `:showcase` (the design-preset showcase app; depends on `:core:designsystem` and `:core:component` only) |
| T3 orchestration | `:orchestration` |
| T1 features | `:feature:{lists, profile, onboarding, explore, library, book_detail, reading, session, scan, settings, app_update, widget}` |
| T0 core | `:core:{domain, database, network, notification, preferences, auth, identity, book, lists, corpus, deadlines, personal, profile, connectivity, diagnostics, designsystem, component, uibinding, presentation, progresssheet}` |

### What each `core:*` module holds (Softcover roster)

| Module | Holds |
|--------|-------|
| `core:domain` | shared domain models, classification enums, config value types, cross-feature use-case **contracts** (`ResetUserDataUseCase`, `InitializeUserIdAndBooksUseCase`, `ReAuthenticateUseCase`, `RefreshLibraryUseCase`, `AppUpdateSimulator`, `ObserveAppUpdateStateUseCase`) whose impls live in orchestration |
| `core:book` | the book-operations service: `BooksRepository` + use cases every feature calls (incl. `GetTrendingBooksUseCase`) |
| `core:lists` | the list-operations service: `ListsRepository`, `ObserveListSummariesUseCase`, `AddBookToListUseCase`, `SetEditionAsOwnedUseCase` |
| `core:corpus` | the private-corpus service: the reader's device-only per-book data (book traits, the reader's copy, did-not-finish reasons, moods, mood moments and who recommended a book), repository + use cases, no screen |
| `core:deadlines` | the deadline-operations service: `BookDeadlineRepository`, `ObserveBookDeadlineUseCase`, `SetBookDeadlineUseCase` |
| `core:personal` | the reading-activity service (sessions, quotes) — no screen |
| `core:profile` | the profile-data service: Atlas and person-page records, plus what reading/book_detail consume (the screens stay in `feature:profile`) |
| `core:preferences` | `SettingsRepository`, `Get*AsFlowUseCase` readers, `AppSettingsDataStore`, the `CurrencyCatalog` behind `GetCurrenciesUseCase` |
| `core:auth` | the Hardcover credential: `CredentialRepository` (save, clear), the `AuthTokenProvider` implementation that refreshes an OAuth access token before it expires, the credential's `SecureStorage` home with the legacy key migration, the OAuth authorize, token and revoke calls, `SignInWithHardcoverUseCase` and the per-platform `AuthorizationLauncher` that opens the consent page |
| `core:identity` | `GetUserIdUseCase`, `GetUserIdAsFlowUseCase` |
| `core:connectivity` | offline write-queue / sync infra (contracts in `core:domain/connectivity`) |
| `core:diagnostics` | the on-device diagnostic log: the Kermit `DiagnosticLogWriter` installed through `AppLog`, the per-platform crash handlers, and the keep-log and share use cases Settings calls |
| `core:designsystem` | **Tokens and the system-bar seam.** Material 3 theme, editorial typography, the icon/illustration catalogs, modifiers, the bottom-chrome padding seam, shared-element scopes, and the Android system-bar seam (`presentation/systembar/`: `transparentSystemBarStyle`, `ApplySystemBarAppearance`), plus the build-time token exporter in the `jvmDesignPreset` source set (`.claude/rules/build-wiring.md` § Design preset tasks). Holds **zero project dependencies** — asserted by `checkModuleGraph`, with a scoped detekt `ForbiddenImport` closing the source-level half. See the three rows below for where its components live |
| `core:component` | The component library: every component the app renders, driven by a UI model. Depends on `core:designsystem` and nothing else — domain, data, DI, navigation and Apollo are build failures (`checkModuleGraph` for the dependency graph, a scoped detekt `ForbiddenImport` for the source). One directory per family, model + component + fixtures together: `badge/`, `bookcard/`, `button/`, `callout/`, `celebration/`, `chart/`, `chip/`, `chrome/`, `control/`, `cover/`, `deadline/`, `dialog/`, `divider/`, `document/`, `field/`, `header/`, `lists/`, `progress/`, `quote/`, `richtext/`, `selection/`, `share/`, `sheet/`, `snackbar/`, `state/`, `statistic/`, `topbar/`, `traits/`, `transition/`, `verdict/`, `yourcopy/`, `gallery/` so far. `share/` owns `LocalShareCardIoDispatcher`, which throws when unmounted. `transition/` owns `BookTransitionKey`, `BookTransitionElement` and the `bookTransitionKey` builder, the only minter of a key. It owns its own `composeResources` for the copy that belongs to a component rather than to a feature (the offline banner and offline screen say the same thing on every surface that shows them) |
| `core:uibinding` | Adapters mapping a domain model to the UI type that renders it, for mappings two or more consumers need. `api`-exposes both sides of every mapping — `core:domain`, `core:component`, `core:designsystem` — so a consumer sees the type it maps from and the type it maps to without re-declaring either. Residents: `ColorPalette.toSpinePalette()` (the reader's persisted spine colour as the design system's palette token) and `ThemeMode.toSchemeBrightness(systemInDark)` (the appearance preference as the design system's brightness token); the `ReviewDocument` ↔ `RichTextUiModel` pair, which is **bidirectional** because the verdict sheet is an editor and the edited model has to travel back out to be persisted; `ProgressUnit` ↔ `ProgressSheetTab` plus `Book.toProgressSheetUiModel()`; the two `List<BookList>` → `ChooseListsUiModel` entry points (single-book and bulk); and `Book.toVerdictSheetUiModel(context, review, cover)` with its `VerdictSheetContext` input (`verdict/`). The last three were promoted straight here rather than starting feature-local, because each landed with two consumers already (R6). Three more join it on the same grounds: `DeadlineProgress` → the badge / cover-overlay / summary-line models (`deadline/`), the three `LocalDate` → unreleased-badge mappers (`toCompactUnreleasedBadgeUiModel`, `toProminentUnreleasedBadgeUiModel`, `toFeaturedUnreleasedBadgeUiModel`; `release/`), and the two neutral date formatters `formatCompactDate` / `formatLongDate` (`date/`) — the latter named for the shape they render rather than for releases, since the roadmap's "Last updated" footer is a non-release consumer. `bookStatsLine(releaseYear, usersCount, rating)` (`book/`) builds the "year · N readers · ★ rating" supporting line Library's large rows render; Explore's search rows draw the same line and are its second consumer. `Book.transitionKey(element, surface)` (`book/`) delegates to the `bookTransitionKey` builder in `core:component`. Beside it, `BookCardTextFormats.kt` holds the card text every `BookCard` mapper shares: `byline` ("By X"), `ratingPart` (the rating label with its spoken description) and the uppercase `seriesEyebrow`; the neutral `percentLabel` ("42%") sits in `format/`, shared by card, chart and progress mappers. `money/` holds `PriceLabel` and `CurrencyRows` (the currency list as sheet rows), shared by book detail, Settings and the Atlas. `acquisition/` and `didnotfinish/` hold the where-you-got-it and did-not-finish reason labels; `traits/` the pace and writing labels shared by book detail and the Atlas. `session/` holds `endSessionSheetScaffold` and `ConfirmedPause` |
| `core:presentation` | The non-component residents evicted from `core:designsystem`: the cross-tier contracts whose impls live in orchestration (`AppNavigator`, `AppEntryPoint`, `BookDetailPresenter`, `CreateListPresenter`, `ActiveSessionController` (with its `activeSessionBookId` / `stopSessionThen` helpers), `SessionAuthenticator`, `ReadingSessionLauncher`), the nav destinations (`ScreenDestination`, `TabDestination`, `BookInitialCover`, `LibraryFilterRequests`), `LibraryTab` (with `inLibraryTabOrder`, the Library tab-order rule), API-error mapping (`toUserMessage` / `onApiFailure`), `SplashState` / `ReAuthState`, `BookDetailPrefetcher` (with `rememberPrefetchingBookCardEventHandler`, the card-event handler that prefetches on press), the app-update composition locals, the reader's appearance preference as composition state (`LocalThemeConfiguration`), the `DebugRoutesContent` seam, `UndoableBookRemover` (the Undo-snackbar window shared by every remove-from-library entry point), `LocalCoverImagePersister` / `ProvideCoverImagePersister` and `ProvideShareCardIoDispatcher` (each mounted once in `App.kt`), and `presentationModule` — the app's one Koin module below the feature tier, which also binds `core:component`'s `OfflineCopy` to `ResourceOfflineCopy` (the component library cannot use DI). `api`-depends on `core:domain` and `core:component` (the latter for `ActiveSession`'s `CoverUiModel` and for the cover-persister seam); `implementation` on `core:book`. **Not** on `core:designsystem` |
| `core:progresssheet` | The update-progress sheet's screen logic, shared by every screen that shows the sheet: `ProgressSheetSlice` (the feeds that keep the sheet current, plus tab, draft, backdate, submit and dismiss handling), `ProgressSheetState`, `ProgressEntry` and the `ProgressSheetHost` seam a TOAD screen implements to record the write; beside it `MoodMomentSheetSlice` and its `MoodMomentSheetHost` seam for the mood asked after a progress update. Both slices' constructors are `internal`, so `core:preferences` and `core:corpus` stay `implementation` edges |
| `core:network` | Apollo client, interceptors, `safeQuery` / `safeMutation`, and the plain-HTTP seam `safeGetText` |
| `core:database` | Room database, migrations, **all** persisted entities + DAOs (incl. those a feature's data source uses) |

### The UI stack — target shape

Four `core` modules split the UI stack by role, each tier `core` so `tierOf()` in the root build
classifies all four from their path:

- `core:designsystem` — tokens only: theme, color roles, editorial typography, shape, spacing, motion,
  the icon catalog, illustrations, modifiers, shared-element transition scopes. Zero project
  dependencies (G2).
- `core:component` — the component library: every component, its UI model and its preview fixtures.
  Depends on `core:designsystem` only; domain, data-area modules, Koin, Voyager and Apollo are gated
  bans (G1).
- `core:uibinding` — adapters mapping a domain model to the UI model that renders it, for mappings two
  or more consumers need. `api`-depends on `core:component` + `core:designsystem` + `core:domain`, so a
  consuming feature sees both sides of a mapping without re-declaring them.
- `core:presentation` — the non-component residents: navigation contracts, session controllers,
  API-error mapping, splash/re-auth state, the book-detail prefetcher, the cover-persister seam, and
  `presentationModule`. `api`-depends on `core:domain` and `core:component`; `implementation` on
  `core:book`. Not on `core:designsystem`.

### `:core:component` package layout

One directory per family. Model, component, and preview fixtures live together. **`+` = landed,
`·` = planned.** Kept in step with `GalleryFamily` (`gallery/GalleryFamily.kt`), whose KDoc points back
here.

```
component/
+ badge/       Badge  BadgeUiModel/Tone/Size/Colors/Dimensions
+              CoverOverlay(+UiModel, +Corner)
+ button/      PillButton  PillButtonUiModel  PillButtonEvent  PillButtonContent/Tone/Size
+ callout/     Banner  BannerUiModel  BannerVariant  BannerEvent
+              Callout  CalloutUiModel  CalloutVariant  CalloutActionUiModel  CalloutEvent
+ celebration/ MarkAsReadBurst  MarkAsReadBurstScale
+ chip/        Chip  ChipUiModel  ChipEvent
+ chrome/      ChromeIconButton  overMediaIconButtonColors
+ control/     ThemePreviewTile  ColorPalettePreviewTile  PreviewTile
+              ThemeTilePainting
+              Toggle  ToggleUiModel/Variant/Event  ToggleRowVariant
+              SegmentedControl  SegmentedControlUiModel/Variant/Event
+ cover/       Cover  CoverUiModel  CoverVariant  CoverSource
+              CoverlessTitleCover  MonogramCoverMetrics
+ deadline/    DeadlineSummaryLine(+UiModel, +Tone)
+ divider/     Divider  VerticalDivider  DividerInk  DividerCenter
+ field/       TextField  TextFieldUiModel/Variant/Keyboard/Event/Error
+ gallery/     GalleryRegistry  GalleryEntry  GalleryFamily
+              GalleryFixture  UiModelPreviews
+ header/      SectionHeader  PageMasthead  PageMastheadSubtitle
+              MastheadRefreshAction(+UiModel, +Event)
+ layout/      DesktopScrollPage  (jvmMain; slot container, no UI model)
+ lists/       ChooseListsBottomSheet  ChooseListsUiModel/RowUiModel
+              ChooseListsEvent  ListMembership
+ person/      PersonRow(+UiModel, +Event)  PersonForm(+UiModel, +Event, +Group)  PersonAvatar
+ progress/    UpdateProgressBottomSheet  ProgressSheetUiModel
+              ProgressSheetEvent  ProgressSheetTab  ProgressSheetMedium
+              ProgressBar  WhenReadUiModel
+ quote/       QuoteCard(+UiModel, +Event)  QuoteSheet(+UiModel, +Event)
+              QuotePositionTab  QuotePrivacyOption
+ richtext/    RichText  RichTextUiModel  RichTextRun/Mark/Paragraph
+              RichTextEditing  RichTextEditorBuffer
+ selection/   SelectionMark  SelectionMarkBackdrop
+ share/       ShareCard  ShareCardUiModel
+              one file per card body (Book and ReadingUpdate share one)
+ sheet/       AdaptiveModalSheet  LoadingSheet  LoadingSheetUiModel  LoadingSheetEvent
+ snackbar/    SoftcoverSnackbarHost  SnackbarHostRegistry  LocalSnackbarHostLevel
+              SheetScaffold(+UiModel, +Event, +Layout)  SheetHeaderUiModel/Trailing
+              SheetFooterUiModel/Button/Layout  SheetRowUiModel, SheetRowEvent
+              SheetRowGroup(+UiModel), which owns selectableGroup() for the radio rows
+              SheetActionRow(+UiModel)  SheetFooterEmphasis  SheetModel  SheetSession
+ sidebar/     Sidebar  SidebarUiModel  SidebarSectionUiModel  SidebarRowUiModel/Variant  SidebarEvent
+ state/       EmptyState(+UiModel, +Variant, +Event)
+              · ErrorState
+ chart/       ChartTone  RankedBars(+UiModel, +BarUiModel)
+              ProportionChart(+UiModel, +Variant, +ChartSliceUiModel)
+              ColumnChart(+UiModel)  ColumnUiModel
+              YearGrid(+UiModel, +MonthUiModel, +Cell, +Step, +Event)
+ statistic/   StatNumber  StatNumberUiModel  StatNumberFormat
+              StatTile(+UiModel, +Variant)
+ text/        SoftcoverText   FadeThroughText
+ topbar/      TopBar  TopBarUiModel/Event/Surface
+              SearchTopBar(+UiModel, +Event)   EditorialTopBar(+UiModel, +Event)
+ traits/      HowItReadBlock  HowItReadBlockUiModel/Event  HowItReadRowUiModel
+              HowItReadSheet  HowItReadSheetUiModel/Event
+ yourcopy/    YourCopyPanel  YourCopyPanelUiModel/Event  YourCopyRowUiModel  YourCopyValue/Trailing
+ verdict/     VerdictBlock  VerdictBlockUiModel/Event
+              VerdictSheet  VerdictSheetUiModel/Event
· bookcard/    BookCard  BookCardUiModel/Variant/Content/Decorations
·              BookCardEvent  BookCardKey                                    S7
·              BookCardRail(+UiModel, +Event)
· mood/        MoodTile  MoodTileUiModel/Event/Ink       S7
· row/         ListRow  ListRowUiModel                                       S6
```

**No `*Previews.kt` third file.** Fixtures live on the model's companion via `UiModelPreviews<T>`
(`:core:component/gallery/`), so forgetting one is a compile error rather than a missing file.

**The gallery registry is data.** `:core:component/gallery/` holds no screen; the `:showcase` app and the
design-preset renders read it.

The `core` tier holds two **kinds** of module, and a new one should land deliberately in one bucket:

- **Domain-area data modules** — `core:{book, lists, corpus, deadlines, personal, profile, identity,
  preferences}`: a repository + use cases (+ data sources/mappers) for one area. These carry a feature's
  data/use-case layer, so depending on one is normal but **re-exporting one is not**: a module must
  `implementation`-depend on them, never `api`, unless the edge is on the allowlist in the
  `checkModuleGraph` task. That api-visibility rule is what stops a UI/infra module from quietly becoming
  a god-module (the way `:core:designsystem` once `api`-exported half the app).
- **Infra / contract modules** — `core:{domain, database, network, notification, connectivity,
  designsystem, presentation, component, uibinding, progresssheet}`: cross-cutting plumbing (Apollo,
  Room, DI/UI primitives, shared UI logic, sync) and the shared kernel (`core:domain`). They may
  `api`-expose their own surface (and `core:domain` types) as needed — **except** `core:{component, presentation, uibinding}`, which
  sit under the same api-visibility sign-off as the data modules above. They are big public surfaces
  (a whole component library; every navigation and session contract), so re-exporting one has the same
  god-module effect that rule exists to prevent. `core:domain` and `core:designsystem` deliberately
  stay outside it: domain is a dependency-free contract module, and designsystem is a leaf once S4
  finishes.

  A `:core:uibinding` → `:core:<data>` edge is **pre-approved** in `allowedApiDataEdges` for a shared
  mapper that genuinely needs a data-area type (e.g. `:core:book`'s `IsbnEditionMatch` /
  `CreatedBook`) — write the allowlist row when the edge exists, not speculatively.

  `core:progresssheet` is the shared-UI-plumbing member of this bucket, beside `core:presentation`. Its
  two `api` edges, to `core:component` and `core:uibinding`, are allowlisted because its host contract
  names their types.

### The vertical-slice rule (Softcover concretization)

A `core:<concept>` operations module owns only the **repository + use cases** (and its data
sources/mappers). Its **domain models** live in `core:domain`; its **Room entities + DAOs** live in
`core:database` (the single `@Database` must see every entity, and `BookDao` SQL-joins across them);
any remote payloads go through `core:network` (Apollo). So `core:deadlines` =
`BookDeadlineRepository` + use cases; `BookDeadline` is in `core:domain`;
`BookDeadlineEntity` / `BookDeadlineDao` are in `core:database`. Do **not** try to make a concept
module self-contained with its own models/entities — that breaks the shared model tier and the single
Room DB.

### Build wiring conventions

- **An absence gate lands with the deletion that empties it.** A dependency edge or an allowlist row
  that exists only because some code still needs it gets removed in the same commit as the code that
  stops needing it, never a commit scheduled later — an empty allowance is indistinguishable from a
  forgotten one until something is written to it.
- **Convention plugins** in `build-logic/` keep module build files uniform. Apply the smallest set:
  - `softcover.android.room` — `:core:database` only.
  - `softcover.android.apollo` — `:core:network` only.
  - `rhaydus.kmp.library` (foundation) — the base for every `:core:*` / `:feature:*` /
    `:orchestration` library module: KMP targets, SDK/JDK, the shared coroutines/Koin runtime and the
    JUnit5/Kotest/MockK/Turbine test stack.
  - `rhaydus.kmp.compose` — on top of `rhaydus.kmp.library` for UI modules; it includes the Compose stability
    gate.
  - `:app` is the lone `com.android.application` and stays Android-only (it owns build-type-conditional
    wiring). Because it is the **only** module with build types — the KMP Android library plugin
    produces a single variant — it is also where **debug-only UI** lives: `src/debug/` holds the
    motion / share-card / routes debug screens plus the `DebugRoutesContent` binding that reveals
    them, on `debugImplementation` so none of it reaches a release binary. The same code in a library
    module shipped in release even when its binding was stripped. It cannot live beside the Settings
    surface that reveals it, because `:app → :feature:*` is not an allowed edge. Its detekt coverage
    is explicit: `detektDebug` / `detektRelease` read `src/main` plus that variant's own source set
    (never both — the two `debugRoutesModule` declarations share an FQN).

  Do **not** re-declare what a convention plugin already provides, and do **not** enable
  `buildConfig` / `room` / `ksp` in a feature (Room/Apollo are core-only).
- **Each module declares the `project(":core:x")` deps its own code imports** — never rely on a
  transitive dep. A module whose *public API* exposes a type from a library (e.g. `:core:designsystem`
  returning a coil `ImageRequest`) declares that library `api`; all other deps are `implementation`.
  Gated by the `dependency-analysis` plugin (`./gradlew buildHealth`); the convention-plugin bundle is
  excluded from the check.
- **Manifests merge upward.** Library modules contribute components via their own
  `src/main/AndroidManifest.xml` (`:orchestration` the launcher `MainActivity`, `:feature:session` the
  `ReadingSessionService`); `:app` owns the `<application>` element, permissions, FileProvider, and
  launcher icons. Shared resources (strings, drawables, `Theme.Softcover`) live in `:core:designsystem`;
  two other modules own resources of their own, and both are deliberate rather than drift —
  `:core:component` holds the copy that belongs to a *component* rather than to a feature (the offline
  banner and offline screen say the same thing on every surface), and `:feature:settings` bundles the
  build-time `ROADMAP.md` fallback. All three must carry `androidResources.enable = true` (see the gate
  below).
- **Keep rules live in the owning module.** A class reached by name keeps itself through
  `src/<sourceSet>/keepRules/*.keep` in the module that owns it, as consumer rules; `:app` holds only its
  line-table rule. See [`r8.md`](r8.md).
- **Koin:** each module owns one `module { }` that declares its own dependencies via `includes(...)`
  (the sibling modules whose bindings it `get()`s, plus its platform `expect`/`actual` module). The
  composition root `orchestrationModule` `includes(...)` the whole graph, so `softcoverModules` is just
  `listOf(orchestrationModule)` — order-independent, not a hand-sequenced list. `:app` starts Koin with
  `modules(softcoverModules + appModule)`. The whole-graph wiring is guarded by a Koin `verify()`
  test (`orchestration` `SoftcoverModulesVerificationTest`): every binding's constructor deps must be
  resolvable across the aggregate (externally-supplied types are listed in its `extraTypes`).

  **Naming:** a module's `module { }` val is `<moduleName>Module` (e.g. `bookModule`, `readingModule`);
  a feature whose name collides with a `core` module of the same name uses `<feature>ScreenModule` for
  its presentation DI (`profileScreenModule`, `listsScreenModule`) so the two are distinguishable. The
  two infra modules named for their tech rather than their path — `dispatcherModule` (`core:domain`) and
  `apolloModule` (`core:network`) — are deliberate.
- The tier rules and the **api-visibility** rule are **enforced automatically** by the
  `checkModuleGraph` Gradle task (wired into `check`): it derives each module's tier from its path and
  fails the build on any `project(...)` dependency pointing sideways or upward, and on any
  `api(project(...))` edge into the `dataAreaModules` set that is not on the task's explicit allowlist (§10).
  It also fails on a **wrong-direction** edge inside the UI stack (`core:designsystem` depending on
  `core:{component, uibinding, presentation}`) and on any breach of the component library's own
  dependency ban. Every one of those rules has been verified by deliberately introducing a violation
  and watching it fail — an ungated task is indistinguishable from a passing one until you try it.
- **A module that owns Compose Multiplatform resources must enable Android resources.** Setting
  `packageOfResClass` in a `compose.resources { }` block gives the module a generated `Res` accessor and
  compiles cleanly, but on Android CMP resources ship as **assets**, and the KMP Android library plugin
  keeps those off by default. Without `androidResources.enable = true` in the module's `androidLibrary`
  block, nothing is packaged into the APK and the first read throws `MissingResourceException` **at
  runtime** — no compile, lint, detekt, `projectHealth` or `checkModuleGraph` failure, because nothing in
  the source or the dependency graph is wrong.

  Enforced by the `checkResourcePackaging` Gradle task (wired into `check`), which fails any module whose
  resource package is declared while the flag is off. It is a gate rather than a convention because the
  convention failed twice and both were found by accident: `:core:component`'s offline-banner copy
  crashed the app on launch on a device with no network, and `:feature:settings`' bundled `ROADMAP.md`
  fallback had never worked on Android at all — it is read only before the first live fetch lands, so a
  warm cache never touches it. The discriminator is `packageOfResClass`, not a `composeResources/`
  directory on disk, so it also covers the `customDirectory` case (`:feature:settings` has no such
  directory). Verified the same way as the rules above.
- **No main source file in a covered module or `presentation` package exceeds 600 lines.** The limit covers
  every `.kt` file under a `presentation` package in `main` or any `*Main` source set (never tests), and every
  main source file in every module except `:core:database` and `:core:book`. An agent cannot read a larger
  file in one call, so it pages through the file and re-reads it. Split a growing screen one section
  composable per file under `…presentation.screen.section`. Enforced by the foundation `rhaydus.file-size` gate
  (`checkFileSize`, wired into `check`), which lists each offender with its line count. There is no baseline
  and no exemption list.

### Kotlin Multiplatform

The KMP migration is in place: the `domain` / `data` / `presentation` package boundary inside each
module is the KMP source-set boundary (`commonMain` / `androidMain`), so Android-only types stay out
of `domain` packages. `:feature:app_update` (Play `AppUpdateManager`) is the one sanctioned exception
— its domain is inherently Android and stays `androidMain`. `:feature:scan` (CameraX),
`:core:notification` (WorkManager), and `:core:database` (Room) are likewise `androidMain`.

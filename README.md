# Softcover

A [Hardcover.app](https://hardcover.app/) client for **Android, iOS, and desktop** — track what you read, what you've read, and what's next.

A Kotlin Multiplatform app: domain, data, and UI are shared across all three platforms via Compose Multiplatform. Android targets 8.0+.

<a href="https://play.google.com/store/apps/details?id=nl.rhaydus.softcover"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="80"></a>

[![CI](https://github.com/CinqueIzumi/Softcover/actions/workflows/ci-full.yml/badge.svg)](https://github.com/CinqueIzumi/Softcover/actions/workflows/ci-full.yml)
[![codecov](https://codecov.io/gh/CinqueIzumi/Softcover/branch/main/graph/badge.svg)](https://codecov.io/gh/CinqueIzumi/Softcover)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.11.0-4285F4?logo=jetpackcompose&logoColor=white)](https://www.jetbrains.com/compose-multiplatform/)
[![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS%20%7C%20Desktop-3DDC84)](#running-the-apps)
[![Min SDK](https://img.shields.io/badge/min%20SDK-26-3DDC84?logo=android&logoColor=white)](https://developer.android.com/about/versions/oreo)
[![Last commit](https://img.shields.io/github/last-commit/CinqueIzumi/Softcover)](https://github.com/CinqueIzumi/Softcover/commits)
[![Code size](https://img.shields.io/github/languages/code-size/CinqueIzumi/Softcover)](https://github.com/CinqueIzumi/Softcover)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

---

## Table of Contents

- [Screenshots](#screenshots)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [Architecture](#architecture)
- [Getting Started](#getting-started)
- [Running the apps](#running-the-apps)
- [Roadmap](#roadmap)
- [Project Documentation](#project-documentation)
- [Star History](#star-history)
- [Disclaimer](#disclaimer)

---

## Screenshots

| Reading | Library | Book Details |
|:---:|:---:|:---:|
| ![Reading](screenshots/reading.png) | ![Library](screenshots/library.png) | ![Book Details](screenshots/book-detail.png) |
| **Explore** | **Reading Atlas** | **What you reach for** |
| ![Explore](screenshots/explore.png) | ![Reading Atlas](screenshots/profile-stats.png) | ![What you reach for](screenshots/profile-taste.png) |

<sub>The same shared UI runs on Android, iOS, and desktop from one codebase. More shots live in [`screenshots/`](screenshots/).</sub>

---

## Features

### Library
- Browse books organized by status — **Want to Read**, **Currently Reading**, **Paused**, **Read**, **Did Not Finish**, **Owned**.
- Add and remove books from your library, with an undo if you remove one by mistake.
- Mark editions as owned.
- Optionally **swipe between shelves** on mobile, with the neighbouring shelves peeking in from either side.
- See a book's deadline date and the pace it asks of you right on the shelf.
- **Filter the Library by tag**, your own or Hardcover's, to show only the books that carry a tag or to leave them out.
- Find a few recommended books on the Want to Read shelf while it is still nearly empty.
- Scroll a library of any size, even on low-memory phones: shelves load page by page.

### Reading
- See currently reading books and audiobooks at a glance.
- Track your **reading streak** — consecutive days with logged reading — shown as a strip on the Reading screen (computed in your local timezone).
- Track progress by page number or percentage for book editions.
- Track listening progress in `HH:MM:SS` or percentage for audiobook editions.
- Keep an eye on any deadline you've set — the date and the required pace sit alongside the book.
- See whether you are **ahead of or behind schedule** on a deadline, marked on the progress bar itself.
- Mark books as read in one tap, or **backdate** a progress update or a finish to a chosen past date and time.
- Get asked before a progress update that reaches the last page marks the book as read.
- Note **how the book is feeling** after a progress update, and build a record of its moods along the way.
- Fold the books you have put **on hold** away under their header to keep the screen to what you are reading now.
- On finishing a book, a **Verdict** sheet prompts for a rating and review while it's fresh, and holds on to an unsaved draft instead of closing on a stray swipe or tap.
- Start a distraction-free **focus mode** reading session that times your reading, with pause/resume/stop controls and inline page-progress editing.
- Start a session for any book on the **Also reading** shelf straight from its row.
- Resume an ongoing session from anywhere via a persistent session bar, backed by a foreground service.

### Explore
- Browse trending books on Hardcover.
- Open Explore on your Hardcover **Top Picks**, followed by a **Recommended for you** rail that leaves out what Top Picks already show, each headed by Hardcover's own title and description, and wave a pick away with *Not for me*.
- Hardcover prepares picks for readers who have none yet, and Explore says so while they are on their way.
- Pick up where you left off with an **Up next in your series** shelf for series you're partway through.
- Hide a suggestion you're not interested in — a single book or a whole series — and the series moves on to the next entry.
- Review everything you've hidden on the **Hidden suggestions** screen, recommended picks included, and unblock it to bring it back.
- Search the Hardcover catalogue by title and add or remove books directly from results.
- Scan a book's barcode to look it up by ISBN and add it to your library, with manual ISBN entry and a fallback flow for unknown ISBNs.
- Review and manage your search history.

### Book Details
- View title, author, description, ratings, release date, and page count or audiobook duration.
- Change reading status — Want to Read, Currently Reading, Paused, Read, Did Not Finish.
- **Start reading in one step** — go straight to Currently Reading from the book without picking a status first.
- Update reading or listening progress.
- Set a reading deadline with a required pages-per-day or minutes-per-day pace, and see a **reading-pace forecast** of when you'll finish, scoped to your current read-through.
- Look back on every read-through of a book in a **Your reads** section.
- Record **how it read** (plot or character, pace, writing) and **how it felt**, with the moods you reach for.
- Note **why you did not finish** a book when you set it aside.
- Keep the story of **your copy**: where you got it, what you paid and who recommended it.
- Read a long review of your own in place with *Show more*, and open the editor only when you want to change it.
- Save the **quotes** that stayed with you on the Yours tab, synced with Hardcover, and delete the ones you no longer want.
- Tag your books with a **tag editor** — category-clustered suggestions from your own tag vocabulary, a *see more* that unfurls a few more rows at a time rather than the whole list at once, and a spoiler toggle for revealing tags.
- Browse a book's community tags and its other tags, revealing a couple more lines with each *Show more*.
- Share a book as a card set over its blurred cover, choosing which tags and how much length to show.
- Page through a **Similar books** rail under the tags.
- Look the edition up on Kobo by title and author from **Find it**.
- Switch between book and audiobook editions.
- Reach every action on a book from one grouped **⋮** menu.

### Lists
- Create custom lists to organize your books, choosing whether each list is public or private, with duplicate-name detection.

### Profile
- View your profile and a **Your reading** summary: books, pages and reading days this year over a grid of the last 12 weeks.
- Open your **Reading Atlas**, an overview of findings with a page per chapter: genres, seasons and records, the year day by day, your ratings, how you read, your reviews and quotes, the books you did not finish, your reading list, recommenders and spending, and languages, publication decades and where your books came from.
- Scope the Atlas to the last 30 days, 6 months or 12 months, a single year or all time.
- Share your reading stats as a genre-led share card.
- Log out, behind a confirmation that says the books on this device are deleted.

### Settings
- Toggle between a floating and docked bottom navigation bar.
- Pick **Light**, **Dark**, **Dim** or follow the system, and choose a palette — Vellum, Ink, Foxed or Sea — each previewed before you commit.
- Follow the system's dynamic colour where the platform supports it.
- Show or hide the reading streak, and turn swiping between Library shelves on or off.
- Choose which statuses and lists appear as Library tabs, and drag them into the order you want.
- Choose your preferred date format.
- Set your **usual currency** for what you paid for a book.
- Decide on the **Reading** page whether finishing a book asks first, and whether the mood prompt follows a progress update.
- Keep the people who recommend books to you on a **People** page, each with their own record of what they passed along.
- Share a **diagnostic log** kept on your device when something goes wrong.
- Adjust the display scale on desktop to size text and UI to your screen.
- Stay current with in-app updates — Google Play prompts on Android, and a self-updater backed by GitHub releases on desktop.
- Read **What's new** for every release, see the public **Roadmap**, and find the app's details on the **About** page.
- See the home-screen widgets you've placed on a **Widgets** page, and tune each one from there.

### Home-screen widgets (Android)
- **Currently Reading** — your current book over a blurred cover backdrop, cycling through the shelf, with progress updates straight from the widget; laid out side by side when the widget is wide.
- **Trending** — Hardcover's trending top 10 per period, the 10 most-wanted books releasing in the next month, 3 months, 6 months or year, or the books released in the past week, month, 3 months or 6 months.
- **Random pick** — a book from your library to read next, laid out side by side when the widget is wide.
- **Quote of the day** — one of your saved quotes, autosized to fit the widget, over the cover and title of the edition it came from.

### Onboarding
- Connect your Hardcover account on first launch by **signing in with Hardcover** in your browser, after a short introductory walkthrough. No API token to copy and paste.

### Offline
- Keep browsing your library from the local cache when the connection drops, with a banner telling you you're offline and actions that can't work offline held back.
- Progress and library changes you make offline are queued and replayed automatically once you're back online.

---

## Tech Stack

#### Core
| Technology | Version | Purpose |
|---|---|---|
| [Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html) | 2.4.21 | Primary language, shared across Android/iOS/desktop |
| [Compose Multiplatform](https://www.jetbrains.com/compose-multiplatform/) | 1.11.0 | Declarative UI shared across all platforms (resolves to Jetpack Compose on Android) |
| [Material 3 (expressive)](https://m3.material.io/) | 1.11.0-alpha07 | Design system and theming (CMP expressive APIs) |
| [Android Gradle Plugin](https://developer.android.com/build) | 9.3.3 | Android build tooling |
| [Gradle (KTS)](https://gradle.org/) | 9.5.1 | Build system with version catalog |
| [KSP](https://github.com/google/ksp) | 2.3.12 | Kotlin Symbol Processing for Room (per-target) |
| [ktlint](https://pinterest.github.io/ktlint/) | 1.7.1 | Formatting engine driving the foundation ruleset — `ktlintFormat` autofix, `ktlintCheck` gate |
| [detekt](https://detekt.dev/) | 2.0.0-alpha.6 | Type-resolved static analysis, gated from zero (`styleCheck`) |
| [Dependency Analysis](https://github.com/autonomousapps/dependency-analysis-gradle-plugin) | 3.19.2 | Flags unused and misdeclared module dependencies |
| [Compose Stability Analyzer](https://github.com/skydoves/compose-stability-analyzer) | 0.9.0 | Per-module Compose stability baselines, gated by `stabilityCheck` |
| [Kover](https://github.com/Kotlin/kotlinx-kover) | 0.9.8 | Code-coverage reports, aggregated at the root for Codecov |

#### Foundation (`nl.rhaydus`, v0.5.0 — first-party shared libraries, built from the `foundation/` git submodule)
| Library | Purpose |
|---|---|
| `nl.rhaydus:toad` | TOAD presentation runtime — `ToadScreenModel`, `UiState` / `UiAction` / `UiEvent`, `Collector`, `ActionDependencies` |
| `nl.rhaydus:core-common` | Non-visual UI seams — `AppDispatchers`, time / date / number formatting |
| `nl.rhaydus:core-platform` | Platform seams — secure storage, connectivity provider, platform info |
| `nl.rhaydus:offline-sync` | Offline write queue — `PendingWriteStore`, drain policy, replay outcomes |
| `nl.rhaydus:designsystem-core` | Brand-agnostic Compose skeleton — theme scaffold (`RhaydusTheme`), layout primitives, modifiers, the button family, adaptive/desktop components, the `RhaydusIconResource` token |
| `nl.rhaydus:designsystem-editorial` | Editorial design language — the typography role contract + editorial components |
| `nl.rhaydus:designsystem-image` | Coil-based async image components |
| `nl.rhaydus:ktlint-rules` | Custom ktlint formatter (the auto-fixing layout rules) |
| `nl.rhaydus:detekt-rules` | Custom type-resolved detekt ruleset + the shared detekt baseline config |
| `nl.rhaydus:konsist-rules` | Konsist assertions for declaration and architecture rules |

Softcover keeps only its brand layer (tokens, the `SoftcoverIcon` catalog, brand components like `Cover`) on top. See [`foundation/docs/CAPABILITIES.md`](foundation/docs/CAPABILITIES.md).

#### Data & Networking
| Technology | Version | Purpose |
|---|---|---|
| [Apollo](https://www.apollographql.com/docs/kotlin) | 5.0.0 | Multiplatform GraphQL API client |
| [Apollo Normalized Cache](https://github.com/apollographql/apollo-kotlin-normalized-cache) | 1.0.5 | Normalized in-memory GraphQL cache — cache-first reads and list→detail redirects |
| [Room](https://developer.android.com/jetpack/androidx/releases/room) | 2.7.2 | Local database for caching books (KMP, bundled SQLite driver) |
| [Paging](https://developer.android.com/jetpack/androidx/releases/paging) | 3.5.3 | Multiplatform paging of library-sized Room queries into Compose lists |
| [DataStore](https://developer.android.com/jetpack/androidx/releases/datastore) | 1.2.1 | Key-value storage for settings and search history (okio-backed) |
| [okio](https://square.github.io/okio/) | 3.9.1 | Multiplatform file I/O |
| [kotlinx-serialization](https://github.com/Kotlin/kotlinx.serialization) | 1.9.0 | JSON serialization |
| [kotlinx-datetime](https://github.com/Kotlin/kotlinx-datetime) | 0.7.1 | Multiplatform date/time |

#### App Architecture
| Technology | Version | Purpose |
|---|---|---|
| [Voyager](https://voyager.adriel.cafe/) | 1.1.0-beta02 | Screen navigation and state holder models |
| [Navigation Event](https://developer.android.com/jetpack/androidx/releases/navigationevent) | 1.0.1 | Multiplatform back-gesture handling (`NavigationBackHandler`, supersedes the deprecated CMP `BackHandler`) |
| [Koin](https://insert-koin.io/docs/setup/koin/) | 3.5.3 | Dependency injection |
| [Coroutines](https://github.com/Kotlin/kotlinx.coroutines) | 1.10.2 | Asynchronous and reactive flows |
| [kotlinx-collections-immutable](https://github.com/Kotlin/kotlinx.collections.immutable) | 0.4.0 | Immutable collections that keep Compose UI models stable |
| [Coil](https://github.com/coil-kt/coil) | 3.2.0 | Multiplatform image loading (OkHttp fetcher on Android/desktop, Ktor on iOS) |
| [Reorderable](https://github.com/Calvin-LL/Reorderable) | 2.4.3 | Drag-and-drop list reordering |
| [Kermit](https://kermit.touchlab.co/) | 2.0.6 | Multiplatform logging (via the `AppLog` facade) |

#### Per-platform
| Technology | Version | Platform | Purpose |
|---|---|---|---|
| [CameraX](https://developer.android.com/training/camerax) + [ML Kit](https://developers.google.com/ml-kit/vision/barcode-scanning) | 1.4.2 / 17.3.0 | Android | Camera preview + on-device ISBN barcode decoding |
| [Play In-App Updates](https://developer.android.com/guide/playcore/in-app-updates) | 2.1.0 | Android | In-app update prompts |
| [WorkManager](https://developer.android.com/jetpack/androidx/releases/work) | 2.10.1 | Android | Background work scheduling |
| [Glance](https://developer.android.com/develop/ui/compose/glance) | 1.2.0 | Android | Home-screen widgets |
| [Ktor](https://ktor.io/) | 3.1.0 | iOS | Coil's network engine (Darwin) |
| [KSafe](https://github.com/ioannisa/KSafe) | 2.1.2 | Desktop | API-key storage in the OS secret store |
| [Compose Desktop](https://www.jetbrains.com/compose-multiplatform/) | 1.11.0 | Desktop | Window + native distribution packaging |

#### Testing
| Technology | Version | Purpose |
|---|---|---|
| [JUnit 5](https://junit.org/junit5/) | 5.11.4 | Unit test runner (Jupiter API, engine, params) |
| [MockK](https://mockk.io/) | 1.13.17 | Mocking library for Kotlin |
| [Kotest](https://kotest.io/) | 5.9.1 | Fluent assertions (`shouldBe`, etc.) |
| [kotlinx-coroutines-test](https://github.com/Kotlin/kotlinx.coroutines/tree/master/kotlinx-coroutines-test) | 1.10.2 | Coroutine test utilities (`runTest`) |
| [Turbine](https://github.com/cashapp/turbine) | 1.2.0 | Testing library for Kotlin `Flow` |
| [Robolectric](https://robolectric.org/) | 4.17 | JVM Android runtime for the `:showcase` render runner |
| [Roborazzi](https://github.com/takahirom/roborazzi) | 1.76.0 | Renders every component gallery fixture to PNG in `:showcase` |

#### Platforms
- **Android:** min SDK 26 (Android 8.0), target SDK 37, Java 11
- **iOS:** `iosArm64` + `iosSimulatorArm64` (shared `OrchestrationKit` framework, Xcode shell in `iosApp/`)
- **Desktop (JVM):** Compose Desktop application (`:desktopApp`), JDK 17

---

## Architecture

Softcover follows **Clean Architecture** as a multi-module Gradle build with a strict tier DAG: `:app` (platform shell) → `:orchestration` (nav host + cross-feature use cases) → `:feature:*` → `:core:*`. A feature module never depends on a sibling feature; the boundary is enforced at build time by a custom `checkModuleGraph` gate. The full layering and the TOAD state-management framework are documented in [docs/reference/architecture.md](docs/reference/architecture.md) and [docs/reference/module-structure.md](docs/reference/module-structure.md).

### State flow (TOAD)

Every screen is driven by **TOAD**, the foundation's presentation framework (`nl.rhaydus:toad`) built on Voyager's `ScreenModel`. Interactions flow one way: a `UiAction` runs against use cases (resolved via `ActionDependencies`), the result is written with `setState()`, and the immutable `UiState` re-emits on a `StateFlow` to recompose the UI. One-time effects (navigation, snackbars) go out as `UiEvent`s on a `Channel`; reactive data is fed in by per-feature `Collector`s.

```mermaid
flowchart LR
    UI["Composable screen"] -->|UiAction| SM["ScreenModel"]
    SM -->|"execute() via ActionDependencies"| UC["Use cases"]
    UC --> Repo["Repository"]
    Repo --> UC
    UC -->|"setState()"| State[("UiState · StateFlow")]
    State -->|recompose| UI
    SM -.->|"UiEvent · Channel"| UI
```

---

## Getting Started

### Prerequisites
- Android Studio (latest stable) — for Android
- Any JDK can launch Gradle; the Gradle daemon is pinned to JDK 17 (`gradle/gradle-daemon-jvm.properties`) and auto-provisioned
- Xcode (latest stable) — for iOS (macOS only)
- A Hardcover.app account and API token

### Build & Run
The foundation lives in a git submodule, so clone with submodules (or fetch them in an existing clone):
```bash
git clone --recurse-submodules <repo-url>
git submodule update --init      # existing clone
```

```bash
./gradlew assembleDebug          # Build a debug APK
./gradlew assembleRelease        # Build a release APK
./gradlew test                   # Run :app / :desktopApp / :konsist unit tests only
./gradlew testAndroidHostTest --continue   # Run the KMP module unit tests
./gradlew :app:test              # Run unit tests for the app module
./gradlew :smoketest:pixelApi36MinifiedAndroidTest   # Device suite on the R8-minified app (managed emulator)
./gradlew lint                   # Run Android Lint
```

---

## Running the apps

Softcover shares a single Kotlin Multiplatform codebase across **Android**, **iOS**, and **desktop (JVM)**. The shared backend (domain, data, and Compose UI) lives in `:core:*` / `:feature:*` / `:orchestration`; each platform has a thin entry point — `:app` (Android), `iosApp/` (iOS), and `:desktopApp` (desktop). On first launch, each platform stores your Hardcover API token in its own secure store (Android Keystore, iOS Keychain, or the desktop OS keychain).

### Android (`:app`)
The simplest path is **Android Studio**: open the project, select the `app` run configuration and a device/emulator, and Run.

From the command line (a connected device or running emulator is required):
```bash
./gradlew :app:installDebug      # build, install, then launch from the app icon
./gradlew :app:assembleDebug     # build only → app/build/outputs/apk/debug/app-debug.apk
```

### Desktop (JVM) (`:desktopApp`)
Run directly from source:
```bash
./gradlew :desktopApp:run
```
Or build a native installer for the current OS (`.dmg` on macOS, `.msi` on Windows, `.deb` on Linux):
```bash
./gradlew :desktopApp:packageDistributionForCurrentOS   # → desktopApp/build/compose/binaries/
```

### iOS (`iosApp/`)
iOS is driven by **Xcode** — Gradle only builds the shared `OrchestrationKit` framework, which the Xcode build invokes automatically:
```bash
open iosApp/iosApp.xcodeproj
```
Select a simulator or device and Run. Running on a **physical device** requires code-signing setup — see [iosApp/README.md](iosApp/README.md). If Xcode can't locate the toolchain, point it at the full Xcode install:
```bash
sudo xcode-select -s /Applications/Xcode.app/Contents/Developer
```

---

## Roadmap

Softcover is being actively redesigned. **What's coming, by version, lives in [ROADMAP.md](ROADMAP.md)** — the public, user-facing roadmap (also viewable inside the app). That file is generated from the open [GitHub milestones](https://github.com/CinqueIzumi/Softcover/milestones), which are the single source of truth for planned work: one issue per unit of work, one milestone per release.

---

## Project Documentation

| Document | Purpose |
|---|---|
| [docs/reference/architecture.md](docs/reference/architecture.md) | Clean Architecture layout and the TOAD state-management framework |
| [docs/reference/module-structure.md](docs/reference/module-structure.md) | Module tiers, allowed dependency directions, and where new code belongs |
| [docs/reference/design-system.md](docs/reference/design-system.md) | Color roles, editorial typography, layout primitives, components, and patterns |
| [docs/reference/code-style.md](docs/reference/code-style.md) | Naming, layout, and whitespace conventions |
| [foundation/docs/](foundation/docs/CAPABILITIES.md) | The `nl.rhaydus` foundation conventions (architecture, TOAD, code style, design-system) + capabilities index — the source of truth the local docs defer to |
| [CHANGELOG.md](CHANGELOG.md) | Per-version release notes — the source for the in-app What's new page and each GitHub Release |
| [ROADMAP.md](ROADMAP.md) | Public, user-facing roadmap — generated from the open GitHub milestones; never hand-edited |
| [docs/working/](docs/working/) | Working notes — audits and reviews kept alongside the code (planned work lives in GitHub Issues) |
| [CLAUDE.md](CLAUDE.md) | Guidance for Claude Code when working in this repo |

---

## Star History

<a href="https://www.star-history.com/?repos=CinqueIzumi%2FSoftcover&type=date&legend=top-left">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=CinqueIzumi/Softcover&type=date&theme=dark&legend=top-left&sealed_token=Ta3_nkSq6R7CaCM9GtReog_-NKdEyWnyjToVdjT_RFZ-H9U1lR46Ae7x3FnkqRxRF6NxET7lIdSgSH2qFEFiegwJORNuP8JWdy1Uwtf9eBdFweGGqGT04w" />
    <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=CinqueIzumi/Softcover&type=date&legend=top-left&sealed_token=Ta3_nkSq6R7CaCM9GtReog_-NKdEyWnyjToVdjT_RFZ-H9U1lR46Ae7x3FnkqRxRF6NxET7lIdSgSH2qFEFiegwJORNuP8JWdy1Uwtf9eBdFweGGqGT04w" />
    <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=CinqueIzumi/Softcover&type=date&legend=top-left&sealed_token=Ta3_nkSq6R7CaCM9GtReog_-NKdEyWnyjToVdjT_RFZ-H9U1lR46Ae7x3FnkqRxRF6NxET7lIdSgSH2qFEFiegwJORNuP8JWdy1Uwtf9eBdFweGGqGT04w" />
  </picture>
</a>

---

## Disclaimer

This project is an independent, open-source application and is **not affiliated with, endorsed by, or sponsored by** [Hardcover.app](https://hardcover.app/).

Google Play and the Google Play logo are trademarks of Google LLC.
# Design System — Patterns

Screen behaviour and recipes that compose the components in `components.md`; grep the name, then open its
file under `patterns/`.

## Editorial

- [Editorial section](patterns/editorial.md#editorial-section) — the region opener.
- [Hero stat](patterns/editorial.md#hero-stat) — one oversize live-bound number.
- [Editable hero stat](patterns/editorial.md#editable-hero-stat) — a hero stat the reader edits.
- [Editorial quote](patterns/editorial.md#editorial-quote) — glyph-backed pull quote.
- [Standfirst](patterns/editorial.md#standfirst) — a book's one-line lead above its description.
- [Prose toggle](patterns/editorial.md#prose-toggle) — a sentence whose words are the control.
- [Rendered markdown document](patterns/editorial.md#rendered-markdown-document) — markdown block renderer.

## Book detail

- [Book-detail tag block](patterns/book-detail.md#book-detail-tag-block) — read-only grouped tags.
- [How it read](patterns/book-detail.md#how-it-read) — private survey on the Yours lens.
- [Your tags section](patterns/book-detail.md#your-tags-section) — the reader's own tags on the Yours lens.
- [Your copy](patterns/book-detail.md#your-copy) — where the reader got the book.
- [Recommended by](patterns/book-detail.md#recommended-by) — who passed the book along.
- [Tag editor sheet](patterns/book-detail.md#tag-editor-sheet) — add, suggest, remove tags.
- [Change edition sheet](patterns/book-detail.md#change-edition-sheet) — searchable edition picker.
- [Shelve control](patterns/book-detail.md#shelve-control) — Want to read / Reading / Read.
- [Lens toggle](patterns/book-detail.md#lens-toggle) — sticky switch between The Book and Yours.
- [Similar books](patterns/book-detail.md#similar-books) — rail on The Book lens.
- [Book-detail in-progress stat](patterns/book-detail.md#book-detail-in-progress-stat) — Reading hero stat.
- [Book-detail actions menu](patterns/book-detail.md#book-detail-actions-menu) — the top bar's grouped ⋮ menu.
- [Edition colophon line](patterns/book-detail.md#edition-colophon-line) — publisher, format, ISBN.
- [External-links strip](patterns/book-detail.md#external-links-strip-labeled-pills) — labelled pills to off-app lookups.
- [Verdict](patterns/book-detail.md#verdict-rating-and-review) — rating and review as one sheet and one block.
- [Verdict prompt](patterns/book-detail.md#verdict-prompt-open-on-finish) — verdict sheet on a genuine finish.
- [Spoiler reveal](patterns/book-detail.md#spoiler-reveal) — whole-review gate and inline-span reveal.

## Library

- [Masthead-as-shelf-switcher](patterns/library.md#masthead-as-shelf-switcher-library-mobile) — the title switches shelves.
- [Masthead control line](patterns/library.md#masthead-control-line) — sort, filter and select row.
- [Shelf neighbour rail](patterns/library.md#shelf-neighbour-rail-library-mobile) — previous and next shelf row.
- [Shelves sheet](patterns/library.md#shelves-sheet-library-mobile) — sheet form of the shelf switcher.
- [Arrange sheet](patterns/library.md#arrange-sheet) — sort and layout, draft then commit.
- [Filter sheet](patterns/library.md#filter-sheet) — faceted filter picker, draft then commit.
- [Library layout model](patterns/library.md#library-layout-model) — layout chips to the saved layout.
- [Library cover grid and list row](patterns/library.md#library-cover-grid-and-list-row) — the shelf's `BookCard` cells.

## Library editing modes

- [Bulk-select mode](patterns/library-editing.md#bulk-select-mode) — multi-select under a header.
- [Undoable removal](patterns/library-editing.md#undoable-removal) — remove now, delete after Undo.
- [Rearrange mode and drag-to-reorder](patterns/library-editing.md#rearrange-mode-and-drag-to-reorder) — opt-in drag on a positional sort.

## Reading

- [Backdate a logged action](patterns/reading.md#backdate-a-logged-action) — pill-plus-stepper backdating.
- [Reading-session peek bar](patterns/reading.md#reading-session-peek-bar) — live-timer bar.
- [Focus Mode](patterns/reading.md#focus-mode) — full-screen running session.
- [Streak strip](patterns/reading.md#streak-strip) — 21-day binary activity row.
- [Reading featured-hero card](patterns/reading.md#reading-featured-hero-card) — blurred-cover hero.
- [Reading secondary row](patterns/reading.md#reading-secondary-row) — the other books in progress.
- [Mark-as-read celebration](patterns/reading.md#mark-as-read-celebration) — one burst and haptic per finish.

## Settings

- [Main Settings menu](patterns/settings.md#main-settings-menu-mobile) — flat icon-tile row groups.
- [Settings rows](patterns/settings.md#settings-rows) — menu and choice row anatomy.
- [Desktop settings master-detail](patterns/settings.md#desktop-settings-master-detail) — sidebar and inline pane.
- [Theme picker](patterns/settings.md#theme-picker-preview-tiles) — Light / Dark / Dim / System tiles.
- [Spine-colour picker](patterns/settings.md#spine-colour-picker-the-featured-personalisation) — five palette tiles.
- [Appearance settings rows](patterns/settings.md#appearance-settings-rows-flat-hairline-separated) — flat sections of Appearance.
- [Desktop display scale](patterns/settings.md#desktop-display-scale) — UI-scale selector.
- [About screen body](patterns/settings.md#about-screen-body) — Credits, Source, Contact, version.
- [Library tabs reorderable row](patterns/settings.md#library-tabs-reorderable-row) — reorder and hide tabs.

## Widgets

- [Home-screen widgets](patterns/widgets.md) — Android Glance widgets and their settings.

## Explore & Profile

- [Profile screen](patterns/explore-profile.md#profile-screen) — section order.
- [Stats Atlas](patterns/explore-profile.md#stats-atlas) — an overview of findings and a page per numbered chapter.
- [Atlas recommenders and spending](patterns/explore-profile.md#atlas-recommenders-and-spending) — chapter 07.
- [Statistics charts](patterns/explore-profile.md#statistics-charts) — which chart each stat uses.
- [Person and People pages](patterns/explore-profile.md#person-and-people-pages) — recommenders.
- [Profile share sheet](patterns/explore-profile.md#profile-share-sheet) — share-card preview.
- [Log-out confirm sheet](patterns/explore-profile.md#log-out-confirm-sheet) — confirm gating Log out.
- [Title-page sheet](patterns/explore-profile.md#title-page-sheet-create-list) — centred naming sheet.
- [Browse-by-mood grid](patterns/explore-profile.md#browse-by-mood-grid) — two-column mood tiles.
- [Because-you-read genre picker](patterns/explore-profile.md#because-you-read-genre-picker) — genre anchor and sheet.
- [Search results pagination](patterns/explore-profile.md#search-results-pagination) — append on scroll, no total.
- [Explore search back ladder](patterns/explore-profile.md#explore-search-back-ladder-mobile) — back leaves search first.
- [Explore search Esc](patterns/explore-profile.md#explore-search-esc-desktop) — Esc clears an active search.

## Cross-cutting

- [List-detail two-pane](patterns/cross-cutting.md#list-detail-two-pane) — expanded-window list and detail panes.
- [Section footprint reserved while loading](patterns/cross-cutting.md#section-footprint-reserved-while-loading) — reserve or reveal.
- [Sheet host](patterns/cross-cutting.md#sheet-host) — one collector, one `SheetSession` writer.
- [Blocking loading sheet](patterns/cross-cutting.md#blocking-loading-sheet) — a long wait in an undismissable sheet.
- [App-shell navigation chrome](patterns/cross-cutting.md#app-shell-navigation-chrome) — bar, rail or sidebar by width.
- [Barcode scanner](patterns/cross-cutting.md#barcode-scanner) — camera ISBN scan with manual fallback.
- [Inline filter chip strip](patterns/cross-cutting.md#inline-filter-chip-strip) — chips scoping a grid or list.
- [Active-filter chip row](patterns/cross-cutting.md#active-filter-chip-row) — removable applied-filter chips.
- [Pace-nudge ribbon](patterns/cross-cutting.md#pace-nudge-ribbon) — dismissable nudge fused to its card.
- [Actionable inline banner](patterns/cross-cutting.md#actionable-inline-banner) — a nudge with one action.
- [Adaptive empty state](patterns/cross-cutting.md#adaptive-empty-state) — next-best content, never an empty panel.

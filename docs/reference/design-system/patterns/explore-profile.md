# Patterns — Explore & Profile

### Profile screen

- Top to bottom: the reader header; the "Your reading" summary card (books, pages and reading days this
  year, then "The last 12 weeks. You read on N of 84 days." over a `RecentDaysGrid`, both centred, the grid
  tinted like the year grid and not tappable, then an "Open your Reading Atlas" link; the whole card opens the
  Stats Atlas); the share entry row card; the account foot (tonal Log out over a "— · —" colophon). Profile
  holds no charts beyond the 12-week grid.

### Stats Atlas

- Pushed from Profile's summary card; an overview page and one page per chapter, never tabs. The overview,
  top to bottom: a `PageMasthead` ("Your reading record" / "Stats"); the scope row and its line; the opening
  tiles (hero "Pages read", the page's one `primary`-filled surface, over a full-width "Books" tile); the
  "In this atlas" contents. A chapter page: the scope row without its line, the chapter, then Previous /
  Next links between two `outlineVariant` rules (01 has no Previous, 08 no Next). Each chapter's copy,
  layout and thresholds follow the design artifact; the mappers hold them.
- Scope row: single-select `Tonal` chips with the `Eyebrow` face, "Last 30 days", "Last 6 months", "Last 12
  months", one per calendar year the reader finished a book in (newest first), "All time". Compact and
  medium scroll sideways; expanded wraps. A tap gives selection haptics. The reader lands on this year when
  they have finished a book in it, else on All time; the pick is not remembered, and a selected year that
  leaves the row falls back to All time. Beneath it, a quiet italic line names the dates: "Showing 2026",
  "Showing 24 September to today" (the year only when the window starts in an earlier one), "Showing every year".
- Every section follows the scope except "Waiting the longest", the year chart and the day
  grid. Values animate between scopes; labels cross-fade, and reduced motion swaps them in place. A scoped
  framing sentence names the scope ("in the last 6 months", none for All time).
- Every chapter is always shown, so the contents count never changes. A chapter with no data in the scope
  keeps its header and one line saying what would show there ("No finished books in the last 30 days."); a
  section within it may hide its own empty block. A stat the app holds no data source for is left out,
  never a 0. A section with no data yet shows masked while loading.
- Dates: a finish date comes from the read or the user book, never the "finished" journal event; a read
  book without one counts in All time only. Pages read credit logged progress on its day, a Read book's
  remainder on its finish date and a Did not finish book's pages up to its stop point on its stop date. A
  reading day has pages in the on-device history. "Added" is Hardcover's date added, the day a book
  entered the library. Chapter 03's How you read and chapter 08 also date a book by a read's start and by
  logged progress, and count the book base given under chapter 08 (below).
- Contents rows: two-digit number, the title as an eyebrow over the chapter's one finding in the scope
  ("Averaging 4.3 stars"), a small mark (the last six days, seven month columns, a figure, the rating, two
  bars or a quote glyph), chevron. A row is masked until its finding arrives, then keeps it across scope
  switches and cross-fades to the next. A tap opens the chapter page, without a haptic. A chapter opens
  with an eyebrow "02 · Title". Numbers follow the design's chapter list (01 to 08), not position, so row,
  header and links always agree.
- Pages slide sideways: opening a chapter and Next come in from the right, Previous and Back go the other
  way, on the theme's motion scheme. The top bar stays "Stats"; back on a chapter page returns to the
  overview at its old scroll position, and each chapter page opens at its top.
- A tapped book opens book detail, prefetched on press; a tapped tag closes the Atlas and opens Library on
  the Read shelf (All when Read is hidden) filtered to that tag; a tapped person opens their person page.
- Tone: a reading list is something to look forward to and putting a book down is part of reading. No
  "backlog", no projections, no warning colour.

### Atlas recommenders and spending

- Chapter 07 "Recommenders and spending" opens with "Passed along": a recommended book counts when read or
  added in the scope (Want to read included), and "of your N books" uses the same base; books no longer in
  the library count nowhere. Link `PersonRow`s, most books first, captioned "Recommended 5 · Read 4,
  average 4.2" (an average once 3 picks are read and rated), then the footnote. Empty: "No recommended
  books in the last 6 months." when a library book has a recommendation outside a scoped range, else the
  none-yet line (always on All time); masked stand-in rows load.
- Its spending half follows under the `AtlasSubhead` "What you paid", then a Spent /
  Typical price (the median) pair in the lead currency, the usual currency when a book in scope is priced in
  it, else the currency with the most priced books. Nothing is converted. "Where it went, in EUR" is a
  `ProportionChart` of rows by source; each other currency follows as "In GBP" with a legend only. With no
  priced book the half shows one line under its subhead.

### Person and People pages

- The person page, from the Atlas or the People page: a `PageMasthead` ("Recommended by" / the name), the
  "How you know them" line, a record line ("Recommended 5. Read 4, average 4.2. 1 still on your list."),
  then groups of `BookCard` rows with the quoted note and a chevron (a rated Read row shows its rating):
  Still on your list (Want to read, Reading, Paused), Read, Didn't finish. An empty group hides; each shows
  5 rows, then an in-place "Show more" / "Show less". With none of their picks left: "None of their picks
  are in your library now."
- The top bar's Edit opens `PersonForm` in a sheet (name, how you know them) with Remove, which confirms,
  runs after the sheet hides and pops the page once deleted. A taken name disables Save.
- People page, under Settings → Your private data: a `PageMasthead` ("Your private data" / "People"), an
  "Add someone" button opening `PersonForm` without the per-book note, then everyone, including people
  with no books ("No books yet"), as link `PersonRow`s, most books first, then name.

### Statistics charts

- Monochrome `primary` with `ChartTone` alphas; shape carries the data. Flat bars, never the wavy indicator.
- `ProportionChart` only for exclusive, exhaustive categories (gender: up to three ranked known slices,
  then `Mixed`, then `Unknown` last, muted). `RankedBars` for overlapping ones (genres, each a share of books; position,
  name over a track, share, with each bar filled relative to the lead row, which is always full); the
  description names what the shares count.
- The format split is a `Keys` `ProportionChart` with a fixed format order and tones (Print `Lead`, Ebook
  `Second`, Audiobook `Third`, Print and audio `Fourth`), zero formats dropped and `Unknown` muted last.
  Shares are whole percents that sum to 100; a non-zero share never shows 0%.
- Did not finish genres are count chips (`ChipTrailing.Count`), not bars: a book counts in several genres,
  so the counts do not sum to the books. The "Why" block between "Where you stopped" and the genres is plain
  label and count `CountRows` (most given first, "Something else" last), never bars or a share, for the
  same reason; with no reasons yet it keeps its eyebrow over one empty line.
- `ColumnChart`: books per year (peak `Lead`, others `Second`, zero a `Fifth` stub); pages per month (the
  peak `Lead` and the only column with a value, the next two `Second`, other non-zero `Third`, zero or
  future `Fifth`; ties go to the earliest month; labels on every third column); time of day (eight
  three-hour blocks, every column labelled and valued with its share); and the half-star
  ratings histogram (whole stars `Lead`, halves `Fourth`, labels under whole stars only).
- Chapter 08 "Diversity and publication": five author and character bars in books (the character bars
  are the reader's own How it read answers), then Languages, When they were written and Where you got
  them, each an `AtlasSubhead` over its chart with its own empty line. Books without the detail are a
  muted last bucket (a zero bucket draws nothing) and captions name their own total. One persisted "Hide
  books without this detail" `ToggleRow` drops those buckets everywhere and renormalises; it shows only
  when one exists, outside the empty branch. Languages: keys `ProportionChart` (top four, "Other
  languages" `Fifth`, masked while edition languages fill); decades: `ColumnChart` (newest five plus
  "Older" past six, `Lead` to `Fourth`); acquisition: rows `ProportionChart` (presets by count, then
  "Somewhere else"). The book base: every Reading, Paused, Read and Did not finish book read in the
  scope window, each once: a read finished or started in it, a stop date in it, or progress logged on a
  day in it; All time counts every book of those statuses.
- Chapter 03 "How you read" and "Moods you reach for" follow chapter 08's book base, counting only books
  with an answer. The split and Pace are `Keys` `ProportionChart`s in fixed order and tones (a zero part
  dropped); the split sits under an `AtlasSubhead` whose title is the headline ("Character first", "Plot
  first", "A mix" on a tie or when the mix is largest). Writing styles are exclusive but shown as counts, so
  styles and flags are two rows of inert count chips by count, the top one selected, never a chart. Moods
  are `ScoreBars` of the five most-used moods by mean strength out of 5, "no strength given" as a dash. A
  sub-block with no answers hides; with none at all one line shows.
- Chapter 04 "Your ratings" ("Stars and shape") opens with the half-star histogram under a compact "Average
  rating" `StatTile`, then three blocks by the average rating of the books both rated and graded: "By kind
  of book" (a `VersusCell` pair, Character-driven then Plot-driven, a mix in neither), "By pace" and "By
  mood" (the five best-rated, `ScoreBars`, high first). A group needs three books; a footnote names those
  left out, or counts them past two. Values show one decimal and rank on it: rows under the top one take
  `Fourth` (a lower cell loses its `primary` rule), a tie at the top mutes none. A block with no groups
  keeps its header over one line saying what would show.

### Profile share sheet

- Opened from the top bar's share glyph and the share entry row, both `OnShareSheetOpenAction`; dismissed
  through `OnShareSheetDismissAction`.
- A scaled, non-interactive preview of the reading-life share card with "Save image" and share actions,
  through `ShareCardCapture` like the book-detail share sheet. Desktop: a cancelled save is silent; Share
  copies to the clipboard and says so. Success settles with a commit haptic; failure shakes.

### Log-out confirm sheet

- Gates the account foot's Log out: "Log out?" over a line saying the books on this phone are deleted, an
  "Only on this phone" callout, a primary "Log out and delete" and an outlined "Stay".
- An error-coloured line counts the queued writes that have not reached Hardcover; it is absent at zero.
  The count is read before the sheet opens; when it cannot be read the line says so instead.
- A `SheetSession` on Profile's UiState: "Log out and delete" records the log-out as the pending intent
  and closes; the log-out runs once the sheet has hidden.

### Title-page sheet (Create list)

- A `SheetScaffold` whose header is a bare eyebrow ("A new list") and footer one primary "Create list";
  between them, centred: a hairline broken by a small `quoteGlyph` (`primary` @ 0.28), a
  `TextFieldVariant.Hero` name field with a real-title placeholder ("Summer reads"), an inset hairline,
  and the privacy prose toggle.
- Only for a sheet whose whole job is naming one short thing; more fields want the canonical header.

### Browse-by-mood grid

- `MoodGrid`: two columns of `MoodTile`, each row at `IntrinsicSize.Max` so wrapped titles share a height.
  Ink by index mod 4; titles title-cased by the mapper (`toTitleCaseWords`). A tap runs a mood-filtered
  search. Loading: four loading tiles in the same two rows.

### Because-you-read genre picker

- Anchor: uppercase `eyebrowSmall` "Genre · {genre}" with a trailing `primary` chevron; hidden with no
  genre options. Opens a collector-driven "Pick a genre" sheet of `SheetRowGroup` rows: "Auto
  (most-read)" first, then one row per genre.

### Search results pagination

- No server total: results append as the visible window nears the fetched end, gated on `hasMore`; a
  tail wavy progress row (full-span on the desktop grid) shows while appending. No "N of M" count.

### Explore search back ladder (mobile)

- Back leaves search before the screen, one rung per press, each its own `NavigationBackHandler`
  (`androidx.navigationevent.compose`) with mutually exclusive `isBackEnabled`: `hasActiveSearch` (query
  or mood browse) → `OnClearSearchAction`; `searchPhase == FOCUS` → `OnSearchDismissedAction`; `FEED` → no
  handler, back belongs to the shell.
- A handler dispatches what the on-screen control dispatches and never clears field focus itself. With
  the keyboard up, the platform's first press hides it.

### Explore search Esc (desktop)

- One rung: `Modifier.onEscape(enabled = hasActiveSearch)` on the layout root, dispatching
  `OnQueryChangeAction(newQuery = "")` as the field's × does. See the foundation's Esc-to-dismiss rule.

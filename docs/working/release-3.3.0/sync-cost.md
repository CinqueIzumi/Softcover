# Follow-up: sync cost

- [ ] File one issue for incremental sync. **Only on the user's explicit go-ahead; not before.** First re-audit
  every cache and refresh trigger against the code at that time, since the findings below date from 2026-10-27
  (at #131) and the issue must reflect the then-current state.
  - The whole progress journal (`GetAllReadingJournalHistory`, 100 per page at Hardcover's row cap, up to
    50,000 rows) is refetched
    and replaces every synced row on each non-list library refresh: every cold start, Reading and Library
    pull-to-refresh, the library-visibility settings save and the Profile stats refresh. No freshness stamp.
    The pages-read stats (#124, #131, #129, #130, #372) all build on it, and histories are large by default.
  - A full library refresh (All tab pull-to-refresh, settings save) refetches every user book in pages of 50,
    plus every book and edition of each changed list, forced to network. `user_books` has no freshness stamp.
  - Book detail refetches the book's journal and user tags on every open; the tag vocabulary on each
    first tag-editor open.
  - `GetUserBookLists` does not paginate `list_books`, so a very large list can come back cut off.
  - Logout leaves search history, tag vocabulary, `published_documents`, Coil caches and Explore's session
    caches behind; iOS writes persisted covers but never reads them.
  - Direction: an incremental "since last sync" journal fetch with a periodic full pass to catch remote
    edits and deletions, and a last-refreshed stamp for the shelf.

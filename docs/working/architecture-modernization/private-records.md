# Private records: open work for 0d and 1d, device checks for 4a

Step file for [README.md](README.md). Delete each section when its step is done.

## 0d: hard gate on dropping the old tables

No user may lose a private row, whichever version they update from.

- [ ] `SoftcoverDatabase` cannot open, migrate or destructively fall back until the `PrivateRecordDatabase` backfill
  has committed. This holds on Android, iOS and desktop, whichever database is requested first, widgets and workers
  included.
- [ ] A failed backfill keeps the old tables.
- [ ] Test: a 3.3.2 store (v79) and an older store, each with rows in all nine tables, go straight to v80 with
  `SoftcoverDatabase` requested first, and every row survives.
- [ ] Test: a failed backfill drops nothing.
- [ ] Replace the `PrivateRecordBackfillTest` case that accepts already-dropped tables.
- [ ] Remove `BookDao.deleteLegacyPrivateRecords`, its nine deletes, `BookDaoLegacyPrivateRecordsTest` and
  `PrivateRecordOwnershipLocalDataSource.deleteLegacyCopy` with the tables.

## 1d: check before building delta sync

- [ ] `user_book_reads` has no `updated_at` in the Hardcover schema. Confirm against the live API that editing a read
  (progress, start and finish dates, delete) bumps the parent `user_books.updated_at`. If it does not, delta sync
  misses reading progress and needs another change signal for reads.

## 4a: device checks for the user

- [ ] Setting and clearing a deadline updates an open shelf without losing the scroll position.
- [ ] After "Log out and delete", signing back in shows no private records. The session-expired log-out keeps them and
  drops only the active reading session.

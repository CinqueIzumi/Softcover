-- Grows a copy of the account's books.db into a synthetic long-time reader's library.
-- Run through grow.sh, which prepends: CREATE TEMP TABLE cfg(n INTEGER); INSERT INTO cfg VALUES (<books>);
-- Shape at n = 40,000 (everything library- or time-sized scales with n / 40,000): 40 years of shelving,
-- ~100,000 reads (every 1,000th book read 30 times), 15 years of progress at two updates a day plus one book
-- with 2,000 updates, 20 tags a book, 200 lists (one holding 5,000 books), 300 series, 1,000 quotes,
-- traits, moods, copies, user tags, recommendations and deadlines on 500 books. Ids start at 1.5e9 (Int-safe).
PRAGMA foreign_keys = OFF;
BEGIN;

CREATE TEMP TABLE p AS SELECT
    n,
    1500000000 AS base,
    MAX(1, n * 8000 / 40000) AS nAuthors,
    MAX(3, n * 300 / 40000) AS nSeries,
    MAX(3, n * 200 / 40000) AS nLists,
    MAX(30, n * 5000 / 40000) AS bigList,
    MAX(30, n * 15 * 365 / 40000) AS progressDays,
    MAX(10, n * 1000 / 40000) AS nQuotes,
    MAX(5, n * 500 / 40000) AS nDeadlines,
    MAX(10, n * 2000 / 40000) AS nSessions
FROM cfg;

CREATE TEMP TABLE seq(i INTEGER PRIMARY KEY);
WITH RECURSIVE s(i) AS (SELECT 0 UNION ALL SELECT i + 1 FROM s WHERE i + 1 < MAX((SELECT n FROM p), 6000))
INSERT INTO seq SELECT i FROM s;

CREATE TEMP TABLE tpl AS
SELECT ROW_NUMBER() OVER (ORDER BY b.id) - 1 AS ix, b.*, e.format AS edFormat, e.pages AS edPages, e.url AS edUrl
FROM books b JOIN user_books ub ON ub.bookId = b.id LEFT JOIN book_editions e ON e.id = ub.editionId;
CREATE TEMP TABLE tagIx AS SELECT ROW_NUMBER() OVER (ORDER BY id) - 1 AS ix, id FROM tags;

-- One row per synthetic book: status, shelving day (spread over 40 years), template.
CREATE TEMP TABLE g AS
SELECT seq.i,
       p.base + seq.i AS id,
       seq.i % (SELECT COUNT(*) FROM tpl) AS t,
       CASE WHEN seq.i % 2000 = 1 THEN 2 WHEN seq.i % 400 = 3 THEN 4
            WHEN seq.i % 100 < 62 THEN 3 WHEN seq.i % 100 < 94 THEN 1 ELSE 5 END AS status,
       seq.i * 14600 / p.n AS day
FROM seq, p WHERE seq.i < p.n;

INSERT INTO book_series
SELECT p.base + seq.i, 'Long Series ' || seq.i, (SELECT COUNT(*) FROM g WHERE g.i % 4 = 0 AND (g.i / 4) % p.nSeries = seq.i)
FROM seq, p WHERE seq.i < p.nSeries;

INSERT INTO authors SELECT p.base + seq.i, 'Author ' || seq.i, seq.i % 5 = 0, seq.i % 7 = 0, seq.i % 3
FROM seq, p WHERE seq.i < p.nAuthors;

INSERT INTO books
SELECT g.id, tpl.title || ' #' || g.i, g.id, tpl.rating, tpl.headline, tpl.description,
       1950 + g.i % 76, (1950 + g.i % 76) || '-06-01', COALESCE(tpl.pages, 320), tpl.coverUrl, tpl.usersCount,
       tpl.ratingsCount,
       CASE WHEN g.i % 4 = 0 THEN ((g.i / 4) / p.nSeries + 1) || '.0' ELSE '' END, 0,
       CASE WHEN g.i % 4 = 0 THEN p.base + (g.i / 4) % p.nSeries END
FROM g JOIN tpl ON tpl.ix = g.t, p;

INSERT INTO book_editions
SELECT g.id, NULL, g.id, 'Publisher', tpl.title, tpl.edUrl, NULL, NULL, NULL, NULL, COALESCE(tpl.edPages, tpl.pages, 320),
       NULL, 1950 + g.i % 76, (1950 + g.i % 76) || '-06-01', COALESCE(tpl.edFormat, ''), 1, 'English', 1
FROM g JOIN tpl ON tpl.ix = g.t;

INSERT INTO book_author_cross_ref SELECT g.id, p.base + g.i % p.nAuthors, 1 FROM g, p;
INSERT INTO edition_author_cross_ref SELECT g.id, p.base + g.i % p.nAuthors FROM g, p;
INSERT INTO book_series_membership
SELECT g.id, p.base + (g.i / 4) % p.nSeries, ((g.i / 4) / p.nSeries + 1) || '.0' FROM g, p WHERE g.i % 4 = 0;

INSERT INTO book_tag_cross_ref
SELECT g.id, tagIx.id, 1 + (g.i + j.i) % 40
FROM g, (SELECT i FROM seq WHERE i < 20) j
JOIN tagIx ON tagIx.ix = (g.i * 7 + j.i * 151) % (SELECT COUNT(*) FROM tagIx);

INSERT INTO user_books
SELECT g.id, g.id, g.status, date('1986-01-01', '+' || g.day || ' days'), 1, 0, g.id,
       CASE WHEN g.status IN (2, 3, 4, 5) THEN date('1986-01-01', '+' || (g.day + 20) || ' days') END,
       CASE WHEN g.status = 3 THEN ((g.i % 9) + 2) / 2.0 END, NULL, NULL, NULL,
       date('1986-01-01', '+' || (g.day + 20) || ' days') || 'T12:00:00+00:00',
       date('1986-01-01', '+' || g.day || ' days') || 'T12:00:00+00:00', 1
FROM g;

-- Reads: 1 + i % 7 per read book (30 for every 1,000th), one open read for reading, paused and DNF books.
CREATE TEMP TABLE r AS
SELECT g.i, g.id, g.status, g.day, j.i AS k, p.base + g.i * 32 + j.i AS readId,
       MIN(g.day + j.i * 120, 14590) AS startDay
FROM g, p, (SELECT i FROM seq WHERE i < 30) j
WHERE (g.status = 3 AND j.i < CASE WHEN g.i % 1000 = 0 THEN 30 ELSE 1 + g.i % 7 END)
   OR (g.status IN (2, 4, 5) AND j.i = 0);

INSERT INTO user_book_reads
SELECT r.readId, r.id, CASE WHEN r.status = 3 THEN 320 ELSE 40 + r.i % 200 END, NULL,
       CASE WHEN r.status = 3 THEN 100.0 ELSE 30.0 END,
       date('1986-01-01', '+' || r.startDay || ' days'),
       CASE WHEN r.status = 3 THEN date('1986-01-01', '+' || (r.startDay + 10) || ' days') END,
       CASE WHEN r.status = 3 THEN 1 END, 320
FROM r;

INSERT INTO reading_journals (userBookId, event, actionAt)
SELECT r.id, 'user_book_read_started', date('1986-01-01', '+' || r.startDay || ' days') || 'T09:00:00+00:00' FROM r;
INSERT INTO reading_journals (userBookId, event, actionAt)
SELECT r.id, 'user_book_read_finished', date('1986-01-01', '+' || (r.startDay + 10) || ' days') || 'T21:00:00+00:00'
FROM r WHERE r.status = 3;

-- Progress: two updates a day over the last 15 years (scaled), on books shelved by then, plus 2,000 on one book.
INSERT INTO progress_history (bookId, actionAtEpochMillis, pages, seconds, pending, pagesRead, remoteId)
SELECT p.base + ((d.i * 37 + h.i * 11) % p.n),
       (strftime('%s', '2026-12-01') - (p.progressDays - d.i) * 86400 + h.i * 36000) * 1000,
       1 + (d.i * 13) % 300, NULL, 0, 10 + d.i % 30, NULL
FROM seq d, p, (SELECT i FROM seq WHERE i < 2) h WHERE d.i < p.progressDays;
INSERT INTO progress_history (bookId, actionAtEpochMillis, pages, seconds, pending, pagesRead, remoteId)
SELECT p.base + 1, (strftime('%s', '2026-12-01') - (2000 - seq.i) * 3600) * 1000, 1 + seq.i % 900, NULL, 0, 1, NULL
FROM seq, p WHERE seq.i < 2000;

INSERT INTO book_lists
SELECT p.base + seq.i, 'Shelf ' || seq.i, 'shelf-' || seq.i, seq.i % 3 = 0, 1, '2026-11-01T00:00:00+00:00'
FROM seq, p WHERE seq.i < p.nLists;
INSERT INTO list_books
SELECT p.base + g.i, p.base, g.id, g.id, g.i / 8 + 1, '2026-01-01T00:00:00'
FROM g, p WHERE g.i % 8 = 0 AND g.i / 8 < p.bigList;
INSERT INTO list_books
SELECT p.base + 100000 + l.i * 40 + j.i, p.base + l.i, p.base + (l.i * 197 + j.i * 31) % p.n,
       p.base + (l.i * 197 + j.i * 31) % p.n, j.i + 1, '2026-01-01T00:00:00'
FROM seq l, p, (SELECT i FROM seq WHERE i < 40) j WHERE l.i BETWEEN 1 AND p.nLists - 1;

INSERT INTO book_quotes (remoteId, bookId, editionId, text, privacySettingId, actionAtEpochMillis, positionType,
    positionValue, positionPossible, positionPercent, syncState, bookTitle, editionTitle, editionCoverUrl)
SELECT NULL, g.id, g.id, 'A line worth keeping, number ' || g.i || '.', 1,
       (strftime('%s', '1990-01-01') + g.day * 86400) * 1000, NULL, NULL, NULL, NULL, 'SYNCED', NULL, NULL, NULL
FROM g, p WHERE g.status = 3 AND g.i % 25 = 0 LIMIT (SELECT nQuotes FROM p);

INSERT INTO book_traits
SELECT g.id, CASE g.i % 4 WHEN 0 THEN 'slow' WHEN 1 THEN 'moderate' WHEN 2 THEN 'fast' ELSE 'variable' END,
       g.i % 5, 'yes', 'complicated', 'yes', NULL, NULL, CASE WHEN g.i % 6 = 0 THEN 'yes' END,
       CASE WHEN g.i % 9 = 0 THEN 'yes' END, CASE g.i % 3 WHEN 0 THEN 'simple' WHEN 1 THEN 'moderate' ELSE 'demanding' END,
       g.i % 2, g.i % 5 = 0, g.i % 7 = 0, 1700000000000
FROM g WHERE g.status = 3 AND g.i % 3 = 0;

INSERT INTO book_moods
SELECT g.id, CASE (g.i + j.i) % 8 WHEN 0 THEN 'tense' WHEN 1 THEN 'cozy' WHEN 2 THEN 'dark' WHEN 3 THEN 'hopeful'
       WHEN 4 THEN 'funny' WHEN 5 THEN 'sad' WHEN 6 THEN 'reflective' ELSE 'adventurous' END, 1, 1 + j.i
FROM g, (SELECT i FROM seq WHERE i < 2) j WHERE g.status = 3 AND g.i % 3 = 0;

INSERT INTO book_copies
SELECT g.id, CASE g.i % 4 WHEN 0 THEN 'library' WHEN 1 THEN 'bought_in_shop' WHEN 2 THEN 'gift' ELSE 'bought_online' END,
       NULL, 1700000000000, CASE WHEN g.i % 4 IN (1, 3) THEN 12990 + g.i % 5000 END,
       CASE WHEN g.i % 4 IN (1, 3) THEN 'EUR' END
FROM g WHERE g.i % 5 = 0;

INSERT INTO did_not_finish_reasons SELECT g.id, g.i % 2, g.i % 3 = 0, 1, 0, 0, NULL, 1700000000000 FROM g WHERE g.status = 5;

INSERT INTO book_user_tags
SELECT g.id, CASE j.i WHEN 0 THEN 'TAG' WHEN 1 THEN 'GENRE' ELSE 'MOOD' END, 'Own ' || ((g.i + j.i * 7) % 50), 0
FROM g, (SELECT i FROM seq WHERE i < 3) j WHERE g.i % 2 = 0;
INSERT OR IGNORE INTO user_tag_vocabulary
SELECT 0, category, name, COUNT(*) FROM book_user_tags WHERE bookId >= (SELECT base FROM p) GROUP BY category, name;

INSERT INTO recommenders (name, nameKey, note) SELECT 'Friend ' || seq.i, 'friend ' || seq.i, NULL FROM seq WHERE seq.i < 60;
INSERT INTO book_recommendations
SELECT g.id, (SELECT MIN(id) FROM recommenders) + g.i % 60, NULL FROM g WHERE g.i % 20 = 0;

INSERT INTO book_deadlines
SELECT g.id, '2027-03-01', '2026-11-01', 12.5, 'PAGES' FROM g, p WHERE g.i % 80 = 1 LIMIT (SELECT nDeadlines FROM p);

INSERT INTO reading_sessions (bookId, startedAt, endedAt, startPage, endPage, startSeconds, endSeconds, pausedSeconds, lastPausedAt)
SELECT p.base + (seq.i * 53) % p.n, date('2020-01-01', '+' || (seq.i % 2500) || ' days') || 'T20:00:00Z',
       date('2020-01-01', '+' || (seq.i % 2500) || ' days') || 'T21:00:00Z', 10, 40, NULL, NULL, 0, NULL
FROM seq, p WHERE seq.i < p.nSessions;
INSERT INTO mood_moments (bookId, word, isOwn, strength, percent, page, seconds, recordedAt)
SELECT p.base + (seq.i * 29) % p.n, 'tense', 1, 2, seq.i % 100, seq.i % 300, NULL, 1700000000000 + seq.i * 60000
FROM seq, p WHERE seq.i < p.nSessions / 2;

COMMIT;
PRAGMA foreign_key_check;

package nl.rhaydus.softcover.core.database.migration

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

internal object Migration5To6 : Migration(
    startVersion = 5,
    endVersion = 6,
) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS user_books (
                    id INTEGER NOT NULL PRIMARY KEY,
                    bookId INTEGER NOT NULL,
                    statusCode INTEGER NOT NULL,
                    dateAdded TEXT NOT NULL,
                    privacySettingId INTEGER NOT NULL,
                    reviewHasSpoilers INTEGER NOT NULL,
                    editionId INTEGER,
                    lastReadDate TEXT,
                    rating REAL,
                    referrerUserId INTEGER,
                    reviewedAt TEXT,
                    updatedAt TEXT,
                    FOREIGN KEY(bookId) REFERENCES books(id) ON DELETE CASCADE
                )
            """,
        )

        connection.execSQL("CREATE INDEX index_user_books_bookId ON user_books(bookId)")
        connection.execSQL("CREATE INDEX index_user_books_statusCode ON user_books(statusCode)")

        connection.execSQL(
            """
                CREATE TABLE IF NOT EXISTS user_book_reads (
                    id INTEGER NOT NULL PRIMARY KEY,
                    userBookId INTEGER NOT NULL,
                    currentPage INTEGER,
                    progress REAL,
                    startedAt TEXT,
                    finishedAt TEXT,
                    FOREIGN KEY(userBookId) REFERENCES user_books(id) ON DELETE CASCADE
                )
            """,
        )

        connection.execSQL("CREATE INDEX index_user_book_reads_userBookId ON user_book_reads(userBookId)")

        connection.execSQL(
            """
                INSERT INTO user_books (
                    id,
                    bookId,
                    statusCode,
                    dateAdded,
                    privacySettingId,
                    reviewHasSpoilers,
                    editionId,
                    lastReadDate,
                    rating,
                    referrerUserId,
                    reviewedAt,
                    updatedAt
                )
                SELECT
                    userBook_id,
                    id,
                    userBook_statusCode,
                    userBook_dateAdded,
                    userBook_privacySettingId,
                    userBook_reviewHasSpoilers,
                    userBook_editionId,
                    userBook_lastReadDate,
                    userBook_rating,
                    userBook_referrerUserId,
                    userBook_reviewedAt,
                    userBook_updatedAt
                FROM books
                WHERE userBook_id IS NOT NULL
            """,
        )

        connection.execSQL(
            """
                INSERT INTO user_book_reads (
                    id,
                    userBookId,
                    currentPage,
                    progress,
                    startedAt,
                    finishedAt
                )
                SELECT
                    userBookRead_id,
                    userBook_id,
                    userBookRead_currentPage,
                    userBookRead_progress,
                    userBookRead_startedAt,
                    userBookRead_finishedAt
                FROM books
                WHERE userBookRead_id IS NOT NULL
            """,
        )

        connection.execSQL(
            """
                CREATE TABLE books_new (
                    id INTEGER NOT NULL PRIMARY KEY,
                    title TEXT NOT NULL,
                    defaultEditionId INTEGER,
                    rating REAL NOT NULL,
                    description TEXT NOT NULL,
                    releaseYear INTEGER NOT NULL,
                    coverUrl TEXT NOT NULL,
                    usersCount INTEGER NOT NULL
                )
            """,
        )

        connection.execSQL(
            """
                INSERT INTO books_new (
                    id,
                    title,
                    defaultEditionId,
                    rating,
                    description,
                    releaseYear,
                    coverUrl,
                    usersCount
                )
                SELECT
                    id,
                    title,
                    defaultEditionId,
                    rating,
                    description,
                    releaseYear,
                    coverUrl,
                    usersCount
                FROM books
            """,
        )

        connection.execSQL("DROP TABLE books")
        connection.execSQL("ALTER TABLE books_new RENAME TO books")
    }
}

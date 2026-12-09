package com.markleaf.notes.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "migration-test.db"

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun migratesFromV4ToCurrentWithoutLosingNotesTagsOrSearch() {
        createVersion4Database()

        val db = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        db.openHelper.writableDatabase.query(
            "SELECT id, title, sortOrder, lastImportedAt, locked, isConflictCopy, remoteSeenAt, backgroundColor, fontFamily FROM notes WHERE id = '42'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("42", cursor.getString(0))
            assertEquals("Legacy Note", cursor.getString(1))
            assertEquals(0, cursor.getInt(2))
            assertTrue(cursor.isNull(3))
            // #155: the v14→v15 migration adds `locked`, defaulting existing rows
            // to 0 (not locked) so a legacy note stays visible after upgrading.
            assertEquals(0, cursor.getInt(4))
            // #217: v15→v16 adds `isConflictCopy`, defaulting to 0 — an ordinary
            // note must not be swept into the Sync Center's conflict list.
            assertEquals(0, cursor.getInt(5))
            // #222: v16→v17 adds `remoteSeenAt`, deliberately NOT backfilled.
            // Null reads as "no remote version resolved yet", which keeps the
            // whole reconcile matrix answering exactly as it did before the
            // column existed.
            assertTrue(cursor.isNull(6))
            // #618: v18→v19 adds `backgroundColor`, null for every existing
            // note, which is the theme's background they always had.
            assertTrue(cursor.isNull(7))
            // #692: v19→v20 adds `fontFamily`, null for every existing note,
            // which is the font chosen in Settings they always had.
            assertTrue(cursor.isNull(8))
        }

        // #217: conflict copies created under the old scheme were recognised
        // only by their hardcoded Korean title suffix. The migration backfills
        // the flag so they don't vanish from the Sync Center on upgrade.
        db.openHelper.writableDatabase.query(
            "SELECT isConflictCopy FROM notes WHERE id = '43'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }

        db.openHelper.writableDatabase.query("SELECT noteId, tagId FROM note_tag_cross_ref").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("42", cursor.getString(0))
            assertEquals(1L, cursor.getLong(1))
        }

        db.openHelper.writableDatabase.query(
            "SELECT rowid, title FROM notes_fts WHERE notes_fts MATCH ?",
            arrayOf("legacy")
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Legacy Note", cursor.getString(1))
        }

        // #135 regression guard: notes_fts must NOT use the unicode61 tokenizer.
        // unicode61 isn't compiled into every device's system SQLite (some hardened
        // ROMs ship without it), so a unicode61 table crashes DB creation with
        // `unknown tokenizer` on those devices. v14 reverts to the always-available
        // default tokenizer; assert we never reintroduce unicode61 here or in any
        // future migration that lands on the current schema.
        db.openHelper.writableDatabase.query(
            "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'notes_fts'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            val createSql = cursor.getString(0)
            assertFalse(
                "notes_fts must not use the unicode61 tokenizer (#135): $createSql",
                createSql.contains("unicode61", ignoreCase = true)
            )
        }

        db.openHelper.writableDatabase.query("SELECT COUNT(*) FROM note_links").use { cursor ->
            assertNotNull(cursor)
        }
        db.openHelper.writableDatabase.query("SELECT COUNT(*) FROM attachments").use { cursor ->
            assertNotNull(cursor)
        }

        // #214: v17→v18 adds `note_view_state`. A legacy note has no row, which
        // reads as "never left anywhere" — i.e. opens at the top, exactly as it
        // did before the setting existed.
        db.openHelper.writableDatabase.query(
            "SELECT COUNT(*) FROM note_view_state WHERE noteId = '42'"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals(0, cursor.getInt(0))
        }

        // The position is owned by its note: deleting the note takes the row
        // with it, so nothing has to remember to clean up after a delete.
        db.openHelper.writableDatabase.run {
            execSQL("PRAGMA foreign_keys = ON")
            execSQL(
                "INSERT INTO note_view_state (noteId, caretOffset, previewIndex) VALUES ('42', 120, 4)"
            )
            execSQL("DELETE FROM notes WHERE id = '42'")
            query("SELECT COUNT(*) FROM note_view_state WHERE noteId = '42'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
        }

        db.close()
    }

    private fun createVersion4Database() {
        context.deleteDatabase(databaseName)
        val path = context.getDatabasePath(databaseName)
        path.parentFile?.mkdirs()

        SQLiteDatabase.openOrCreateDatabase(path, null).use { db ->
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `notes` (
                    `id` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `contentMarkdown` TEXT NOT NULL,
                    `excerpt` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `pinned` INTEGER NOT NULL DEFAULT 0,
                    `archived` INTEGER NOT NULL DEFAULT 0,
                    `trashed` INTEGER NOT NULL DEFAULT 0,
                    `deletedAt` INTEGER,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_trashed_pinned_updatedAt` ON `notes` (`trashed`, `pinned`, `updatedAt`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_trashed_deletedAt` ON `notes` (`trashed`, `deletedAt`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_title_trashed` ON `notes` (`title`, `trashed`)")
            db.execSQL(
                """
                CREATE VIRTUAL TABLE IF NOT EXISTS `notes_fts` USING FTS4(
                    `title` TEXT NOT NULL,
                    `contentMarkdown` TEXT NOT NULL,
                    `excerpt` TEXT NOT NULL,
                    content=`notes`
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `tags` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `createdAt` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `note_tag_cross_ref` (
                    `noteId` INTEGER NOT NULL,
                    `tagId` INTEGER NOT NULL,
                    PRIMARY KEY(`noteId`, `tagId`),
                    FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_tag_cross_ref_noteId` ON `note_tag_cross_ref` (`noteId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_tag_cross_ref_tagId` ON `note_tag_cross_ref` (`tagId`)")
            db.execSQL(
                """
                INSERT INTO `notes`
                    (`id`, `title`, `contentMarkdown`, `excerpt`, `createdAt`, `updatedAt`, `pinned`, `archived`, `trashed`, `deletedAt`)
                VALUES
                    ('42', 'Legacy Note', 'Legacy body #tag', 'Legacy body', 1000, 2000, 1, 0, 0, NULL)
                """.trimIndent()
            )
            // A conflict copy written by the pre-#217 code, which marked them
            // with a hardcoded Korean title suffix and nothing else.
            db.execSQL(
                """
                INSERT INTO `notes`
                    (`id`, `title`, `contentMarkdown`, `excerpt`, `createdAt`, `updatedAt`, `pinned`, `archived`, `trashed`, `deletedAt`)
                VALUES
                    ('43', 'Shopping (다른 기기 사본 0722 14:49)', 'Remote body', 'Remote body', 1000, 2000, 0, 0, 0, NULL)
                """.trimIndent()
            )
            db.execSQL("INSERT INTO `tags` (`id`, `name`, `createdAt`) VALUES (1, 'tag', 1000)")
            db.execSQL("INSERT INTO `note_tag_cross_ref` (`noteId`, `tagId`) VALUES (42, 1)")
            db.execSQL("INSERT INTO `notes_fts`(`notes_fts`) VALUES ('rebuild')")
            db.version = 4
        }
    }
}

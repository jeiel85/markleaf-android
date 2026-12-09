package com.markleaf.notes.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.markleaf.notes.data.local.dao.AttachmentDao
import com.markleaf.notes.data.local.dao.NoteDao
import com.markleaf.notes.data.local.dao.NoteLinkDao
import com.markleaf.notes.data.local.dao.NoteViewStateDao
import com.markleaf.notes.data.local.dao.TagDao
import com.markleaf.notes.data.local.entity.AttachmentEntity
import com.markleaf.notes.data.local.entity.NoteEntity
import com.markleaf.notes.data.local.entity.NoteFtsEntity
import com.markleaf.notes.data.local.entity.NoteLinkEntity
import com.markleaf.notes.data.local.entity.NoteTagCrossRef
import com.markleaf.notes.data.local.entity.NoteViewStateEntity
import com.markleaf.notes.data.local.entity.TagEntity

@Database(
    entities = [
        NoteEntity::class,
        TagEntity::class,
        NoteTagCrossRef::class,
        NoteFtsEntity::class,
        NoteLinkEntity::class,
        AttachmentEntity::class,
        NoteViewStateEntity::class
    ],
    version = 20,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun tagDao(): TagDao
    abstract fun noteLinkDao(): NoteLinkDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun noteViewStateDao(): NoteViewStateDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "markleaf.db"
                )
                .addMigrations(*ALL_MIGRATIONS)
                .build().also { INSTANCE = it }
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_tag_cross_ref_new` (
                        `noteId` TEXT NOT NULL,
                        `tagId` INTEGER NOT NULL,
                        PRIMARY KEY(`noteId`, `tagId`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `note_tag_cross_ref_new` (`noteId`, `tagId`)
                    SELECT CAST(`noteId` AS TEXT), `tagId`
                    FROM `note_tag_cross_ref`
                    WHERE CAST(`noteId` AS TEXT) IN (SELECT `id` FROM `notes`)
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `note_tag_cross_ref`")
                db.execSQL("ALTER TABLE `note_tag_cross_ref_new` RENAME TO `note_tag_cross_ref`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_tag_cross_ref_noteId` ON `note_tag_cross_ref` (`noteId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_tag_cross_ref_tagId` ON `note_tag_cross_ref` (`tagId`)")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_snapshots` (
                        `id` TEXT NOT NULL,
                        `noteId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `contentMarkdown` TEXT NOT NULL,
                        `excerpt` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_snapshots_noteId` ON `note_snapshots` (`noteId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_snapshots_noteId_createdAt` ON `note_snapshots` (`noteId`, `createdAt`)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_trashed_pinned_updatedAt` ON `notes` (`trashed`, `pinned`, `updatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_trashed_deletedAt` ON `notes` (`trashed`, `deletedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_title_trashed` ON `notes` (`title`, `trashed`)")
                db.execSQL("INSERT INTO `notes_fts`(`notes_fts`) VALUES ('rebuild')")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `sortOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_trashed_pinned_sortOrder` ON `notes` (`trashed`, `pinned`, `sortOrder`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_sortOrder` ON `notes` (`sortOrder`)")
                db.execSQL("DROP INDEX IF EXISTS `index_notes_trashed_pinned_updatedAt`")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `note_snapshots`")
                db.execSQL("DROP TABLE IF EXISTS `note_links`")
                db.execSQL("DROP TABLE IF EXISTS `attachments`")
            }
        }

        // v11 → v12: track `lastImportedAt` per note so the v2.6 sync
        // reconcile can distinguish "remote overwrites stale local" (safe)
        // from "remote and local both moved since last sync" (conflict —
        // keep both as duplicates in v2.9).
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `lastImportedAt` INTEGER")
            }
        }

        // v12 → v13 (v2.16, #65 FTS polish): rebuild `notes_fts` with the
        // unicode61 tokenizer so CJK / Korean / Japanese search actually
        // matches whole-word tokens instead of falling through to the LIKE
        // fallback. No user data is lost — `notes_fts` is a derived index
        // over the `notes` content table.
        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `notes_fts`")
                db.execSQL(
                    """
                    CREATE VIRTUAL TABLE IF NOT EXISTS `notes_fts` USING FTS4(
                        `title` TEXT NOT NULL,
                        `contentMarkdown` TEXT NOT NULL,
                        `excerpt` TEXT NOT NULL,
                        tokenize=unicode61 `remove_diacritics=2`,
                        content=`notes`
                    )
                    """.trimIndent()
                )
                db.execSQL("INSERT INTO `notes_fts`(`notes_fts`) VALUES ('rebuild')")
            }
        }

        // v13 → v14 (v2.16.3, #135): rebuild `notes_fts` WITHOUT the unicode61
        // tokenizer. unicode61 is not compiled into every device's system SQLite
        // (some hardened/custom ROMs ship without it), so the v13 unicode61 table
        // crashed DB creation with `unknown tokenizer` on those devices. The
        // default `simple` tokenizer ships in every SQLite build. No user data is
        // lost — `notes_fts` is a derived index over the `notes` content table.
        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `notes_fts`")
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
                db.execSQL("INSERT INTO `notes_fts`(`notes_fts`) VALUES ('rebuild')")
            }
        }

        // v12 → v14 direct (v2.16.3, #135): v12 users on a device that lacks the
        // unicode61 tokenizer would crash inside MIGRATION_12_13 (which created the
        // unicode61 table) before ever reaching v14. Room resolves the shortest
        // upgrade path, so a direct 12→14 edge skips that crashing step entirely.
        // The v12 schema differs from v13 only in `notes_fts`, so this is the same
        // crash-proof rebuild as 13→14.
        private val MIGRATION_12_14 = object : Migration(12, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `notes_fts`")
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
                db.execSQL("INSERT INTO `notes_fts`(`notes_fts`) VALUES ('rebuild')")
            }
        }

        // v10 → v11: re-introduce `attachments` for v2.5 image attachments
        // revival. Schema is fresh (the v9 DROP took the v1.x version with
        // it). Files live in app-private storage; this table is metadata
        // only — used to clean up orphan files when notes are deleted.
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `attachments` (
                        `id` TEXT NOT NULL,
                        `noteId` TEXT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `addedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachments_noteId` ON `attachments` (`noteId`)")
            }
        }

        // v9 → v10: re-introduce `note_links` for v2.4 wikilinks revival.
        // Schema is fresh (the v9 DROP took the v1.x version with it), and
        // we point sourceNoteId at the `notes` table with CASCADE so a note
        // delete cleanly clears its outgoing links.
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_links` (
                        `sourceNoteId` TEXT NOT NULL,
                        `targetTitle` TEXT NOT NULL,
                        `normalizedTitle` TEXT NOT NULL,
                        `position` INTEGER NOT NULL,
                        PRIMARY KEY(`sourceNoteId`, `position`),
                        FOREIGN KEY(`sourceNoteId`) REFERENCES `notes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_links_sourceNoteId` ON `note_links` (`sourceNoteId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_note_links_normalizedTitle` ON `note_links` (`normalizedTitle`)")
            }
        }

        // v14 → v15 (#155 password-protected "Locked notes"): add a `locked`
        // flag so a note can be moved into the passcode-gated space and hidden
        // from every normal list/search/export. Mirrors the sortOrder column
        // add (v7→v8): a NOT NULL column with a DEFAULT so existing rows fill in
        // 0 (not locked). The entity declares no @ColumnInfo default, and Room
        // ignores a DB default the entity doesn't track — same as sortOrder.
        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `locked` INTEGER NOT NULL DEFAULT 0")
            }
        }

        // v15 → v16 (#217): flag sync conflict copies instead of recognising them
        // by a title substring. The Sync Center used to find them with
        // `title LIKE '%(다른 기기 사본%'`, so the Korean literal *was* the
        // detection mechanism and the label could not be translated — every
        // language got a Korean title. Same shape as the sortOrder/locked adds:
        // NOT NULL with a DEFAULT so existing rows fill in 0. The backfill marks
        // copies already on disk from the old scheme so they don't disappear
        // from the Sync Center on upgrade; it matches the exact literal the old
        // code wrote, and a note the user happened to title that way is a
        // conflict copy for all practical purposes.
        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `isConflictCopy` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `notes` SET `isConflictCopy` = 1 WHERE `title` LIKE '%(다른 기기 사본%'")
            }
        }

        // v16 → v17 (#222): track how far the folder reconcile has read a note's
        // mirror file, separately from `updatedAt`. Settling a sync conflict
        // used to work by pushing `updatedAt` past the file's timestamp — the
        // only field the decision looked at — which reordered a note in the
        // "recently updated" list that the user had not touched. Nullable with
        // no backfill: a null reads as "no remote version resolved yet", which
        // is exactly right for every note that predates this column.
        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `remoteSeenAt` INTEGER")
            }
        }

        // v17 → v18 (#214): remember where each note was left, for the
        // "Open notes at: where I left off" setting. Its own table rather than
        // columns on `notes` — see NoteViewStateEntity for why reopening a note
        // must not be able to touch the note row. Nothing to backfill: a note
        // with no row has never been left anywhere, which reads as "top".
        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `note_view_state` (
                        `noteId` TEXT NOT NULL,
                        `caretOffset` INTEGER NOT NULL,
                        `previewIndex` INTEGER NOT NULL,
                        PRIMARY KEY(`noteId`),
                        FOREIGN KEY(`noteId`) REFERENCES `notes`(`id`)
                            ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
            }
        }

        // v18 → v19 (#618, D089): a note's own background colour. Nullable and
        // not backfilled: null is "the theme's", which is what every note
        // looked like before the column existed.
        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `backgroundColor` TEXT")
            }
        }

        // v19 → v20 (#692, D096): a note's own body font. Nullable and not
        // backfilled: null is "the font chosen in Settings", which is what every
        // note used before the column existed.
        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `fontFamily` TEXT")
            }
        }

        internal val ALL_MIGRATIONS = arrayOf(
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_12_14,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
            MIGRATION_17_18,
            MIGRATION_18_19,
            MIGRATION_19_20
        )
    }
}

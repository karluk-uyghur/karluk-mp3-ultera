package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory

@Database(
    entities = [
        SongEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        FavoriteEntity::class,
        HistoryEntity::class,
        LyricsEntity::class,
        SearchHistoryEntity::class,
        SafFolderEntity::class,
        ExcludedFolderEntity::class,
        SongBackgroundEntity::class,
        SongCustomTitleEntity::class,
        TrashItemEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class KarlukDatabase : RoomDatabase() {
    abstract fun karlukDao(): KarlukDao

    companion object {
        private const val DB_NAME = "karluk_mp3_pro.db"

        @Volatile
        private var INSTANCE: KarlukDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `song_backgrounds` (`songId` INTEGER NOT NULL, `backgroundUri` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`songId`))"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `song_custom_titles` (`songId` INTEGER NOT NULL, `customTitle` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`songId`))"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `trash_items` (`trashId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `itemType` TEXT NOT NULL, `refId` INTEGER NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `uri` TEXT NOT NULL, `folderPath` TEXT NOT NULL, `folderName` TEXT NOT NULL, `isSafTrack` INTEGER NOT NULL, `formatLabel` TEXT NOT NULL, `fileSize` INTEGER NOT NULL, `duration` INTEGER NOT NULL, `trashedAt` INTEGER NOT NULL)"
                )
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ensureSongsColumns(db)
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ensureSongsColumns(db)
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `playlist_song_cross_ref` (`playlistId` INTEGER NOT NULL, `songId` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`playlistId`, `songId`), FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `favorites` (`songId` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`songId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `history` (`songId` INTEGER NOT NULL, `playCount` INTEGER NOT NULL, `lastPlayedAt` INTEGER NOT NULL, PRIMARY KEY(`songId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `lyrics` (`songId` INTEGER NOT NULL, `rawContent` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`songId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `search_history` (`query` TEXT NOT NULL, `searchedAt` INTEGER NOT NULL, PRIMARY KEY(`query`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `saf_folders` (`treeUri` TEXT NOT NULL, `displayName` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`treeUri`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `excluded_folders` (`folderPath` TEXT NOT NULL, `folderName` TEXT NOT NULL, `excludedAt` INTEGER NOT NULL, PRIMARY KEY(`folderPath`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `song_backgrounds` (`songId` INTEGER NOT NULL, `backgroundUri` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`songId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `song_custom_titles` (`songId` INTEGER NOT NULL, `customTitle` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`songId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `trash_items` (`trashId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `itemType` TEXT NOT NULL, `refId` INTEGER NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `uri` TEXT NOT NULL, `folderPath` TEXT NOT NULL, `folderName` TEXT NOT NULL, `isSafTrack` INTEGER NOT NULL, `formatLabel` TEXT NOT NULL, `fileSize` INTEGER NOT NULL, `duration` INTEGER NOT NULL, `trashedAt` INTEGER NOT NULL)"
                )
                // Remove any legacy duplicate-URI rows before ensuring the unique URI index
                db.execSQL(
                    "DELETE FROM `songs` WHERE `id` NOT IN (SELECT MIN(`id`) FROM `songs` GROUP BY `uri`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_songs_uri` ON `songs` (`uri`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_playlist_song_cross_ref_songId` ON `playlist_song_cross_ref` (`songId`)"
                )
            }
        }

        private fun ensureSongsColumns(db: SupportSQLiteDatabase) {
            val existingColumns = HashSet<String>()
            db.query("PRAGMA table_info(`songs`)").use { cursor ->
                val nameIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameIdx >= 0) {
                        existingColumns.add(cursor.getString(nameIdx))
                    }
                }
            }
            if ("isFilteredMusic" !in existingColumns) {
                db.execSQL("ALTER TABLE `songs` ADD COLUMN `isFilteredMusic` INTEGER NOT NULL DEFAULT 0")
            }
            if ("isUserApprovedNasheed" !in existingColumns) {
                db.execSQL("ALTER TABLE `songs` ADD COLUMN `isUserApprovedNasheed` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): KarlukDatabase {
            val appContext = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    appContext,
                    KarlukDatabase::class.java,
                    DB_NAME
                )
                    .openHelperFactory(
                        SelfHealingOpenHelperFactory(
                            context = appContext,
                            delegate = FrameworkSQLiteOpenHelperFactory()
                        )
                    )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        internal fun resetInstanceForTesting() {
            synchronized(this) {
                runCatching { INSTANCE?.close() }
                INSTANCE = null
            }
        }
    }
}

private class SelfHealingOpenHelperFactory(
    private val context: Context,
    private val delegate: SupportSQLiteOpenHelper.Factory
) : SupportSQLiteOpenHelper.Factory {
    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        return SelfHealingOpenHelper(
            context = context,
            dbName = configuration.name,
            delegate = delegate.create(configuration)
        )
    }
}

private class SelfHealingOpenHelper(
    private val context: Context,
    private val dbName: String?,
    private val delegate: SupportSQLiteOpenHelper
) : SupportSQLiteOpenHelper {

    override val databaseName: String?
        get() = delegate.databaseName

    override fun setWriteAheadLoggingEnabled(enabled: Boolean) {
        delegate.setWriteAheadLoggingEnabled(enabled)
    }

    override val writableDatabase: SupportSQLiteDatabase
        get() = openWithRecovery { delegate.writableDatabase }

    override val readableDatabase: SupportSQLiteDatabase
        get() = openWithRecovery { delegate.readableDatabase }

    override fun close() {
        delegate.close()
    }

    private fun openWithRecovery(openBlock: () -> SupportSQLiteDatabase): SupportSQLiteDatabase {
        return try {
            openBlock()
        } catch (_: Throwable) {
            runCatching { delegate.close() }
            if (!dbName.isNullOrBlank()) {
                runCatching { context.deleteDatabase(dbName) }
                val dbFile = context.getDatabasePath(dbName)
                listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                    runCatching { java.io.File(dbFile.path + suffix).delete() }
                }
            }
            openBlock()
        }
    }
}


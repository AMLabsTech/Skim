package com.amlabstech.skim.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(entities = [SourceEntity::class, FeedItemEntity::class], version = 7)
@ConstructedBy(SkimDatabaseConstructor::class)
abstract class SkimDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao
    abstract fun feedItemDao(): FeedItemDao
}

@Suppress("KotlinNoActualForExpect")
expect object SkimDatabaseConstructor : RoomDatabaseConstructor<SkimDatabase> {
    override fun initialize(): SkimDatabase
}

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE sources ADD COLUMN xml TEXT NOT NULL DEFAULT ''")
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE sources DROP COLUMN xml")
        connection.execSQL("ALTER TABLE sources ADD COLUMN iconUrl TEXT")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `feed_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`sourceId` INTEGER NOT NULL, `guid` TEXT NOT NULL, `title` TEXT NOT NULL, `imageUrl` TEXT, " +
                    "`pubDate` TEXT, `link` TEXT, FOREIGN KEY(`sourceId`) REFERENCES `sources`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_feed_items_sourceId_guid` " +
                    "ON `feed_items` (`sourceId`, `guid`)",
        )
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        // pubDate changes from raw text to epoch millis. Items are re-fetched on the next refresh.
        connection.execSQL("DROP TABLE IF EXISTS `feed_items`")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `feed_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`sourceId` INTEGER NOT NULL, `guid` TEXT NOT NULL, `title` TEXT NOT NULL, `imageUrl` TEXT, " +
                    "`pubDate` INTEGER, `link` TEXT, FOREIGN KEY(`sourceId`) REFERENCES `sources`(`id`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_feed_items_sourceId_guid` " +
                    "ON `feed_items` (`sourceId`, `guid`)",
        )
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE feed_items ADD COLUMN isRead INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE feed_items ADD COLUMN isSaved INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE sources ADD COLUMN refreshIntervalMinutes INTEGER NOT NULL DEFAULT 30")
    }
}

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE sources ADD COLUMN lastRefreshedAt INTEGER")
    }
}

fun buildSkimDatabase(builder: RoomDatabase.Builder<SkimDatabase>): SkimDatabase =
    builder
        .addMigrations(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
        )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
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

@Database(entities = [SourceEntity::class], version = 2)
@ConstructedBy(SkimDatabaseConstructor::class)
abstract class SkimDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao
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

fun buildSkimDatabase(builder: RoomDatabase.Builder<SkimDatabase>): SkimDatabase =
    builder
        .addMigrations(MIGRATION_1_2)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

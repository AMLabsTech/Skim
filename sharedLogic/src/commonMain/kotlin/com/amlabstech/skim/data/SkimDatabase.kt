package com.amlabstech.skim.data

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(entities = [SourceEntity::class], version = 1)
@ConstructedBy(SkimDatabaseConstructor::class)
abstract class SkimDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao
}

@Suppress("KotlinNoActualForExpect")
expect object SkimDatabaseConstructor : RoomDatabaseConstructor<SkimDatabase> {
    override fun initialize(): SkimDatabase
}

fun buildSkimDatabase(builder: RoomDatabase.Builder<SkimDatabase>): SkimDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

package com.amlabstech.skim.data

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

private var instance: SkimDatabase? = null

fun getSkimDatabase(): SkimDatabase =
    instance ?: buildSkimDatabase(getDatabaseBuilder()).also { instance = it }

fun getSourceRepository(): SourceRepository =
    getSkimDatabase().let { SourceRepository(it.sourceDao(), it.feedItemDao()) }

@OptIn(ExperimentalForeignApi::class)
fun getDatabaseBuilder(): RoomDatabase.Builder<SkimDatabase> {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    val dbFilePath = requireNotNull(documentDirectory?.path) + "/skim.db"
    return Room.databaseBuilder<SkimDatabase>(
        name = dbFilePath,
    )
}
package com.amlabstech.skim.data

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

@Volatile
private var instance: SkimDatabase? = null

fun getSkimDatabase(context: Context): SkimDatabase =
    instance ?: synchronized(SkimDatabase::class) {
        instance ?: buildSkimDatabase(getDatabaseBuilder(context)).also { instance = it }
    }

fun getSourceRepository(context: Context): SourceRepository {
    initArticleNotifier(context)
    return getSkimDatabase(context).let { SourceRepository(it.sourceDao(), it.feedItemDao()) }
}

fun getDatabaseBuilder(context: Context): RoomDatabase.Builder<SkimDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("skim.db")
    return Room.databaseBuilder<SkimDatabase>(
        context = appContext,
        name = dbFile.absolutePath,
    )
}
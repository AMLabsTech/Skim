package com.amlabstech.skim.data

import kotlinx.coroutines.flow.Flow

class SourceRepository(private val sourceDao: SourceDao) {
    fun observeSources(): Flow<List<SourceEntity>> = sourceDao.observeAll()

    suspend fun addSource(name: String, url: String) {
        sourceDao.insert(SourceEntity(name = name, url = url))
    }
}

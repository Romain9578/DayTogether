package com.daytogether.app.data.repository

import android.content.Context
import com.daytogether.app.data.local.AppDatabase
import com.daytogether.app.data.local.ProfileDao
import com.daytogether.app.data.local.ProfileEntity
import com.daytogether.app.data.model.Profile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProfileRepository(private val dao: ProfileDao) {
    constructor(context: Context) : this(AppDatabase.getInstance(context).profileDao())

    val profiles: Flow<List<Profile>> = dao.observeAll().map { entities ->
        entities.map { Profile(it.id, it.name, it.color) }
    }

    val profileIdsWithEvents: Flow<Set<Long>> = dao.observeProfileIdsWithEvents().map { it.toSet() }

    suspend fun save(id: Long?, name: String, color: Int) {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty() && normalizedName.length <= Profile.MAX_NAME_LENGTH)
        if (id == null) {
            dao.insert(ProfileEntity(name = normalizedName, color = color))
        } else {
            dao.update(ProfileEntity(id, normalizedName, color))
        }
    }

    suspend fun delete(id: Long): Boolean = dao.delete(id) == 1
}

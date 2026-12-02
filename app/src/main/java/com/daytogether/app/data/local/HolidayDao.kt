package com.daytogether.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Entity(tableName = "public_holidays", primaryKeys = ["year", "date"])
data class HolidayEntity(val year: Int, val date: String, val name: String, val fetchedAt: Long)

@Dao
interface HolidayDao {
    @Query("SELECT * FROM public_holidays WHERE year = :year ORDER BY date")
    suspend fun findYear(year: Int): List<HolidayEntity>

    @Query("DELETE FROM public_holidays WHERE year = :year")
    suspend fun deleteYear(year: Int)

    @Insert
    suspend fun insertAll(holidays: List<HolidayEntity>)

    @Transaction
    suspend fun replaceYear(year: Int, holidays: List<HolidayEntity>) {
        deleteYear(year)
        insertAll(holidays)
    }
}

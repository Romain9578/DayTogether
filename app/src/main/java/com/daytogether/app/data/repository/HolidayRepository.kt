package com.daytogether.app.data.repository

import android.content.Context
import com.daytogether.app.data.local.AppDatabase
import com.daytogether.app.data.local.HolidayDao
import com.daytogether.app.data.local.HolidayEntity
import com.daytogether.app.data.remote.HolidayRemote
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class HolidayData(
    val dates: Map<LocalDate, String> = emptyMap(),
    val loading: Boolean = false,
    val unavailable: Boolean = false
)

internal class HolidayRepository(
    private val dao: HolidayDao,
    private val remote: HolidayRemote,
    private val now: () -> Long = System::currentTimeMillis
) {
    fun observeYear(year: Int) = flow {
        val cached = dao.findYear(year)
        if (cached.isFresh()) {
            emit(HolidayData(cached.toDates()))
            return@flow
        }
        emit(HolidayData(cached.toDates(), loading = true))
        val result = try {
            val refreshed = refreshLock.withLock {
                val latest = dao.findYear(year)
                if (latest.isFresh()) latest else {
                    val dates = remote.fetch(year)
                    val fetchedAt = now()
                    val rows = dates.map { (date, name) -> HolidayEntity(year, date.toString(), name, fetchedAt) }
                    dao.replaceYear(year, rows)
                    rows
                }
            }
            HolidayData(refreshed.toDates())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            HolidayData(cached.toDates(), unavailable = cached.isEmpty())
        }
        emit(result)
    }

    private fun List<HolidayEntity>.isFresh(): Boolean =
        firstOrNull()?.let { now() - it.fetchedAt in 0 until TimeUnit.DAYS.toMillis(30) } ?: false

    private fun List<HolidayEntity>.toDates() = associate { LocalDate.parse(it.date) to it.name }

    companion object {
        private val refreshLock = Mutex()
        private val remote by lazy { HolidayRemote.create() }

        fun from(context: Context) = HolidayRepository(AppDatabase.getInstance(context).holidayDao(), remote)
    }
}

package com.daytogether.app.data.repository

import android.content.Context
import com.daytogether.app.data.local.AppDatabase
import com.daytogether.app.data.local.HolidayDao
import com.daytogether.app.data.local.HolidayEntity
import com.daytogether.app.data.remote.HolidayRemote
import java.time.LocalDate
import java.time.format.DateTimeParseException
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
        val cached = try {
            readCache(year)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emit(HolidayData(unavailable = true))
            return@flow
        }
        if (cached.rows.isFresh() && !cached.invalidDates) {
            emit(HolidayData(cached.dates))
            return@flow
        }
        emit(HolidayData(cached.dates, loading = true))
        val result = try {
            val refreshed = refreshLock.withLock {
                val latest = readCache(year)
                if (latest.rows.isFresh() && !latest.invalidDates) latest.dates else {
                    val dates = remote.fetch(year)
                    val fetchedAt = now()
                    val rows = dates.map { (date, name) -> HolidayEntity(year, date.toString(), name, fetchedAt) }
                    dao.replaceYear(year, rows)
                    dates
                }
            }
            HolidayData(refreshed)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            HolidayData(cached.dates, unavailable = cached.dates.isEmpty())
        }
        emit(result)
    }

    private fun List<HolidayEntity>.isFresh(): Boolean =
        firstOrNull()?.let { now() - it.fetchedAt in 0 until TimeUnit.DAYS.toMillis(30) } ?: false

    private data class CachedYear(
        val rows: List<HolidayEntity>,
        val dates: Map<LocalDate, String>
    ) {
        val invalidDates: Boolean get() = rows.size != dates.size
    }

    private suspend fun readCache(year: Int): CachedYear {
        val rows = dao.findYear(year)
        val dates = rows.mapNotNull { row ->
            val date = try {
                LocalDate.parse(row.date)
            } catch (_: DateTimeParseException) {
                null
            }
            date?.takeIf { it.year == year && row.name.isNotBlank() }?.let { it to row.name }
        }.toMap()
        return CachedYear(rows, dates)
    }

    companion object {
        private val refreshLock = Mutex()
        private val remote by lazy { HolidayRemote.create() }

        fun from(context: Context) = HolidayRepository(AppDatabase.getInstance(context).holidayDao(), remote)
    }
}

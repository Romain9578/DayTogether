package com.daytogether.app.data.repository

import com.daytogether.app.data.local.HolidayDao
import com.daytogether.app.data.local.HolidayEntity
import com.daytogether.app.data.remote.HolidayRemote
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test

class HolidayRepositoryTest {
    private val cache = TestHolidayDao()
    private var now = 0L
    private val paths = mutableListOf<String>()
    private var response: (Interceptor.Chain) -> Response = { chain ->
        val year = chain.request().url.pathSegments.last().substringBefore(".json")
        json(chain, """{"$year-12-25":"Jour de Noël","$year-01-01":"1er janvier"}""")
    }
    private val remote = HolidayRemote.create(OkHttpClient.Builder().addInterceptor { chain ->
        paths.add(chain.request().url.encodedPath)
        response(chain)
    }.build())
    private val repository = HolidayRepository(cache, remote) { now }

    @Test
    fun requestsDifferentYearsAndConvertsOfficialDates() = runBlocking {
        val first = repository.observeYear(2027).toList().last()
        val second = repository.observeYear(2028).toList().last()

        assertEquals("Jour de Noël", first.dates[LocalDate.of(2027, 12, 25)])
        assertEquals("1er janvier", second.dates[LocalDate.of(2028, 1, 1)])
        assertEquals(listOf("/jours-feries/metropole/2027.json", "/jours-feries/metropole/2028.json"), paths)
        assertEquals(setOf(2027, 2028), cache.years.keys)
    }

    @Test
    fun freshCacheWorksOfflineWithoutAnotherRequest() = runBlocking {
        val initial = repository.observeYear(2027).toList().last()
        response = { throw IOException("offline") }
        val reopened = HolidayRepository(cache, remote) { now }

        assertEquals(initial, reopened.observeYear(2027).toList().single())
        assertEquals(1, paths.size)
    }

    @Test
    fun retainsStaleCacheWhenRefreshFails() = runBlocking {
        val initial = repository.observeYear(2027).toList().last()
        now = TimeUnit.DAYS.toMillis(31)
        response = { throw IOException("offline") }

        val states = repository.observeYear(2027).toList()
        assertTrue(states.first().loading)
        assertEquals(initial, states.last())
        assertEquals(2, paths.size)
        assertEquals(0L, cache.years.getValue(2027).first().fetchedAt)
    }

    @Test
    fun returnsUnavailableForHttpErrorWithNoCacheAndAllowsRetry() = runBlocking {
        response = { json(it, "{}", 503) }
        val failure = repository.observeYear(2027).toList().last()
        assertTrue(failure.unavailable)
        assertTrue(failure.dates.isEmpty())
        assertTrue(cache.years.isEmpty())

        response = { json(it, """{"2027-01-01":"1er janvier"}""") }
        assertFalse(repository.observeYear(2027).toList().last().unavailable)
        assertTrue(cache.years.containsKey(2027))
    }

    @Test
    fun rejectsMalformedEmptyOrInvalidPayloadsWithoutCaching() = runBlocking {
        for (invalid in listOf(
            "{", "{}", "[]", """{"2027-02-30":"Impossible"}""",
            """{"2026-07-14":"Autre année"}""", """{"2027-07-14":null}""",
            """{"2027-07-14":24}""", """{"2027-07-14":"  "}"""
        )) {
            response = { json(it, invalid) }
            val result = repository.observeYear(2027).toList().last()
            assertTrue(invalid, result.unavailable)
            assertTrue(invalid, result.dates.isEmpty())
            assertTrue(invalid, cache.years.isEmpty())
        }
    }

    @Test
    fun firstRoomReadFailureIsUnavailableAndRetryCanRecover() = runBlocking {
        cache.readFailure = IOException("storage unavailable")
        assertTrue(repository.observeYear(2027).toList().single().unavailable)
        assertTrue(paths.isEmpty())

        cache.readFailure = null
        assertFalse(repository.observeYear(2027).toList().last().unavailable)
        assertEquals(1, paths.size)
    }

    @Test
    fun corruptCacheKeepsValidDatesWhenNetworkIsUnavailable() = runBlocking {
        cache.years[2027] = listOf(
            HolidayEntity(2027, "2027-01-01", "1er janvier", now),
            HolidayEntity(2027, "2027-02-30", "Invalide", now)
        )
        response = { throw IOException("offline") }

        val state = repository.observeYear(2027).toList().last()
        assertEquals(mapOf(LocalDate.of(2027, 1, 1) to "1er janvier"), state.dates)
        assertFalse(state.unavailable)
    }

    @Test
    fun corruptOnlyCacheIsUnavailableOffline() = runBlocking {
        cache.years[2027] = listOf(HolidayEntity(2027, "invalid", "Invalide", now))
        response = { throw IOException("offline") }
        val state = repository.observeYear(2027).toList().last()
        assertTrue(state.unavailable)
        assertTrue(state.dates.isEmpty())
    }

    @Test
    fun firstRoomReadCancellationIsPropagated(): Unit = runBlocking {
        val cancellation = CancellationException("screen left")
        cache.readFailure = cancellation
        assertSame(cancellation, runCatching { repository.observeYear(2027).toList() }.exceptionOrNull())
    }

    private fun json(chain: Interceptor.Chain, payload: String, status: Int = 200): Response =
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(status)
            .message("Test response")
            .body(payload.toResponseBody("application/json".toMediaType()))
            .build()

    private class TestHolidayDao : HolidayDao {
        val years = mutableMapOf<Int, List<HolidayEntity>>()

        var readFailure: Exception? = null

        override suspend fun findYear(year: Int): List<HolidayEntity> {
            readFailure?.let { throw it }
            return years[year].orEmpty()
        }

        override suspend fun deleteYear(year: Int) {
            years.remove(year)
        }

        override suspend fun insertAll(holidays: List<HolidayEntity>) {
            holidays.groupBy { it.year }.forEach { (year, rows) -> years[year] = rows }
        }
    }
}

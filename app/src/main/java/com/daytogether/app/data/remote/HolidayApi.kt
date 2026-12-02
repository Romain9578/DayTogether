package com.daytogether.app.data.remote

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.Strictness
import java.time.LocalDate
import java.time.format.DateTimeParseException
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

internal interface HolidayApi {
    @GET("jours-feries/metropole/{year}.json")
    suspend fun getYear(@Path("year") year: Int): JsonObject
}

internal class HolidayRemote(private val api: HolidayApi) {
    suspend fun fetch(year: Int): Map<LocalDate, String> {
        val entries = api.getYear(year).entrySet()
        require(entries.isNotEmpty())
        return entries.associate { (key, value) ->
            val date = try {
                LocalDate.parse(key)
            } catch (failure: DateTimeParseException) {
                throw IllegalArgumentException("Invalid holiday date", failure)
            }
            require(date.year == year && value.isJsonPrimitive && value.asJsonPrimitive.isString)
            val name = value.asString.trim()
            require(name.isNotEmpty())
            date to name
        }
    }

    companion object {
        fun create(client: OkHttpClient = OkHttpClient()): HolidayRemote {
            val gson = GsonBuilder().setStrictness(Strictness.STRICT).create()
            return HolidayRemote(
                Retrofit.Builder()
                    .baseUrl("https://calendrier.api.gouv.fr/")
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build()
                    .create(HolidayApi::class.java)
            )
        }
    }
}

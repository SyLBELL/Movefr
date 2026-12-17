package id.atmosphere.weather.data

import android.content.Context
import androidx.room.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

@Entity(tableName = "saved_places", primaryKeys = ["latitude", "longitude"])
data class SavedPlace(@ColumnInfo val latitude: Double, @ColumnInfo val longitude: Double, val name: String)

@Entity(tableName = "forecast_cache", primaryKeys = ["latitude", "longitude"])
data class CachedForecast(val latitude: Double, val longitude: Double, val payload: String, val savedAt: Long)

@Dao interface AtmosphereDao {
    @Query("SELECT * FROM saved_places ORDER BY name") fun observePlaces(): kotlinx.coroutines.flow.Flow<List<SavedPlace>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun savePlace(place: SavedPlace)
    @Delete suspend fun removePlace(place: SavedPlace)
    @Query("SELECT * FROM forecast_cache WHERE latitude=:lat AND longitude=:lon LIMIT 1") suspend fun cache(lat: Double, lon: Double): CachedForecast?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putCache(cache: CachedForecast)
}

@Database(entities = [SavedPlace::class, CachedForecast::class], version = 1, exportSchema = false)
abstract class AtmosphereDatabase : RoomDatabase() {
    abstract fun dao(): AtmosphereDao
    companion object {
        @Volatile private var instance: AtmosphereDatabase? = null
        fun get(context: Context): AtmosphereDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AtmosphereDatabase::class.java, "atmosphere.db").build().also { instance = it }
        }
    }
}

class WeatherRepository(private val dao: AtmosphereDao) {
    fun observePlaces() = dao.observePlaces()
    suspend fun savePlace(place: Place) = dao.savePlace(SavedPlace(place.latitude, place.longitude, place.name))
    suspend fun removePlace(latitude: Double, longitude: Double) = dao.removePlace(SavedPlace(latitude, longitude, ""))
    suspend fun searchPlaces(query: String): List<Place> = WeatherClient.geocoding.search(query.trim())
        .results.map { Place(listOfNotNull(it.name, it.admin1).distinct().joinToString(", "), it.latitude, it.longitude) }
    suspend fun forecast(place: Place, refresh: Boolean = false): Pair<ForecastResponse, Boolean> {
        val existing = dao.cache(place.latitude, place.longitude)
        if (!refresh && existing != null && System.currentTimeMillis() - existing.savedAt < CACHE_TTL_MS) {
            runCatching { Json.decodeFromString<ForecastResponse>(existing.payload) }.getOrNull()?.let { return it to true }
        }
        return try {
            val result = WeatherClient.api.forecast(place.latitude, place.longitude)
            dao.putCache(CachedForecast(place.latitude, place.longitude, Json.encodeToString(result), System.currentTimeMillis()))
            result to false
        } catch (error: Exception) {
            val cached = dao.cache(place.latitude, place.longitude) ?: throw error
            Json.decodeFromString<ForecastResponse>(cached.payload) to true
        }
    }

    private companion object { const val CACHE_TTL_MS = 30 * 60 * 1000L }
}

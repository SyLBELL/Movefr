package id.atmosphere.weather.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class WeatherRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        val repo = WeatherRepository(AtmosphereDatabase.get(applicationContext).dao())
        JavaPlaces.take(5).forEach { repo.forecast(it, refresh = true) }
        Result.success()
    } catch (_: Exception) { Result.retry() }
}

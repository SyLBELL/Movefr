package id.atmosphere.weather

import android.app.Application
import androidx.work.*
import id.atmosphere.weather.data.AtmosphereDatabase
import id.atmosphere.weather.data.WeatherRefreshWorker
import java.util.concurrent.TimeUnit

class AtmosphereApp : Application() {
    val database by lazy { AtmosphereDatabase.get(this) }
    override fun onCreate() {
        super.onCreate()
        val request = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(6, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("forecast-refresh", ExistingPeriodicWorkPolicy.KEEP, request)
    }
}

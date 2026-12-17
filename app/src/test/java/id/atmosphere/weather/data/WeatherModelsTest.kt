package id.atmosphere.weather.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherModelsTest {
    @Test fun labelsKnownOpenMeteoCodes() {
        assertEquals("Clear sky", weatherLabel(0))
        assertEquals("Thunderstorm", weatherLabel(95))
        assertEquals("Weather", weatherLabel(null))
    }
}

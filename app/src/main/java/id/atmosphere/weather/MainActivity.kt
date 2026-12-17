package id.atmosphere.weather

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import id.atmosphere.weather.data.*
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val Ink = Color(0xFF09131D)
private val Panel = Color(0xFF142331)
private val Aqua = Color(0xFF62D6CF)
private val Muted = Color(0xFF9AAAB7)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapLibre.getInstance(this)
        val repo = WeatherRepository((application as AtmosphereApp).database.dao())
        setContent { AtmosphereTheme { AtmosphereHome(repo) } }
    }
}

@Composable private fun AtmosphereTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Aqua, background = Ink, surface = Panel, onSurface = Color.White), content = content)
}

private enum class Tab(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Map("Map", Icons.Default.Map), Forecast("Forecast", Icons.Default.WbSunny), Radar("Radar", Icons.Default.Radar), Planner("Planner", Icons.Default.Terrain), Downloads("More", Icons.Default.CloudDownload)
}

@Composable private fun AtmosphereHome(repo: WeatherRepository) {
    var tab by remember { mutableStateOf(Tab.Map) }
    var place by remember { mutableStateOf(JavaPlaces[3]) }
    var forecast by remember { mutableStateOf<ForecastResponse?>(null) }
    var fromCache by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var hour by remember { mutableIntStateOf(0) }
    var layer by remember { mutableStateOf("Wind") }
    var baseSatellite by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    val favorites by repo.observePlaces().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
            .addOnSuccessListener { location -> if (location != null) load(Place("My location", location.latitude, location.longitude)) }
    }

    fun load(selected: Place, refresh: Boolean = false) {
        place = selected; busy = true; message = null
        scope.launch {
            try { val (data, cached) = repo.forecast(selected, refresh); forecast = data; fromCache = cached }
            catch (e: Exception) { message = "Forecast unavailable. Check your connection and try again." }
            finally { busy = false }
        }
    }
    LaunchedEffect(Unit) { load(place) }
    Scaffold(containerColor = Ink, bottomBar = {
        NavigationBar(containerColor = Panel) {
            Tab.entries.forEach { item -> NavigationBarItem(selected = tab == item, onClick = { tab = item }, icon = { Icon(item.icon, null) }, label = { Text(item.title) }) }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Header(place, fromCache, favorites.map { Place(it.name, it.latitude, it.longitude) }, onSearch = { searchOpen = true }, onLocation = {
                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (fine || coarse) LocationServices.getFusedLocationProviderClient(context)
                    .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
                    .addOnSuccessListener { location -> if (location != null) load(Place("My location", location.latitude, location.longitude)) }
                else locationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }, onFavorite = {
                scope.launch { if (favorites.any { saved -> saved.latitude == place.latitude && saved.longitude == place.longitude }) repo.removePlace(place.latitude, place.longitude) else repo.savePlace(place) }
            }, onRefresh = { load(place, true) }, onSelect = { load(it) })
            when (tab) {
                Tab.Map -> MapScreen(place, forecast, hour, layer, { layer = it }, baseSatellite, { baseSatellite = it }, { hour = it })
                Tab.Forecast -> ForecastScreen(place, forecast, fromCache, busy, message, { load(place, true) }, { hour = it })
                Tab.Radar -> RadarScreen(forecast)
                Tab.Planner -> PlannerScreen(place, forecast)
                Tab.Downloads -> DownloadsScreen()
            }
        }
    }
    if (searchOpen) PlaceSearchDialog(repo, onSelect = { searchOpen = false; load(it) }, onDismiss = { searchOpen = false })
}

@Composable private fun Header(place: Place, offline: Boolean, favorites: List<Place>, onSearch: () -> Unit, onLocation: () -> Unit, onFavorite: () -> Unit, onRefresh: () -> Unit, onSelect: (Place) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var favoriteMenu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("ATMOSPHERE", color = Aqua, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Box {
                TextButton(onClick = { expanded = true }, contentPadding = PaddingValues(0.dp)) {
                    Text("${place.name}  ▾", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
                DropdownMenu(expanded, { expanded = false }) { JavaPlaces.forEach { p -> DropdownMenuItem(text = { Text(p.name) }, onClick = { expanded = false; onSelect(p) }) } }
            }
        }
        Box {
            IconButton(onClick = { favoriteMenu = true }) { Icon(Icons.Default.Star, "Favorite locations", tint = Aqua) }
            DropdownMenu(favoriteMenu, { favoriteMenu = false }) {
                DropdownMenuItem(text = { Text(if (favorites.any { it.name == place.name }) "Remove ${place.name}" else "Save ${place.name}") }, onClick = { favoriteMenu = false; onFavorite() })
                if (favorites.isNotEmpty()) {
                    HorizontalDivider()
                    favorites.forEach { saved -> DropdownMenuItem(text = { Text("★ ${saved.name}") }, onClick = { favoriteMenu = false; onSelect(saved) }) }
                }
            }
        }
        IconButton(onClick = onSearch) { Icon(Icons.Default.Search, "Search places", tint = Aqua) }
        IconButton(onClick = onLocation) { Icon(Icons.Default.MyLocation, "Current location", tint = Aqua) }
        if (offline) Text("CACHED", color = Aqua, fontSize = 10.sp, modifier = Modifier.padding(end = 8.dp))
        IconButton(onClick = onRefresh) { Icon(Icons.Default.Refresh, "Refresh forecast", tint = Aqua) }
    }
}

@Composable private fun PlaceSearchDialog(repo: WeatherRepository, onSelect: (Place) -> Unit, onDismiss: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Find a place") }, text = {
        Column {
            OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("City or place") }, singleLine = true)
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Aqua)
            error?.let { Text(it, color = Color(0xFFFF9C8E), fontSize = 12.sp) }
            results.forEach { place -> TextButton(onClick = { onSelect(place) }) { Text("${place.name} · ${"%.3f".format(place.latitude)}, ${"%.3f".format(place.longitude)}") } }
        }
    }, confirmButton = {
        TextButton(onClick = {
            if (query.isNotBlank()) scope.launch {
                loading = true; error = null
                try { results = repo.searchPlaces(query); if (results.isEmpty()) error = "No matching places found." }
                catch (_: Exception) { error = "Search failed. Check your connection." }
                finally { loading = false }
            }
        }) { Text("Search") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}

@Composable private fun MapScreen(place: Place, weather: ForecastResponse?, hour: Int, layer: String, onLayer: (String) -> Unit, satellite: Boolean, onSatellite: (Boolean) -> Unit, onHour: (Int) -> Unit) {
    var showLayers by remember { mutableStateOf(false) }
    var showBases by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        JavaMap(place, satellite, Modifier.fillMaxSize())
        Column(Modifier.align(Alignment.TopStart).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(color = Panel.copy(alpha = .94f), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("${weather?.current?.temperature?.toInt() ?: "--"}°", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text(weatherLabel(weather?.current?.weatherCode), color = Muted, fontSize = 12.sp)
                }
            }
            Surface(color = Panel.copy(alpha = .94f), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text("$layer · ${place.name}", color = Aqua, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(layerValue(layer, weather, hour), color = Color.White, fontSize = 14.sp)
                    Text("Point forecast", color = Muted, fontSize = 9.sp)
                }
            }
            SmallMapButton("$layer layer", Icons.Default.Layers) { showLayers = true }
            SmallMapButton(if (satellite) "Satellite" else "Street map", Icons.Default.Map) { showBases = true }
        }
        Surface(color = Panel.copy(alpha = .96f), shape = RoundedCornerShape(18.dp), modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${timeAt(weather, hour)} · ${place.name}", color = Color.White, fontSize = 13.sp)
                    Text("${weather?.hourly?.windSpeed?.getOrNull(hour)?.toInt() ?: weather?.current?.windSpeed?.toInt() ?: "--"} km/h wind", color = Aqua, fontSize = 12.sp)
                }
                Slider(value = hour.toFloat(), onValueChange = { onHour(it.toInt()) }, valueRange = 0f..47f, steps = 46, colors = SliderDefaults.colors(thumbColor = Aqua, activeTrackColor = Aqua))
                Text("Forecast values at ${place.name}. Field overlays require gridded forecast data.", color = Muted, fontSize = 10.sp)
            }
        }
    }
    if (showLayers) ChoiceDialog("Weather layer", listOf("Wind", "Temperature", "Rain", "Clouds", "Humidity", "Pressure", "UV", "Visibility", "CAPE"), layer, { onLayer(it); showLayers = false }, { showLayers = false })
    if (showBases) ChoiceDialog("Map style", listOf("Street map", "Satellite imagery requires a provider"), "Street map", { if (it == "Street map") onSatellite(false); showBases = false }, { showBases = false })
}

@Composable private fun JavaMap(place: Place, satellite: Boolean, modifier: Modifier) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var positionedPlace by remember { mutableStateOf<Place?>(null) }
    AndroidView(modifier = modifier, factory = { context ->
        MapView(context).also { view ->
            mapView = view
            view.onCreate(null)
            view.getMapAsync { map -> map.setStyle(Style.Builder().fromJson(osmStyle)) {
                map.uiSettings.isCompassEnabled = true
                map.uiSettings.isAttributionEnabled = true
                map.cameraPosition = CameraPosition.Builder().target(LatLng(place.latitude, place.longitude)).zoom(6.4).build()
                positionedPlace = place
            } }
        }
    }, update = { view ->
        if (positionedPlace != place) {
            positionedPlace = place
            view.getMapAsync { it.animateCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLng(LatLng(place.latitude, place.longitude))) }
        }
    })
    DisposableEffect(lifecycle, mapView) {
        val view = mapView
        val observer = LifecycleEventObserver { _, event -> when (event) {
            Lifecycle.Event.ON_START -> view?.onStart(); Lifecycle.Event.ON_RESUME -> view?.onResume(); Lifecycle.Event.ON_PAUSE -> view?.onPause(); Lifecycle.Event.ON_STOP -> view?.onStop(); else -> Unit
        } }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view?.onStart()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view?.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view?.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view?.onStop()
            view?.onDestroy()
        }
    }
}

private val osmStyle = """{"version":8,"sources":{"osm":{"type":"raster","tiles":["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],"tileSize":256,"attribution":"© OpenStreetMap contributors"}},"layers":[{"id":"background","type":"background","paint":{"background-color":"#d8e2df"}},{"id":"osm","type":"raster","source":"osm"}]}"""

@Composable private fun SmallMapButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, click: () -> Unit) {
    FilledTonalButton(onClick = click, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp), colors = ButtonDefaults.filledTonalButtonColors(containerColor = Panel.copy(alpha = .95f), contentColor = Color.White)) { Icon(icon, null, Modifier.size(17.dp)); Spacer(Modifier.width(6.dp)); Text(text, fontSize = 12.sp) }
}

@Composable private fun ChoiceDialog(title: String, options: List<String>, selected: String, choose: (String) -> Unit, close: () -> Unit) {
    AlertDialog(onDismissRequest = close, title = { Text(title) }, text = { Column { options.forEach { option -> TextButton(onClick = { choose(option) }) { Text(if (selected == option) "✓  $option" else option) } } } }, confirmButton = { TextButton(onClick = close) { Text("Close") } })
}

@Composable private fun ForecastScreen(place: Place, forecast: ForecastResponse?, offline: Boolean, busy: Boolean, error: String?, refresh: () -> Unit, onHour: (Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item { if (busy && forecast == null) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Aqua)
            error?.let { Text(it, color = Color(0xFFFF9C8E), modifier = Modifier.padding(vertical = 8.dp)) }
              Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text("7 day outlook", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold); Text(if (offline) "Cached · Open-Meteo" else "Open-Meteo", color = Muted, fontSize = 11.sp) }
            forecast?.current?.let { CurrentCard(it) } ?: EmptyCard("No forecast loaded", "Connect to the internet and refresh to get a forecast.")
            Spacer(Modifier.height(16.dp)); Text("NEXT 24 HOURS", color = Aqua, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp)); HourStrip(forecast, onHour)
            Spacer(Modifier.height(18.dp)); Text("FORECAST TRENDS", color = Aqua, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            forecast?.hourly?.let { hourly ->
                ForecastChart("Temperature", hourly.temperature, "°", Color(0xFFFFB56B))
                ForecastChart("Wind speed", hourly.windSpeed, " km/h", Aqua)
                ForecastChart("Rain probability", hourly.precipitationProbability.map { it?.toDouble() }, "%", Color(0xFF74AFFF))
            }
            Spacer(Modifier.height(20.dp)); Text("DAILY", color = Aqua, fontWeight = FontWeight.Bold, fontSize = 12.sp); Spacer(Modifier.height(8.dp))
        }
        items(forecast?.daily?.time?.indices?.toList() ?: emptyList()) { index -> DailyRow(forecast!!.daily!!, index) }
        item { Spacer(Modifier.height(24.dp)); Text("Source: Open-Meteo forecast API. Conditions are model forecasts, not observations.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(bottom = 20.dp)) }
    }
}

@Composable private fun CurrentCard(current: Current) {
    Surface(color = Panel, shape = RoundedCornerShape(20.dp)) { Column(Modifier.fillMaxWidth().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("${current.temperature?.toInt() ?: "--"}°", color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Light); Spacer(Modifier.width(14.dp)); Column { Text(weatherLabel(current.weatherCode), color = Color.White, fontSize = 17.sp); Text("Feels like ${current.apparentTemperature?.toInt() ?: "--"}°", color = Muted) } }
        Spacer(Modifier.height(18.dp)); Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Metric("Wind", "${current.windSpeed?.toInt() ?: "--"} km/h", "gust ${current.windGusts?.toInt() ?: "--"}")
            Metric("Humidity", "${current.humidity ?: "--"}%", "relative")
            Metric("Rain", "${current.precipitation ?: "--"} mm", "current")
        }
    } }
}

@Composable private fun Metric(label: String, value: String, detail: String) { Column { Text(label, color = Muted, fontSize = 11.sp); Text(value, color = Color.White, fontWeight = FontWeight.SemiBold); Text(detail, color = Muted, fontSize = 10.sp) } }
@Composable private fun ForecastChart(title: String, source: List<Double?>, unit: String, color: Color) {
    val values = source.take(24).mapIndexedNotNull { i, value -> value?.let { i to it } }
    val min = values.minOfOrNull { it.second } ?: 0.0
    val max = values.maxOfOrNull { it.second } ?: 1.0
    Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(title, color = Color.White, fontSize = 13.sp); Text("${"%.0f".format(max)}$unit", color = Muted, fontSize = 11.sp) }
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(52.dp).padding(top = 5.dp)) {
                if (values.size > 1) {
                    val span = (max - min).coerceAtLeast(1.0)
                    val dx = size.width / (values.size - 1)
                    values.zipWithNext().forEachIndexed { i, pair ->
                        val y1 = size.height - (((pair.first.second - min) / span).toFloat() * size.height)
                        val y2 = size.height - (((pair.second.second - min) / span).toFloat() * size.height)
                        drawLine(color, androidx.compose.ui.geometry.Offset(i * dx, y1), androidx.compose.ui.geometry.Offset((i + 1) * dx, y2), strokeWidth = 3f, cap = StrokeCap.Round)
                    }
                }
            }
        }
    }
}
@Composable private fun HourStrip(data: ForecastResponse?, select: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (0..23).forEach { i -> val time = data?.hourly?.time?.getOrNull(i); Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.clickable { select(i) }) { Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(time?.takeLast(5) ?: "--:--", color = Muted, fontSize = 11.sp); Text("${data?.hourly?.temperature?.getOrNull(i)?.toInt() ?: "--"}°", color = Color.White, fontSize = 17.sp); Text("${data?.hourly?.precipitationProbability?.getOrNull(i) ?: 0}%", color = Aqua, fontSize = 10.sp) } } }
    }
}
@Composable private fun DailyRow(d: Daily, i: Int) { Surface(color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) { Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Text(d.time.getOrNull(i)?.let { runCatching { java.time.LocalDate.parse(it).format(DateTimeFormatter.ofPattern("EEE, d MMM")) }.getOrNull() } ?: "Day", color = Color.White, modifier = Modifier.weight(1f)); Text(weatherLabel(d.weatherCode.getOrNull(i)), color = Muted, modifier = Modifier.weight(1f), fontSize = 12.sp); Text("${d.min.getOrNull(i)?.toInt() ?: "--"}° / ${d.max.getOrNull(i)?.toInt() ?: "--"}°", color = Color.White); Spacer(Modifier.width(10.dp)); Text("${d.rainChance.getOrNull(i) ?: 0}%", color = Aqua) } } }
@Composable private fun EmptyCard(title: String, body: String) { Surface(color = Panel, shape = RoundedCornerShape(16.dp)) { Column(Modifier.padding(18.dp)) { Text(title, color = Color.White); Text(body, color = Muted, fontSize = 13.sp) } } }

@Composable private fun RadarScreen(data: ForecastResponse?) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Radar & layers", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        EmptyCard("No radar source configured", "Open-Meteo supplies point forecasts, not radar imagery or gridded map tiles. Add a licensed BMKG or radar tile endpoint before showing radar overlays.")
        Text("Available at selected point", color = Aqua, fontWeight = FontWeight.Bold)
        listOf("Wind" to "${data?.current?.windSpeed ?: "--"} km/h · ${data?.current?.windDirection ?: "--"}°", "Gusts" to "${data?.current?.windGusts ?: "--"} km/h", "Cloud cover" to "${data?.current?.cloudCover ?: "--"}%", "Pressure" to "${data?.current?.pressure ?: "--"} hPa").forEach { (label, value) -> Surface(color = Panel, shape = RoundedCornerShape(12.dp)) { Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) { Text(label, color = Muted); Text(value, color = Color.White) } } }
    }
}

@Composable private fun PlannerScreen(place: Place, data: ForecastResponse?) {
    val activities = listOf("Cycling" to listOf("Wind speed", "Gusts", "Direction", "Rain", "Temperature"), "Running" to listOf("Temperature", "Feels like", "Humidity", "UV", "Rain"), "Hiking" to listOf("Rain", "Gusts", "Temperature", "Visibility", "CAPE"), "Astrophotography" to listOf("Cloud cover", "Humidity", "Visibility"))
    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Activity planner", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold); Text("Forecast cues for ${place.name}. Use your own judgement for safety.", color = Muted, fontSize = 12.sp) }
        items(activities) { (name, factors) -> Surface(color = Panel, shape = RoundedCornerShape(18.dp)) { Column(Modifier.padding(16.dp)) { Text(name, color = Aqua, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp)); Text(factors.joinToString("  ·  "), color = Muted, fontSize = 12.sp); Spacer(Modifier.height(8.dp)); Text("${data?.current?.temperature?.toInt() ?: "--"}°  ·  wind ${data?.current?.windSpeed?.toInt() ?: "--"} km/h  ·  rain ${data?.current?.precipitation ?: "--"} mm", color = Color.White, fontSize = 13.sp) } } }
    }
}

@Composable private fun DownloadsScreen() {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Offline & settings", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        EmptyCard("Forecast cache", "Successful forecasts are saved locally and used when offline. Background refresh runs every 6 hours when connected.")
        EmptyCard("Map downloads", "Offline map downloading is disabled for the public OpenStreetMap tile server. Configure a provider whose license permits offline packs to enable it.")
        EmptyCard("Satellite imagery", "No imagery provider is configured. Choose a provider with a suitable license and supply its style URL in app settings.")
        Text("App version 1.0.0 · Data provider: Open-Meteo · Base map: © OpenStreetMap contributors", color = Muted, fontSize = 11.sp)
    }
}

private fun timeAt(data: ForecastResponse?, index: Int): String = data?.hourly?.time?.getOrNull(index)?.takeLast(5) ?: "Now"

private fun layerValue(layer: String, data: ForecastResponse?, hour: Int): String {
    val c = data?.current
    val h = data?.hourly
    return when (layer) {
        "Wind" -> "${h?.windSpeed?.getOrNull(hour)?.toInt() ?: c?.windSpeed?.toInt() ?: "--"} km/h · ${h?.windDirection?.getOrNull(hour) ?: c?.windDirection ?: "--"}°"
        "Temperature" -> "${h?.temperature?.getOrNull(hour)?.toInt() ?: c?.temperature?.toInt() ?: "--"}°C"
        "Rain" -> "${h?.precipitationProbability?.getOrNull(hour) ?: "--"}% chance"
        "Clouds" -> "${h?.cloudCover?.getOrNull(hour) ?: c?.cloudCover ?: "--"}%"
        "Humidity" -> "${h?.humidity?.getOrNull(hour) ?: c?.humidity ?: "--"}%"
        "Pressure" -> "${c?.pressure?.toInt() ?: "--"} hPa"
        "UV" -> "${h?.uvIndex?.getOrNull(hour)?.let { "%.1f".format(it) } ?: "--"}"
        "Visibility" -> "${h?.visibility?.getOrNull(hour)?.div(1000)?.toInt() ?: "--"} km"
        "CAPE" -> "${h?.cape?.getOrNull(hour)?.toInt() ?: "--"} J/kg"
        else -> "Provider required"
    }
}

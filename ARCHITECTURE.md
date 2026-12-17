# Architecture

The initial codebase is a single Android application module with boundaries between presentation (`MainActivity` Compose screens), weather transport (`OpenMeteoApi`), persistence (`AtmosphereDatabase`), and repository (`WeatherRepository`). This keeps the executable slice small while leaving clean seams for later module extraction.

`WeatherRepository` reads cached forecast data first and falls back to the network, then stores successful responses in Room. WorkManager periodically refreshes a handful of Java city forecasts when connected. Compose screens consume repository results and do not call the API directly.

The MapLibre map uses an OSM raster style and remains independently interactive. The hourly timeline controls point forecast display. It does not claim to render a continuous gridded weather field.

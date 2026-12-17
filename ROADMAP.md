# Roadmap

1. Establish a reproducible local build and run CI; add repository/UI and API parsing tests.
2. Add location permission flow, GPS recentering, geocoding search, saved/favorite locations, and cache age controls.
3. Select licensed raster/vector and satellite providers; add offline region downloads only within their terms.
4. Add gridded forecast ingestion and map-projected weather overlays with legends, units, timestamps, and opacity controls.
5. Implement wind particles from real U/V vector grids, using a GPU-friendly renderer and pausing when inactive.
6. Add verified radar/BMKG sources, model selection/comparison, provider attribution, and source-specific variable coverage.
7. Add planner location/date saving, configurable thresholds and notifications with clear safety limitations.
8. Split the application into domain/data/feature modules and add release signing through GitHub Secrets.

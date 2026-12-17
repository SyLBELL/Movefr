# Data sources

## Open-Meteo

Current, hourly, and daily values are requested from the Open-Meteo forecast endpoint using `Asia/Jakarta` time and km/h wind units. Missing fields are nullable. Attribution is shown in the forecast screen. Review Open-Meteo's current [terms and attribution requirements](https://open-meteo.com/en/terms) before distributing the app.

## OpenStreetMap

The map displays OpenStreetMap raster tiles and attribution. The public standard tile service has limited capacity and is not an offline tile source. Do not bulk-download, prefetch, or offer offline packs from it. Configure a suitable tile provider for production usage.

Satellite, radar, BMKG datasets, ECMWF, NOAA, and gridded model overlays are not configured. They require endpoint, licensing, usage policy, and data format review before implementation.

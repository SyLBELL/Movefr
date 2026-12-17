# Offline storage

Forecast JSON is stored by latitude/longitude in Room and reused if the network request fails. A cached response is labeled as saved data in the UI; timestamps are retained for future freshness controls. WorkManager refreshes configured locations every six hours when network connectivity is available.

Map tile packs are not downloaded. Public OpenStreetMap tiles must not be bulk cached. An offline provider should be selected and its permitted region/zoom limits implemented before map downloads are exposed. Cache expiration and cleanup UI remain future work.

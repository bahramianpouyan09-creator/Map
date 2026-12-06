package de.towermapbw.map

enum class MapStyle(val label: String, val styleJson: String) {
    STREET("Straße", "https://tiles.openfreemap.org/styles/bright"),
    DARK("Dunkel", "https://tiles.openfreemap.org/styles/dark"),
    SATELLITE("Satellit", rasterStyle("satellite")),
    HYBRID("Hybrid", rasterStyle("hybrid")),
    TERRAIN("Gelände", rasterStyle("terrain"))
}

private fun rasterStyle(kind: String): String {
    val imagery = "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
    val topo = "https://tile.opentopomap.org/{z}/{x}/{y}.png"
    val references = "https://services.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/{z}/{y}/{x}"
    val source = if (kind == "terrain") topo else imagery
    val firstAttribution = if (kind == "terrain") "© OpenTopoMap contributors" else "Tiles © Esri"
    val layers = buildString {
        append("{\"id\":\"basemap\",\"type\":\"raster\",\"source\":\"base\"}")
        if (kind == "hybrid") append(", {\"id\":\"place-labels\",\"type\":\"raster\",\"source\":\"labels\"}")
        }
    val labelSource = if (kind == "hybrid") ",\"labels\":{\"type\":\"raster\",\"tiles\":[\"$references\"],\"tileSize\":256,\"attribution\":\"Esri reference layers\"}" else ""
    return """{"version":8,"sources":{"base":{"type":"raster","tiles":["$source"],"tileSize":256,"attribution":"$firstAttribution"}$labelSource},"layers":[$layers]}"""
}
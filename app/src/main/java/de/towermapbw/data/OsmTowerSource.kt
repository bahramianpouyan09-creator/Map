package de.towermapbw.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class OsmTowerSource {
    private val client = OkHttpClient.Builder()
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun fetchBadenWuerttemberg(): List<Tower> = withContext(Dispatchers.IO) {
        val query = """
            [out:json][timeout:170];
                        area["boundary"="administrative"]["admin_level"="4"]["name"="Baden-Württemberg"]->.bw;
            (
                            node["man_made"="tower"]["tower:type"~"^(communication|radio|television)$"](area.bw);
                            way["man_made"="tower"]["tower:type"~"^(communication|radio|television)$"](area.bw);
                            relation["man_made"="tower"]["tower:type"~"^(communication|radio|television)$"](area.bw);
                              node["man_made"="mast"]["tower:type"~"^(communication|radio|television)$"](area.bw);
                              way["man_made"="mast"]["tower:type"~"^(communication|radio|television)$"](area.bw);
                            node["communication:mobile_phone"="yes"](area.bw);
                            way["communication:mobile_phone"="yes"](area.bw);
                            node["communication:radio"="yes"](area.bw);
                            way["communication:radio"="yes"](area.bw);
                            node["communication:television"="yes"](area.bw);
                            way["communication:television"="yes"](area.bw);
            );
            out center tags;
        """.trimIndent()
        val body = query.toRequestBody("text/plain; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("https://overpass-api.de/api/interpreter")
            .header("User-Agent", "SidequestMap/1.0 (Android; OpenStreetMap data client)")
            .post(body)
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "Overpass-API antwortet mit HTTP ${response.code}" }
            val payload = JSONObject(response.body?.string().orEmpty())
            val elements = payload.optJSONArray("elements") ?: return@withContext emptyList()
            buildList {
                for (index in 0 until elements.length()) {
                    val element = elements.optJSONObject(index) ?: continue
                    val tags = element.optJSONObject("tags") ?: JSONObject()
                    if (tags.has("power") || tags.optString("man_made") == "power_tower") continue
                    val lat = element.optDouble("lat", Double.NaN).takeIf { it.isFinite() }
                        ?: element.optJSONObject("center")?.optDouble("lat", Double.NaN)?.takeIf { it.isFinite() }
                        ?: continue
                    val lon = element.optDouble("lon", Double.NaN).takeIf { it.isFinite() }
                        ?: element.optJSONObject("center")?.optDouble("lon", Double.NaN)?.takeIf { it.isFinite() }
                        ?: continue
                    val id = element.optLong("id")
                    val osmType = element.optString("type", "node")
                    val towerType = tags.optString("tower:type")
                        .ifBlank { tags.optString("communication") }
                        .ifBlank { "Kommunikation" }
                    val name = tags.optString("name")
                        .ifBlank { "Unbenanntes OSM-Objekt $id" }
                    add(
                        Tower(
                            osmId = id,
                            name = name,
                            objectType = "Sendeturm",
                            markerEmoji = "📡",
                            heightMeters = parseHeight(tags.optString("ele").ifBlank { tags.optString("height") }),
                            constructionYear = tags.optString("start_date").take(4).toIntOrNull(),
                            structure = towerType.replace('_', ' '),
                            material = tags.optString("material"),
                            operator = tags.optString("operator"),
                            latitude = lat,
                            longitude = lon,
                            county = tags.optString("addr:county").ifBlank { tags.optString("is_in:county") },
                            municipality = tags.optString("addr:city").ifBlank { tags.optString("addr:town") },
                            category = "",
                            photoUris = listOf("image", "wikimedia_commons")
                                .mapNotNull { tags.optString(it).takeIf(String::isNotBlank) }
                                .joinToString("\n"),
                            source = "OpenStreetMap",
                            sourceUrl = "https://www.openstreetmap.org/$osmType/$id",
                            isCustom = false
                        )
                    )
                }
            }
        }
    }

    private fun parseHeight(value: String): Double? {
        val amount = Regex("[0-9]+(?:[.,][0-9]+)?").find(value)?.value?.replace(',', '.')?.toDoubleOrNull()
            ?: return null
        return if (value.contains("ft", ignoreCase = true) || value.contains("feet", ignoreCase = true)) {
            amount * 0.3048
        } else amount
    }

}
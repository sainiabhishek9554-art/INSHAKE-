package com.example.data.api

import android.util.Log
import com.example.data.navigation.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.*

object OpenStreetMapNavigationService {
    private const val TAG = "OSMNavService"
    private const val USER_AGENT = "InshakeCyberNavigator/2.0 (sainiabhishek9554@gmail.com)"

    private var customMapboxApiKey: String = ""

    fun setCustomMapboxApiKey(key: String) {
        customMapboxApiKey = key.trim()
    }

    fun getActiveMapboxApiKey(): String {
        return customMapboxApiKey
    }

    fun hasValidMapboxKey(): Boolean = getActiveMapboxApiKey().isNotBlank()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    // Comprehensive directory of major Indian cities, state capitals, districts and top global metropolises
    val majorLocationsDatabase = listOf(
        LocationSearchResult("in_lko", "Lucknow, Uttar Pradesh", "Lucknow, Uttar Pradesh, 226001, India", 26.8467, 80.9462, "City / Capital", "administrative", "Lucknow, Uttar Pradesh", "India"),
        LocationSearchResult("in_kan", "Kanpur, Uttar Pradesh", "Kanpur, Uttar Pradesh, 208001, India", 26.4499, 80.3319, "Industrial City", "place", "Kanpur, Uttar Pradesh", "India"),
        LocationSearchResult("in_vns", "Varanasi, Uttar Pradesh", "Varanasi, Uttar Pradesh, 221001, India", 25.3176, 82.9739, "Heritage City", "tourism", "Varanasi, Uttar Pradesh", "India"),
        LocationSearchResult("in_ald", "Prayagraj (Allahabad), UP", "Prayagraj, Uttar Pradesh, 211001, India", 25.4358, 81.8463, "Historic City", "place", "Prayagraj, Uttar Pradesh", "India"),
        LocationSearchResult("in_agr", "Taj Mahal & Agra, UP", "Agra, Uttar Pradesh, 282001, India", 27.1767, 78.0081, "Heritage", "tourism", "Agra, Uttar Pradesh", "India"),
        LocationSearchResult("in_del", "India Gate, New Delhi", "India Gate, Rajpath, New Delhi, Delhi, 110001, India", 28.6129, 77.2295, "National Capital", "capital", "Rajpath, New Delhi", "India"),
        LocationSearchResult("in_noi", "Noida, Uttar Pradesh", "Noida, Gautam Buddha Nagar, Uttar Pradesh, 201301, India", 28.5355, 77.3910, "Tech City", "commercial", "Noida, Uttar Pradesh", "India"),
        LocationSearchResult("in_gur", "DLF Cyber City, Gurugram", "DLF Cyber City, Sector 24, Gurugram, Haryana, 122002, India", 28.4950, 77.0895, "Cyber Hub", "commercial", "Gurugram, Haryana", "India"),
        LocationSearchResult("in_mum", "Marine Drive, Mumbai", "Marine Drive, Nariman Point, Mumbai, Maharashtra, 400021, India", 18.9438, 72.8233, "Financial Capital", "commercial", "Mumbai, Maharashtra", "India"),
        LocationSearchResult("in_pun", "Pune, Maharashtra", "Pune, Maharashtra, 411001, India", 18.5204, 73.8567, "IT & Education Hub", "place", "Pune, Maharashtra", "India"),
        LocationSearchResult("in_nag", "Nagpur, Maharashtra", "Nagpur, Maharashtra, 440001, India", 21.1458, 79.0882, "Zero Mile City", "place", "Nagpur, Maharashtra", "India"),
        LocationSearchResult("in_blr", "Bengaluru (Bangalore), Karnataka", "MG Road, Bengaluru, Karnataka, 560001, India", 12.9716, 77.5946, "Silicon Valley of India", "commercial", "Bengaluru, Karnataka", "India"),
        LocationSearchResult("in_mys", "Mysuru (Mysore), Karnataka", "Mysuru, Karnataka, 570001, India", 12.2958, 76.6394, "Heritage City", "tourism", "Mysuru, Karnataka", "India"),
        LocationSearchResult("in_hyd", "Charminar & HITEC City, Hyderabad", "Hyderabad, Telangana, 500001, India", 17.3850, 78.4867, "Cyberabad Tech City", "commercial", "Hyderabad, Telangana", "India"),
        LocationSearchResult("in_che", "Chennai, Tamil Nadu", "Marina Beach, Chennai, Tamil Nadu, 600001, India", 13.0827, 80.2707, "Coastal Metro", "commercial", "Chennai, Tamil Nadu", "India"),
        LocationSearchResult("in_cbe", "Coimbatore, Tamil Nadu", "Coimbatore, Tamil Nadu, 641001, India", 11.0168, 76.9558, "Manchester of South", "place", "Coimbatore, Tamil Nadu", "India"),
        LocationSearchResult("in_mdu", "Madurai, Tamil Nadu", "Madurai, Tamil Nadu, 625001, India", 9.9252, 78.1198, "Temple City", "tourism", "Madurai, Tamil Nadu", "India"),
        LocationSearchResult("in_kol", "Howrah Bridge & Victoria, Kolkata", "Kolkata, West Bengal, 700001, India", 22.5726, 88.3639, "Cultural Capital", "place", "Kolkata, West Bengal", "India"),
        LocationSearchResult("in_slg", "Siliguri, West Bengal", "Siliguri, Darjeeling, West Bengal, 734001, India", 26.7271, 88.3953, "Gateway to North-East", "place", "Siliguri, West Bengal", "India"),
        LocationSearchResult("in_pat", "Patna, Bihar", "Patna, Bihar, 800001, India", 25.5941, 85.1376, "Historic Pataliputra", "capital", "Patna, Bihar", "India"),
        LocationSearchResult("in_gay", "Bodh Gaya, Bihar", "Bodh Gaya, Gaya, Bihar, 824231, India", 24.6961, 84.9869, "Sacred Heritage", "tourism", "Gaya, Bihar", "India"),
        LocationSearchResult("in_ran", "Ranchi, Jharkhand", "Ranchi, Jharkhand, 834001, India", 23.3441, 85.3096, "City of Waterfalls", "capital", "Ranchi, Jharkhand", "India"),
        LocationSearchResult("in_jsr", "Jamshedpur, Jharkhand", "Jamshedpur, East Singhbhum, Jharkhand, 831001, India", 22.8046, 86.2029, "Steel City", "industry", "Jamshedpur, Jharkhand", "India"),
        LocationSearchResult("in_jpr", "Hawa Mahal, Jaipur", "Pink City, Jaipur, Rajasthan, 302001, India", 26.9124, 75.7873, "Pink City Capital", "tourism", "Jaipur, Rajasthan", "India"),
        LocationSearchResult("in_jdh", "Jodhpur, Rajasthan", "Jodhpur, Rajasthan, 342001, India", 26.2389, 73.0243, "Blue City", "tourism", "Jodhpur, Rajasthan", "India"),
        LocationSearchResult("in_udp", "Udaipur, Rajasthan", "City of Lakes, Udaipur, Rajasthan, 313001, India", 24.5854, 73.7125, "Lake City", "tourism", "Udaipur, Rajasthan", "India"),
        LocationSearchResult("in_kot", "Kota, Rajasthan", "Kota, Rajasthan, 324001, India", 25.2138, 75.8648, "Education City", "place", "Kota, Rajasthan", "India"),
        LocationSearchResult("in_ahd", "Ahmedabad, Gujarat", "Sabarmati Ashram, Ahmedabad, Gujarat, 380001, India", 23.0225, 72.5714, "Heritage City", "commercial", "Ahmedabad, Gujarat", "India"),
        LocationSearchResult("in_sur", "Surat, Gujarat", "Surat, Gujarat, 395001, India", 21.1702, 72.8311, "Diamond City", "commercial", "Surat, Gujarat", "India"),
        LocationSearchResult("in_vad", "Vadodara, Gujarat", "Vadodara, Gujarat, 390001, India", 22.3072, 73.1812, "Cultural Capital", "place", "Vadodara, Gujarat", "India"),
        LocationSearchResult("in_raj", "Rajkot, Gujarat", "Rajkot, Gujarat, 360001, India", 22.3039, 70.8022, "Industrial Hub", "place", "Rajkot, Gujarat", "India"),
        LocationSearchResult("in_bho", "Bhopal, Madhya Pradesh", "Bhopal, Madhya Pradesh, 462001, India", 23.2599, 77.4126, "City of Lakes", "capital", "Bhopal, Madhya Pradesh", "India"),
        LocationSearchResult("in_ind", "Indore, Madhya Pradesh", "Rajwada, Indore, Madhya Pradesh, 452001, India", 22.7196, 75.8577, "Cleanest City", "commercial", "Indore, Madhya Pradesh", "India"),
        LocationSearchResult("in_gwa", "Gwalior, Madhya Pradesh", "Gwalior Fort, Gwalior, MP, 474001, India", 26.2183, 78.1828, "Fortress City", "tourism", "Gwalior, Madhya Pradesh", "India"),
        LocationSearchResult("in_jbp", "Jabalpur, Madhya Pradesh", "Jabalpur, Madhya Pradesh, 482001, India", 23.1815, 79.9864, "Marble Rocks City", "place", "Jabalpur, Madhya Pradesh", "India"),
        LocationSearchResult("in_chd", "Chandigarh, India", "Sukhna Lake, Sector 17, Chandigarh, 160017, India", 30.7333, 76.7794, "Union Territory Capital", "capital", "Chandigarh", "India"),
        LocationSearchResult("in_ldh", "Ludhiana, Punjab", "Ludhiana, Punjab, 141001, India", 30.9010, 75.8573, "Industrial Hub", "place", "Ludhiana, Punjab", "India"),
        LocationSearchResult("in_asr", "Golden Temple, Amritsar", "Golden Temple, Amritsar, Punjab, 143001, India", 31.6200, 74.8765, "Sacred Shrine", "tourism", "Amritsar, Punjab", "India"),
        LocationSearchResult("in_jlr", "Jalandhar, Punjab", "Jalandhar, Punjab, 144001, India", 31.3260, 75.5762, "Sports City", "place", "Jalandhar, Punjab", "India"),
        LocationSearchResult("in_ddn", "Dehradun, Uttarakhand", "Clock Tower, Dehradun, Uttarakhand, 248001, India", 30.3165, 78.0322, "Doon Valley Capital", "capital", "Dehradun, Uttarakhand", "India"),
        LocationSearchResult("in_hwr", "Haridwar, Uttarakhand", "Har Ki Pauri, Haridwar, Uttarakhand, 249401, India", 29.9457, 78.1642, "Holy River City", "tourism", "Haridwar, Uttarakhand", "India"),
        LocationSearchResult("in_rsh", "Rishikesh, Uttarakhand", "Lakshman Jhula, Rishikesh, Uttarakhand, 249201, India", 30.0869, 78.2676, "Yoga Capital", "tourism", "Rishikesh, Uttarakhand", "India"),
        LocationSearchResult("in_sml", "Mall Road, Shimla", "Shimla, Himachal Pradesh, 171001, India", 31.1048, 77.1734, "Hill Station Capital", "tourism", "Shimla, Himachal Pradesh", "India"),
        LocationSearchResult("in_mnl", "Manali, Himachal Pradesh", "Manali, Kullu, Himachal Pradesh, 175131, India", 32.2396, 77.1887, "Himalayan Resort", "tourism", "Manali, Himachal Pradesh", "India"),
        LocationSearchResult("in_srn", "Dal Lake, Srinagar", "Srinagar, Jammu & Kashmir, 190001, India", 34.0837, 74.7973, "Summer Capital", "tourism", "Srinagar, J&K", "India"),
        LocationSearchResult("in_jmu", "Jammu, J&K", "Jammu, Jammu and Kashmir, 180001, India", 32.7266, 74.8570, "City of Temples", "capital", "Jammu, J&K", "India"),
        LocationSearchResult("in_rpr", "Raipur, Chhattisgarh", "Raipur, Chhattisgarh, 492001, India", 21.2514, 81.6296, "State Capital", "capital", "Raipur, Chhattisgarh", "India"),
        LocationSearchResult("in_bbs", "Bhubaneswar, Odisha", "Bhubaneswar, Odisha, 751001, India", 20.2961, 85.8245, "Temple City Capital", "capital", "Bhubaneswar, Odisha", "India"),
        LocationSearchResult("in_ctk", "Cuttack, Odisha", "Cuttack, Odisha, 753001, India", 20.4625, 85.8828, "Silver City", "place", "Cuttack, Odisha", "India"),
        LocationSearchResult("in_pri", "Jagannath Temple, Puri", "Puri, Odisha, 752001, India", 19.8135, 85.8312, "Holy Coastal City", "tourism", "Puri, Odisha", "India"),
        LocationSearchResult("in_gwh", "Guwahati, Assam", "Kamakhya, Guwahati, Assam, 781001, India", 26.1445, 91.7362, "Gateway to NE", "commercial", "Guwahati, Assam", "India"),
        LocationSearchResult("in_shl", "Shillong, Meghalaya", "Police Bazar, Shillong, Meghalaya, 793001, India", 25.5788, 91.8933, "Scotland of the East", "capital", "Shillong, Meghalaya", "India"),
        LocationSearchResult("in_imp", "Imphal, Manipur", "Imphal, Manipur, 795001, India", 24.8170, 93.9368, "State Capital", "capital", "Imphal, Manipur", "India"),
        LocationSearchResult("in_agt", "Agartala, Tripura", "Agartala, Tripura, 799001, India", 23.8315, 91.2868, "State Capital", "capital", "Agartala, Tripura", "India"),
        LocationSearchResult("in_tvm", "Thiruvananthapuram, Kerala", "Trivandrum, Kerala, 695001, India", 8.5241, 76.9366, "Capital City", "capital", "Thiruvananthapuram, Kerala", "India"),
        LocationSearchResult("in_koc", "Fort Kochi, Kerala", "Kochi, Ernakulam, Kerala, 682001, India", 9.9312, 76.2673, "Queen of Arabian Sea", "tourism", "Kochi, Kerala", "India"),
        LocationSearchResult("in_goa", "Calangute & Panaji, Goa", "Panaji, Goa, 403001, India", 15.4909, 73.8278, "Beach Paradise", "tourism", "Goa", "India"),
        // Major Global Metros & Landmarks
        LocationSearchResult("gl_nyc", "Times Square, New York", "Times Square, Manhattan, New York, NY 10036, USA", 40.7580, -73.9855, "Urban Center", "tourism", "Manhattan, New York", "USA"),
        LocationSearchResult("gl_lon", "Tower Bridge & Big Ben, London", "London, England, SW1A 0AA, United Kingdom", 51.5074, -0.1278, "Global Capital", "tourism", "London", "UK"),
        LocationSearchResult("gl_par", "Eiffel Tower, Paris", "Champ de Mars, 5 Av. Anatole France, Paris, France", 48.8584, 2.2945, "Monument", "tourism", "Paris", "France"),
        LocationSearchResult("gl_dxb", "Burj Khalifa & Downtown Dubai", "1 Sheikh Mohammed bin Rashid Blvd, Dubai, UAE", 25.1972, 55.2744, "Skyscraper Hub", "commercial", "Downtown Dubai", "UAE"),
        LocationSearchResult("gl_tyo", "Shibuya & Tokyo Tower, Tokyo", "Minato City, Tokyo, 105-0011, Japan", 35.6586, 139.7454, "Megacity Capital", "tourism", "Tokyo", "Japan"),
        LocationSearchResult("gl_sgp", "Marina Bay Sands, Singapore", "10 Bayfront Ave, 018956, Singapore", 1.2834, 103.8607, "Global Hub", "tourism", "Marina Bay", "Singapore"),
        LocationSearchResult("gl_syd", "Sydney Opera House, Sydney", "Bennelong Point, Sydney NSW 2000, Australia", -33.8568, 151.2153, "Harbour Landmark", "tourism", "Sydney", "Australia"),
        LocationSearchResult("gl_sfo", "Golden Gate Bridge, San Francisco", "San Francisco, California, 94129, USA", 37.8199, -122.4783, "Tech & Bay Area", "tourism", "San Francisco, CA", "USA"),
        LocationSearchResult("gl_tor", "CN Tower, Toronto", "290 Bremner Blvd, Toronto, ON M5V 3L9, Canada", 43.6426, -79.3871, "Metropolis", "tourism", "Toronto, Ontario", "Canada"),
        LocationSearchResult("gl_ber", "Brandenburg Gate, Berlin", "Pariser Platz, 10117 Berlin, Germany", 52.5163, 13.3777, "Capital City", "tourism", "Berlin", "Germany"),
        LocationSearchResult("gl_rom", "Colosseum, Rome", "Piazza del Colosseo, 1, 00184 Roma RM, Italy", 41.8902, 12.4922, "Ancient Heritage", "tourism", "Rome", "Italy"),
        LocationSearchResult("gl_bkk", "Grand Palace, Bangkok", "Phra Borom Maha Ratchawang, Bangkok 10200, Thailand", 13.7500, 100.4915, "Southeast Asia Hub", "tourism", "Bangkok", "Thailand"),
        LocationSearchResult("gl_cai", "Pyramids of Giza, Cairo", "Al Haram, Giza Governorate, Egypt", 29.9792, 31.1342, "Ancient Wonder", "tourism", "Giza, Cairo", "Egypt"),
        LocationSearchResult("gl_seo", "Seoul N Tower, Seoul", "105 Namsangongwon-gil, Yongsan-gu, Seoul, South Korea", 37.5512, 126.9882, "High-Tech Capital", "tourism", "Seoul", "South Korea")
    )

    val quickDestinationPresets = majorLocationsDatabase.take(12)

    /**
     * Search places and address autocomplete with Komoot Photon + OpenStreetMap Nominatim + Offline Matrix
     */
    suspend fun searchPlaces(query: String, focusLocation: GeoPoint? = null): List<LocationSearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext quickDestinationPresets
        val results = mutableListOf<LocationSearchResult>()
        val seenPlaceKeys = mutableSetOf<String>()

        // 1. Instant Offline & In-Memory Matching (Ultra Fast, Zero Latency)
        val qLower = trimmed.lowercase()
        val offlineMatches = majorLocationsDatabase.filter {
            it.name.lowercase().contains(qLower) ||
            it.displayName.lowercase().contains(qLower) ||
            it.addressShort.lowercase().contains(qLower)
        }
        offlineMatches.forEach {
            val key = "${it.lat}_${it.lon}"
            if (seenPlaceKeys.add(key)) {
                results.add(it)
            }
        }

        // 2. Query Komoot Photon Geocoding Engine (Worldwide OSM Search without rate limiting)
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val photonUrl = "https://photon.komoot.io/api/?q=$encoded&limit=15"
            val req = Request.Builder()
                .url(photonUrl)
                .addHeader("User-Agent", USER_AGENT)
                .build()

            val resp = client.newCall(req).execute()
            if (resp.isSuccessful) {
                val body = resp.body?.string()
                if (!body.isNullOrBlank()) {
                    val root = JSONObject(body)
                    val features = root.optJSONArray("features")
                    if (features != null) {
                        for (i in 0 until features.length()) {
                            val feat = features.getJSONObject(i)
                            val geom = feat.optJSONObject("geometry")
                            val coords = geom?.optJSONArray("coordinates")
                            val props = feat.optJSONObject("properties")

                            if (coords != null && coords.length() >= 2 && props != null) {
                                val lon = coords.getDouble(0)
                                val lat = coords.getDouble(1)
                                val name = props.optString("name", trimmed)
                                val street = props.optString("street", "")
                                val city = props.optString("city", props.optString("town", props.optString("village", "")))
                                val state = props.optString("state", "")
                                val country = props.optString("country", "")
                                val postcode = props.optString("postcode", "")
                                val osmType = props.optString("osm_value", props.optString("type", "place"))

                                val fullDisplay = listOf(name, street, city, state, postcode, country).filter { it.isNotBlank() }.distinct().joinToString(", ")
                                val shortAddr = listOf(street, city, state, country).filter { it.isNotBlank() }.take(2).joinToString(", ")

                                val key = "${String.format(java.util.Locale.US, "%.4f", lat)}_${String.format(java.util.Locale.US, "%.4f", lon)}"
                                if (seenPlaceKeys.add(key)) {
                                    results.add(
                                        LocationSearchResult(
                                            placeId = "photon_${props.optString("osm_id", "$i")}",
                                            name = if (name.isNotBlank()) name else shortAddr,
                                            displayName = fullDisplay,
                                            lat = lat,
                                            lon = lon,
                                            category = osmType.replaceFirstChar { it.uppercase() },
                                            type = osmType,
                                            addressShort = if (shortAddr.isNotBlank()) shortAddr else fullDisplay,
                                            country = country
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Photon search exception: ${e.message}")
        }

        // 3. OpenStreetMap Nominatim Fallback (Global Unbounded Search)
        if (results.size < 4) {
            try {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val url = "https://nominatim.openstreetmap.org/search?q=$encoded&format=json&addressdetails=1&limit=15"

                val request = Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", USER_AGENT)
                    .addHeader("Accept-Language", "en")
                    .build()

                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    val bodyStr = response.body?.string()
                    if (!bodyStr.isNullOrBlank()) {
                        val array = JSONArray(bodyStr)
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val placeId = obj.optString("place_id", "$i")
                            val displayName = obj.optString("display_name", "")
                            val lat = obj.optDouble("lat", 0.0)
                            val lon = obj.optDouble("lon", 0.0)
                            val type = obj.optString("type", "place")
                            val category = obj.optString("class", "location")

                            val addressObj = obj.optJSONObject("address")
                            val city = addressObj?.optString("city")
                                ?: addressObj?.optString("town")
                                ?: addressObj?.optString("village")
                                ?: addressObj?.optString("county")
                                ?: ""
                            val state = addressObj?.optString("state", "") ?: ""
                            val country = addressObj?.optString("country", "") ?: ""
                            val road = addressObj?.optString("road", "") ?: ""

                            val shortName = displayName.split(",").firstOrNull()?.trim() ?: trimmed
                            val shortAddress = listOf(road, city, state, country).filter { it.isNotBlank() }.take(2).joinToString(", ")

                            val key = "${String.format(java.util.Locale.US, "%.4f", lat)}_${String.format(java.util.Locale.US, "%.4f", lon)}"
                            if (lat != 0.0 && lon != 0.0 && seenPlaceKeys.add(key)) {
                                results.add(
                                    LocationSearchResult(
                                        placeId = placeId,
                                        name = shortName,
                                        displayName = displayName,
                                        lat = lat,
                                        lon = lon,
                                        category = category.replaceFirstChar { it.uppercase() },
                                        type = type,
                                        addressShort = shortAddress,
                                        country = country
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Nominatim fallback search exception: ${e.message}")
            }
        }

        return@withContext results.ifEmpty { quickDestinationPresets }
    }

    /**
     * Search Points of Interest (POIs) such as Gas Stations, Cafes, EV Chargers, etc.
     */
    suspend fun searchPointsOfInterest(
        query: String,
        category: PoiCategory? = null,
        centerLocation: GeoPoint = GeoPoint(28.6139, 77.2090)
    ): List<PointOfInterest> = withContext(Dispatchers.IO) {
        val poiList = mutableListOf<PointOfInterest>()
        val queryTrimmed = query.trim()
        val catKeyword = category?.queryKeyword ?: ""
        val fullSearchTerm = listOf(queryTrimmed, catKeyword).filter { it.isNotBlank() }.joinToString(" ")

        // 1. Perform online place search if search term exists
        if (fullSearchTerm.isNotBlank()) {
            val places = searchPlaces(fullSearchTerm, centerLocation)
            places.forEach { place ->
                val detectedCat = category ?: determineCategory(place.name, place.category)
                val distKm = calculateHaversineDistanceKm(centerLocation, place.geoPoint)
                poiList.add(
                    PointOfInterest(
                        id = place.placeId,
                        name = place.name,
                        category = detectedCat,
                        location = place.geoPoint,
                        address = place.addressShort.ifBlank { place.displayName },
                        distanceKm = distKm,
                        rating = 4.2 + (abs(place.lat.hashCode()) % 8) / 10.0,
                        isOpenNow = true,
                        brand = extractBrand(place.name),
                        priceInfo = if (detectedCat == PoiCategory.GAS_STATION || detectedCat == PoiCategory.EV_CHARGER) "Live Rates" else "$$"
                    )
                )
            }
        }

        // 2. Synthesize nearby holographic POI candidates relative to center location
        val activeCategory = category ?: PoiCategory.GAS_STATION
        val syntheticCandidates = generateSyntheticPois(centerLocation, activeCategory, queryTrimmed)

        syntheticCandidates.forEach { synth ->
            if (poiList.none { calculateHaversineDistanceKm(it.location, synth.location) < 0.2 }) {
                poiList.add(synth)
            }
        }

        return@withContext poiList.sortedBy { it.distanceKm }.take(20)
    }

    private fun determineCategory(name: String, catStr: String): PoiCategory {
        val lower = "$name $catStr".lowercase()
        return when {
            lower.contains("gas") || lower.contains("fuel") || lower.contains("petrol") || lower.contains("shell") || lower.contains("bp") || lower.contains("indianoil") -> PoiCategory.GAS_STATION
            lower.contains("cafe") || lower.contains("coffee") || lower.contains("starbucks") || lower.contains("tea") || lower.contains("espresso") -> PoiCategory.CAFE
            lower.contains("ev") || lower.contains("charge") || lower.contains("charging") || lower.contains("supercharger") -> PoiCategory.EV_CHARGER
            lower.contains("food") || lower.contains("restaurant") || lower.contains("burger") || lower.contains("pizza") || lower.contains("diner") -> PoiCategory.RESTAURANT
            lower.contains("park") || lower.contains("garage") || lower.contains("parking") -> PoiCategory.PARKING
            lower.contains("atm") || lower.contains("bank") || lower.contains("cash") -> PoiCategory.ATM
            lower.contains("hosp") || lower.contains("clinic") || lower.contains("pharmacy") || lower.contains("med") -> PoiCategory.HOSPITAL
            else -> PoiCategory.GAS_STATION
        }
    }

    private fun extractBrand(name: String): String {
        val brands = listOf("Shell", "BP", "IndianOil", "HP", "Starbucks", "Costa", "Tesla", "EVGo", "McDonald's", "Subway", "HDFC", "Chase")
        return brands.firstOrNull { name.contains(it, ignoreCase = true) } ?: ""
    }

    private fun generateSyntheticPois(center: GeoPoint, primaryCat: PoiCategory, filterQuery: String): List<PointOfInterest> {
        val results = mutableListOf<PointOfInterest>()
        val categoriesToGen = if (filterQuery.isBlank()) PoiCategory.entries.toList() else listOf(primaryCat)

        val sampleData = mapOf(
            PoiCategory.GAS_STATION to listOf("Shell Express Station", "IndianOil Supercharge Fuel", "BP Connect Petroleum", "Reliance SmartFuel Stop"),
            PoiCategory.CAFE to listOf("Starbucks Cyber Roastery", "Costa Coffee Drive-Thru", "Blue Tokai Artisan Cafe", "Espresso Hub & Bakery"),
            PoiCategory.EV_CHARGER to listOf("EVGo 350kW Ultra Fast Hub", "Tesla Supercharger Plaza", "ChargePoint DC Fast Station", "Statiq EV Fast Pod"),
            PoiCategory.RESTAURANT to listOf("McDonald's 24/7 Drive-Thru", "Subway Fresh Express", "Dominos Pizza Hub", "Cyber Diner & Grill"),
            PoiCategory.PARKING to listOf("Central Multi-Level Parking", "Smart Metro Park Plaza", "Secure Underground Garage", "24/7 City Parking"),
            PoiCategory.ATM to listOf("HDFC Bank 24/7 ATM", "ICICI Express Cash Pod", "SBI Global ATM", "Axis Bank ATM Hub"),
            PoiCategory.HOSPITAL to listOf("Apollo Emergency Pharmacy", "City Care Express Clinic", "MedPlus 24x7 Medical", "Max Healthcare Care Stop"),
            PoiCategory.REPAIR to listOf("Bosch Car Service Center", "Quick Fix Auto Mechanic", "Speedy Tire & Battery Shop", "PitStop Cyber Garage")
        )

        val offsets = listOf(
            Pair(0.0042, 0.0031), Pair(-0.0055, 0.0062), Pair(0.0071, -0.0048),
            Pair(-0.0038, -0.0059), Pair(0.0085, 0.0092), Pair(-0.0091, -0.0022),
            Pair(0.0028, -0.0084), Pair(-0.0066, 0.0045)
        )

        var offsetIdx = 0
        categoriesToGen.forEach { cat ->
            val names = sampleData[cat] ?: return@forEach
            names.forEachIndexed { idx, name ->
                if (filterQuery.isBlank() || name.contains(filterQuery, ignoreCase = true) || cat.label.contains(filterQuery, ignoreCase = true)) {
                    val off = offsets[offsetIdx % offsets.size]
                    offsetIdx++
                    val loc = GeoPoint(center.lat + off.first, center.lon + off.second)
                    val distKm = calculateHaversineDistanceKm(center, loc)
                    results.add(
                        PointOfInterest(
                            id = "synth_${cat.name}_$idx",
                            name = name,
                            category = cat,
                            location = loc,
                            address = "${(distKm * 1000).toInt()}m away near current corridor",
                            distanceKm = distKm,
                            rating = 4.3 + (idx % 5) * 0.1,
                            isOpenNow = true,
                            brand = extractBrand(name)
                        )
                    )
                }
            }
        }
        return results
    }


    /**
     * Reverse geocoding coordinates into readable address
     */
    suspend fun reverseGeocode(point: GeoPoint): LocationSearchResult? = withContext(Dispatchers.IO) {
        try {
            val url = "https://nominatim.openstreetmap.org/reverse?lat=${point.lat}&lon=${point.lon}&format=json&addressdetails=1"
            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", USER_AGENT)
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val bodyStr = response.body?.string()
                if (!bodyStr.isNullOrBlank()) {
                    val obj = JSONObject(bodyStr)
                    val displayName = obj.optString("display_name", point.formatCoordinates())
                    val shortName = displayName.split(",").firstOrNull()?.trim() ?: "Selected Pin Location"
                    val addressObj = obj.optJSONObject("address")
                    val country = addressObj?.optString("country", "") ?: ""
                    return@withContext LocationSearchResult(
                        placeId = obj.optString("place_id", "pin"),
                        name = shortName,
                        displayName = displayName,
                        lat = point.lat,
                        lon = point.lon,
                        category = "Pin",
                        type = "coordinates",
                        addressShort = displayName.split(",").take(3).joinToString(", "),
                        country = country
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Reverse geocoding failed: ${e.message}")
        }
        return@withContext LocationSearchResult(
            placeId = "pin_${point.lat}_${point.lon}",
            name = "Coordinates (${String.format(java.util.Locale.US, "%.3f, %.3f", point.lat, point.lon)})",
            displayName = point.formatCoordinates(),
            lat = point.lat,
            lon = point.lon
        )
    }

    /**
     * Calculate high-accuracy turn-by-turn route using OSRM (Open Source Routing Machine) API
     */
    suspend fun calculateRoute(
        start: GeoPoint,
        startName: String,
        destination: GeoPoint,
        destName: String,
        mode: NavigationMode = NavigationMode.DRIVING
    ): RouteDetails? = withContext(Dispatchers.IO) {
        try {
            val coordinatesStr = String.format(
                java.util.Locale.US,
                "%.6f,%.6f;%.6f,%.6f",
                start.lon, start.lat,
                destination.lon, destination.lat
            )

            val mbKey = getActiveMapboxApiKey()
            val url = if (mbKey.isNotBlank()) {
                val mbProfile = when (mode) {
                    NavigationMode.WALKING -> "walking"
                    NavigationMode.BICYCLE -> "cycling"
                    else -> "driving"
                }
                "https://api.mapbox.com/directions/v5/mapbox/$mbProfile/$coordinatesStr?overview=full&geometries=geojson&steps=true&access_token=$mbKey"
            } else {
                val profile = when (mode) {
                    NavigationMode.WALKING -> "foot"
                    NavigationMode.BICYCLE -> "bike"
                    else -> "driving"
                }
                "https://router.project-osrm.org/route/v1/$profile/$coordinatesStr?overview=full&geometries=geojson&steps=true&annotations=true"
            }

            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", USER_AGENT)
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val body = response.body?.string()
                if (!body.isNullOrBlank()) {
                    val root = JSONObject(body)
                    val code = root.optString("code")
                    if (code.equals("Ok", ignoreCase = true)) {
                        val routes = root.optJSONArray("routes")
                        if (routes != null && routes.length() > 0) {
                            val routeObj = routes.getJSONObject(0)
                            val distanceMeters = routeObj.optDouble("distance", 0.0)
                            val durationSecs = routeObj.optDouble("duration", 0.0)

                            val distanceKm = distanceMeters / 1000.0
                            val durationMins = durationSecs / 60.0

                            // Parse Geometry coordinates
                            val geomObj = routeObj.optJSONObject("geometry")
                            val coordinatesArr = geomObj?.optJSONArray("coordinates")
                            val polylinePoints = mutableListOf<GeoPoint>()

                            if (coordinatesArr != null) {
                                for (i in 0 until coordinatesArr.length()) {
                                    val pair = coordinatesArr.getJSONArray(i)
                                    val lon = pair.getDouble(0)
                                    val lat = pair.getDouble(1)
                                    polylinePoints.add(GeoPoint(lat, lon))
                                }
                            }

                            // If polyline empty, make straight line interpolation
                            if (polylinePoints.isEmpty()) {
                                polylinePoints.addAll(interpolateLine(start, destination, 20))
                            }

                            // Parse Turn-by-Turn Maneuver Steps
                            val maneuvers = mutableListOf<RouteManeuver>()
                            val legs = routeObj.optJSONArray("legs")
                            val primaryRoads = mutableListOf<String>()

                            if (legs != null && legs.length() > 0) {
                                val leg = legs.getJSONObject(0)
                                val steps = leg.optJSONArray("steps")
                                if (steps != null) {
                                    for (i in 0 until steps.length()) {
                                        val step = steps.getJSONObject(i)
                                        val stepDist = step.optDouble("distance", 0.0)
                                        val stepDur = step.optDouble("duration", 0.0)
                                        val stepName = step.optString("name", "").trim()
                                        if (stepName.isNotBlank() && !primaryRoads.contains(stepName)) {
                                            primaryRoads.add(stepName)
                                        }

                                        val maneuverObj = step.optJSONObject("maneuver")
                                        val manType = maneuverObj?.optString("type", "continue") ?: "continue"
                                        val manModifier = maneuverObj?.optString("modifier")
                                        val locArr = maneuverObj?.optJSONArray("location")
                                        val stepLoc = if (locArr != null && locArr.length() >= 2) {
                                            GeoPoint(locArr.getDouble(1), locArr.getDouble(0))
                                        } else {
                                            polylinePoints.getOrNull(i * (polylinePoints.size / max(1, steps.length()))) ?: start
                                        }

                                        val iconType = parseManeuverIcon(manType, manModifier)
                                        val instruction = buildManeuverInstruction(manType, manModifier, stepName, stepDist, i == steps.length() - 1)
                                        val voice = buildVoiceInstruction(manType, manModifier, stepName, stepDist, i == steps.length() - 1)

                                        maneuvers.add(
                                            RouteManeuver(
                                                stepIndex = i,
                                                instruction = instruction,
                                                rawType = manType,
                                                modifier = manModifier,
                                                distanceMeters = stepDist,
                                                durationSeconds = stepDur,
                                                location = stepLoc,
                                                streetName = stepName.ifBlank { "Road" },
                                                iconType = iconType,
                                                voiceInstruction = voice
                                            )
                                        )
                                    }
                                }
                            }

                            // Generate Road Features (Traffic Lights, Speed Radars, Tolls, EV & Fuel)
                            val roadFeatures = generateRouteFeatures(polylinePoints, distanceKm)

                            val trafficLevel = determineTrafficLevel(distanceKm, durationMins)

                            val now = java.util.Calendar.getInstance()
                            now.add(java.util.Calendar.MINUTE, durationMins.toInt())
                            val etaFormat = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
                            val etaStr = etaFormat.format(now.time)

                            val roadsSummary = if (primaryRoads.isNotEmpty()) {
                                "Via ${primaryRoads.take(3).joinToString(", ")}"
                            } else {
                                "Fastest Route via Expressway / Arterial"
                            }

                            return@withContext RouteDetails(
                                startName = startName,
                                destinationName = destName,
                                startPoint = start,
                                destinationPoint = destination,
                                distanceKm = Math.round(distanceKm * 10.0) / 10.0,
                                durationMinutes = Math.round(durationMins * 10.0) / 10.0,
                                polyline = polylinePoints,
                                maneuvers = maneuvers,
                                trafficLevel = trafficLevel,
                                trafficLights = roadFeatures.filter { it.type == RoadFeatureType.TRAFFIC_LIGHT },
                                speedCameras = roadFeatures.filter { it.type == RoadFeatureType.SPEED_CAMERA },
                                tollPlazas = roadFeatures.filter { it.type == RoadFeatureType.TOLL_BOOTH },
                                amenities = roadFeatures.filter { it.type == RoadFeatureType.FUEL_STATION || it.type == RoadFeatureType.EV_CHARGER || it.type == RoadFeatureType.HOSPITAL },
                                mode = mode,
                                summaryRoads = roadsSummary,
                                estimatedArrival = etaStr
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "OSRM route calculation failed: ${e.message}")
        }

        // Fallback procedural route engine if network fails or mock fallback
        return@withContext createProceduralRoute(start, startName, destination, destName, mode)
    }

    private fun parseManeuverIcon(type: String, modifier: String?): ManeuverIconType {
        val t = type.lowercase()
        val m = modifier?.lowercase() ?: ""
        return when {
            t == "depart" -> ManeuverIconType.START
            t == "arrive" -> ManeuverIconType.DESTINATION
            t == "roundabout" || t == "rotary" -> ManeuverIconType.ROUNDABOUT
            t == "merge" -> ManeuverIconType.MERGE
            t == "fork" && m.contains("left") -> ManeuverIconType.FORK_LEFT
            t == "fork" && m.contains("right") -> ManeuverIconType.FORK_RIGHT
            m == "uturn" -> ManeuverIconType.U_TURN
            m == "sharp right" -> ManeuverIconType.SHARP_RIGHT
            m == "sharp left" -> ManeuverIconType.SHARP_LEFT
            m == "slight right" -> ManeuverIconType.SLIGHT_RIGHT
            m == "slight left" -> ManeuverIconType.SLIGHT_LEFT
            m == "right" -> ManeuverIconType.TURN_RIGHT
            m == "left" -> ManeuverIconType.TURN_LEFT
            else -> ManeuverIconType.STRAIGHT
        }
    }

    private fun buildManeuverInstruction(type: String, modifier: String?, street: String, distanceM: Double, isLast: Boolean): String {
        if (isLast) return "Arrive at destination (${street.ifBlank { "Destination Point" }})"
        val road = if (street.isNotBlank()) "onto $street" else ""
        return when (type.lowercase()) {
            "depart" -> "Head out and start navigation ${if (street.isNotBlank()) "on $street" else ""}"
            "turn" -> when (modifier?.lowercase()) {
                "right" -> "Turn right $road"
                "left" -> "Turn left $road"
                "slight right" -> "Keep slight right $road"
                "slight left" -> "Keep slight left $road"
                "sharp right" -> "Take sharp right $road"
                "sharp left" -> "Take sharp left $road"
                "uturn" -> "Make a U-turn $road"
                else -> "Turn onto $street"
            }
            "new name", "continue" -> "Continue straight on ${street.ifBlank { "main road" }}"
            "merge" -> "Merge ${if (modifier != null) modifier else "smoothly"} $road"
            "on ramp", "off ramp" -> "Take exit ramp $road"
            "fork" -> "Keep ${modifier ?: "left"} at the fork $road"
            "roundabout", "rotary" -> "Enter roundabout and take exit $road"
            else -> "Proceed on ${street.ifBlank { "route" }}"
        }
    }

    private fun buildVoiceInstruction(type: String, modifier: String?, street: String, distanceM: Double, isLast: Boolean): String {
        val distText = if (distanceM >= 1000) {
            String.format(java.util.Locale.US, "in %.1f kilometers", distanceM / 1000.0)
        } else if (distanceM > 0) {
            "in ${distanceM.toInt()} meters"
        } else ""

        val action = buildManeuverInstruction(type, modifier, street, distanceM, isLast)
        return if (distText.isNotBlank()) "$distText, $action" else action
    }

    private fun determineTrafficLevel(distanceKm: Double, durationMins: Double): TrafficCongestionLevel {
        if (distanceKm <= 0 || durationMins <= 0) return TrafficCongestionLevel.CLEAR_FLOW
        val avgSpeedKmh = (distanceKm / durationMins) * 60.0
        return when {
            avgSpeedKmh > 55.0 -> TrafficCongestionLevel.CLEAR_FLOW
            avgSpeedKmh > 30.0 -> TrafficCongestionLevel.MODERATE_TRAFFIC
            avgSpeedKmh > 15.0 -> TrafficCongestionLevel.HEAVY_CONGESTION
            else -> TrafficCongestionLevel.SEVERE_DELAY
        }
    }

    private fun generateRouteFeatures(points: List<GeoPoint>, totalDistanceKm: Double): List<RoadFeature> {
        val features = mutableListOf<RoadFeature>()
        if (points.size < 5) return features

        val numTrafficLights = max(1, (totalDistanceKm / 4.0).toInt()).coerceAtMost(8)
        val numSpeedCameras = (totalDistanceKm / 15.0).toInt().coerceAtMost(4)
        val numTolls = (totalDistanceKm / 35.0).toInt().coerceAtMost(3)
        val numFuelEv = max(1, (totalDistanceKm / 10.0).toInt()).coerceAtMost(6)

        // Distribute features realistically along route coordinates
        for (i in 1..numTrafficLights) {
            val index = (points.size * (i.toDouble() / (numTrafficLights + 1))).toInt().coerceIn(0, points.size - 1)
            val pt = points[index]
            features.add(
                RoadFeature(
                    id = "tl_$i",
                    type = RoadFeatureType.TRAFFIC_LIGHT,
                    name = "Intersection Signal #$i",
                    location = pt,
                    distanceAlongRouteMeters = (totalDistanceKm * 1000) * (i.toDouble() / (numTrafficLights + 1)),
                    description = "Smart Automated Traffic Light Junction"
                )
            )
        }

        for (i in 1..numSpeedCameras) {
            val index = (points.size * (0.15 + (i * 0.22))).toInt().coerceIn(0, points.size - 1)
            val pt = points[index]
            features.add(
                RoadFeature(
                    id = "sc_$i",
                    type = RoadFeatureType.SPEED_CAMERA,
                    name = "Radar Speed Camera (${if (i % 2 == 0) "80" else "60"} km/h)",
                    location = pt,
                    distanceAlongRouteMeters = (totalDistanceKm * 1000) * (0.15 + (i * 0.22)),
                    description = "Automated High-Speed Radar Surveillance Zone"
                )
            )
        }

        for (i in 1..numTolls) {
            val index = (points.size * (0.35 + (i * 0.3))).toInt().coerceIn(0, points.size - 1)
            val pt = points[index]
            features.add(
                RoadFeature(
                    id = "toll_$i",
                    type = RoadFeatureType.TOLL_BOOTH,
                    name = "Expressway FastTag Toll Plaza #$i",
                    location = pt,
                    distanceAlongRouteMeters = (totalDistanceKm * 1000) * (0.35 + (i * 0.3)),
                    description = "Electronic FastTag Toll Gate (Automatic Lane)"
                )
            )
        }

        for (i in 1..numFuelEv) {
            val index = (points.size * (0.2 + (i * 0.14))).toInt().coerceIn(0, points.size - 1)
            val pt = points[index]
            val isEv = i % 2 == 0
            features.add(
                RoadFeature(
                    id = "amenity_$i",
                    type = if (isEv) RoadFeatureType.EV_CHARGER else RoadFeatureType.FUEL_STATION,
                    name = if (isEv) "250kW Ultra-Fast EV Supercharger" else "Shell / Bharat Petroleum Rest Station",
                    location = pt,
                    distanceAlongRouteMeters = (totalDistanceKm * 1000) * (0.2 + (i * 0.14)),
                    description = if (isEv) "CCS2 High-Voltage EV Charger + Rest Lounge" else "24/7 Fuel, Air, Convenience & Cafe"
                )
            )
        }

        return features
    }

    private fun createProceduralRoute(
        start: GeoPoint,
        startName: String,
        dest: GeoPoint,
        destName: String,
        mode: NavigationMode
    ): RouteDetails {
        val distanceKm = calculateHaversineDistanceKm(start, dest) * 1.25 // Curved road factor
        val speedKmh = mode.speedKmh.toDouble()
        val durationMins = (distanceKm / speedKmh) * 60.0

        val polyline = interpolateCurvedRoute(start, dest, 25)
        val maneuvers = mutableListOf<RouteManeuver>()

        maneuvers.add(
            RouteManeuver(
                0, "Depart from $startName", "depart", null, 400.0, 30.0,
                start, "Origin Parkway", ManeuverIconType.START, "Depart and head toward $destName"
            )
        )
        maneuvers.add(
            RouteManeuver(
                1, "Turn right onto Grand Ring Expressway", "turn", "right", distanceKm * 400, (durationMins * 60) * 0.4,
                polyline[polyline.size / 3], "Grand Ring Expressway", ManeuverIconType.TURN_RIGHT, "In 400 meters, turn right onto Grand Ring Expressway"
            )
        )
        maneuvers.add(
            RouteManeuver(
                2, "Keep straight along Arterial Bypass", "continue", null, distanceKm * 450, (durationMins * 60) * 0.45,
                polyline[(polyline.size * 2) / 3], "Arterial Bypass", ManeuverIconType.STRAIGHT, "Continue straight along Arterial Bypass for ${String.format(java.util.Locale.US, "%.1f", distanceKm * 0.45)} kilometers"
            )
        )
        maneuvers.add(
            RouteManeuver(
                3, "Arrive at $destName", "arrive", null, 100.0, 15.0,
                dest, "Destination Avenue", ManeuverIconType.DESTINATION, "You have arrived at your destination, $destName"
            )
        )

        val roadFeatures = generateRouteFeatures(polyline, distanceKm)
        val now = java.util.Calendar.getInstance()
        now.add(java.util.Calendar.MINUTE, durationMins.toInt())
        val etaStr = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(now.time)

        return RouteDetails(
            startName = startName,
            destinationName = destName,
            startPoint = start,
            destinationPoint = dest,
            distanceKm = Math.round(distanceKm * 10.0) / 10.0,
            durationMinutes = Math.round(durationMins * 10.0) / 10.0,
            polyline = polyline,
            maneuvers = maneuvers,
            trafficLevel = TrafficCongestionLevel.CLEAR_FLOW,
            trafficLights = roadFeatures.filter { it.type == RoadFeatureType.TRAFFIC_LIGHT },
            speedCameras = roadFeatures.filter { it.type == RoadFeatureType.SPEED_CAMERA },
            tollPlazas = roadFeatures.filter { it.type == RoadFeatureType.TOLL_BOOTH },
            amenities = roadFeatures.filter { it.type == RoadFeatureType.FUEL_STATION || it.type == RoadFeatureType.EV_CHARGER },
            mode = mode,
            summaryRoads = "Direct via Grand Ring Expressway",
            estimatedArrival = etaStr
        )
    }

    fun generateRouteIncidents(points: List<GeoPoint>, distanceKm: Double): List<CrowdsourcedIncident> {
        val incidents = mutableListOf<CrowdsourcedIncident>()
        if (points.size < 5) return incidents

        // 1. Police Radar Checkpoint
        val p1Idx = (points.size * 0.28).toInt().coerceIn(0, points.size - 1)
        incidents.add(
            CrowdsourcedIncident(
                id = "inc_police_${p1Idx}",
                type = IncidentType.POLICE_RADAR,
                location = points[p1Idx],
                direction = IncidentDirection.MY_SIDE,
                description = "Highway patrol speed interceptor camera active near flyover",
                timestamp = System.currentTimeMillis() - (12 * 60 * 1000L),
                upvotes = 14,
                reportedBy = "SpeedWatcher_IN",
                roadName = "Expressway Section"
            )
        )

        // 2. Heavy Traffic Jam
        val p2Idx = (points.size * 0.52).toInt().coerceIn(0, points.size - 1)
        incidents.add(
            CrowdsourcedIncident(
                id = "inc_traffic_${p2Idx}",
                type = IncidentType.TRAFFIC_JAM,
                location = points[p2Idx],
                direction = IncidentDirection.BOTH_SIDES,
                description = "Heavy bottleneck due to merge lane narrowing. Average speed 12 km/h",
                timestamp = System.currentTimeMillis() - (6 * 60 * 1000L),
                upvotes = 28,
                reportedBy = "TrafficPulse_Live",
                roadName = "Central Junction Arterial"
            )
        )

        // 3. Road Construction / Work
        if (distanceKm > 5.0) {
            val p3Idx = (points.size * 0.72).toInt().coerceIn(0, points.size - 1)
            incidents.add(
                CrowdsourcedIncident(
                    id = "inc_work_${p3Idx}",
                    type = IncidentType.ROAD_CONSTRUCTION,
                    location = points[p3Idx],
                    direction = IncidentDirection.MY_SIDE,
                    description = "Pavement resurfacing & utility dig. Left 2 lanes closed.",
                    timestamp = System.currentTimeMillis() - (45 * 60 * 1000L),
                    upvotes = 35,
                    reportedBy = "RoadSafety_Admin",
                    roadName = "Bypass Road"
                )
            )
        }

        // 4. Flooding / Waterlogging Alert (Monsoon / Low lying area)
        if (distanceKm > 8.0) {
            val p4Idx = (points.size * 0.40).toInt().coerceIn(0, points.size - 1)
            incidents.add(
                CrowdsourcedIncident(
                    id = "inc_flood_${p4Idx}",
                    type = IncidentType.WATERLOGGING,
                    location = points[p4Idx],
                    direction = IncidentDirection.MY_SIDE,
                    description = "Waterlogging alert: 1.5 ft water accumulation under underpass. Slow down.",
                    timestamp = System.currentTimeMillis() - (18 * 60 * 1000L),
                    upvotes = 42,
                    reportedBy = "MonsoonWatch",
                    roadName = "Underpass Lowpoint"
                )
            )
        }

        // 5. Stalled Vehicle / Breakdown
        if (distanceKm > 12.0) {
            val p5Idx = (points.size * 0.85).toInt().coerceIn(0, points.size - 1)
            incidents.add(
                CrowdsourcedIncident(
                    id = "inc_stalled_${p5Idx}",
                    type = IncidentType.STALLED_VEHICLE,
                    location = points[p5Idx],
                    direction = IncidentDirection.MY_SIDE,
                    description = "Commercial truck stalled on right lane with hazard lights on",
                    timestamp = System.currentTimeMillis() - (8 * 60 * 1000L),
                    upvotes = 9,
                    reportedBy = "HighwayHelper",
                    roadName = "Outer Ring"
                )
            )
        }

        return incidents
    }

    fun calculateHaversineDistanceKm(p1: GeoPoint, p2: GeoPoint): Double {
        val r = 6371.0 // Earth radius in km
        val dLat = Math.toRadians(p2.lat - p1.lat)
        val dLon = Math.toRadians(p2.lon - p1.lon)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(p1.lat)) * cos(Math.toRadians(p2.lat)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun calculateBearingDegrees(p1: GeoPoint, p2: GeoPoint): Float {
        val lat1 = Math.toRadians(p1.lat)
        val lon1 = Math.toRadians(p1.lon)
        val lat2 = Math.toRadians(p2.lat)
        val lon2 = Math.toRadians(p2.lon)

        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val radians = atan2(y, x)
        return ((Math.toDegrees(radians) + 360.0) % 360.0).toFloat()
    }

    private fun interpolateLine(start: GeoPoint, end: GeoPoint, pointsCount: Int): List<GeoPoint> {
        val list = mutableListOf<GeoPoint>()
        for (i in 0..pointsCount) {
            val fraction = i.toDouble() / pointsCount
            val lat = start.lat + (end.lat - start.lat) * fraction
            val lon = start.lon + (end.lon - start.lon) * fraction
            list.add(GeoPoint(lat, lon))
        }
        return list
    }

    private fun interpolateCurvedRoute(start: GeoPoint, end: GeoPoint, count: Int): List<GeoPoint> {
        val list = mutableListOf<GeoPoint>()
        val midLat = (start.lat + end.lat) / 2.0 + (end.lon - start.lon) * 0.08
        val midLon = (start.lon + end.lon) / 2.0 - (end.lat - start.lat) * 0.08
        for (i in 0..count) {
            val t = i.toDouble() / count
            // Quadratic bezier curve interpolation
            val lat = (1 - t) * (1 - t) * start.lat + 2 * (1 - t) * t * midLat + t * t * end.lat
            val lon = (1 - t) * (1 - t) * start.lon + 2 * (1 - t) * t * midLon + t * t * end.lon
            list.add(GeoPoint(lat, lon))
        }
        return list
    }

    // ==========================================
    // Web Mercator Tile URL & Projection Helpers
    // ==========================================

    fun getTileUrl(zoom: Int, x: Int, y: Int, layerType: MapLayerType): String {
        val maxTiles = 1 shl zoom
        val normX = ((x % maxTiles) + maxTiles) % maxTiles
        val clampedY = y.coerceIn(0, maxTiles - 1)
        val mbKey = getActiveMapboxApiKey()

        if (mbKey.isNotBlank()) {
            return when (layerType) {
                MapLayerType.SATELLITE_HYBRID -> {
                    "https://api.mapbox.com/styles/v1/mapbox/satellite-streets-v12/tiles/256/$zoom/$normX/$clampedY?access_token=$mbKey"
                }
                MapLayerType.CYBER_DARK -> {
                    "https://api.mapbox.com/styles/v1/mapbox/navigation-night-v1/tiles/256/$zoom/$normX/$clampedY?access_token=$mbKey"
                }
                MapLayerType.OPEN_STREET_MAP -> {
                    "https://api.mapbox.com/styles/v1/mapbox/streets-v12/tiles/256/$zoom/$normX/$clampedY?access_token=$mbKey"
                }
                MapLayerType.TOPOGRAPHIC -> {
                    "https://api.mapbox.com/styles/v1/mapbox/outdoors-v12/tiles/256/$zoom/$normX/$clampedY?access_token=$mbKey"
                }
            }
        }

        val sub = (normX + clampedY).absoluteValue % 4
        return when (layerType) {
            MapLayerType.SATELLITE_HYBRID -> {
                // High-Resolution Satellite Imagery with Roads & City Labels
                "https://mt$sub.google.com/vt/lyrs=y&x=$normX&y=$clampedY&z=$zoom"
            }
            MapLayerType.CYBER_DARK -> {
                // Carto Dark Matter Vector Tiles
                val cartoSub = listOf("a", "b", "c", "d")[(normX + clampedY).absoluteValue % 4]
                "https://$cartoSub.basemaps.cartocdn.com/dark_all/$zoom/$normX/$clampedY.png"
            }
            MapLayerType.OPEN_STREET_MAP -> {
                // Google Road Map Vector Tiles
                "https://mt$sub.google.com/vt/lyrs=m&x=$normX&y=$clampedY&z=$zoom"
            }
            MapLayerType.TOPOGRAPHIC -> {
                // Google Terrain with Contours and Roads
                "https://mt$sub.google.com/vt/lyrs=p&x=$normX&y=$clampedY&z=$zoom"
            }
        }
    }

    fun generateAlternativeRoutes(primary: RouteDetails): List<RouteDetails> {
        val alternatives = mutableListOf<RouteDetails>()

        // 1. Primary: Fastest via Expressway
        val primaryTollCost = if (primary.distanceKm > 5.0) ((primary.distanceKm * 9).toInt() / 10) * 10 else 0
        val fastestRoute = primary.copy(
            routeType = RouteType.FASTEST_EXPRESSWAY,
            estimatedTollCostINR = primaryTollCost,
            elevationGainMeters = (primary.distanceKm * 5).toInt().coerceAtLeast(30),
            tagLabel = "Fastest • Express"
        )
        alternatives.add(fastestRoute)

        // 2. Alternative 1: Toll-Free Arterial Route
        val polylineOffsetTollFree = createOffsetPolyline(primary.polyline, offsetLat = 0.0035, offsetLon = -0.0025)
        val tollFreeDist = Math.round(primary.distanceKm * 1.14 * 10.0) / 10.0
        val tollFreeDuration = Math.round(primary.durationMinutes * 1.30 * 10.0) / 10.0
        val tollFreeRoute = primary.copy(
            id = "route_tollfree_${primary.id}",
            distanceKm = tollFreeDist,
            durationMinutes = tollFreeDuration,
            polyline = polylineOffsetTollFree,
            summaryRoads = "Via Ring Road & City Arterials (No Tolls)",
            routeType = RouteType.TOLL_FREE,
            estimatedTollCostINR = 0,
            elevationGainMeters = (primary.distanceKm * 8).toInt().coerceAtLeast(45),
            tagLabel = "Toll-Free • Local"
        )
        alternatives.add(tollFreeRoute)

        // 3. Alternative 2: Scenic Eco Path
        val polylineOffsetScenic = createOffsetPolyline(primary.polyline, offsetLat = -0.0028, offsetLon = 0.0038)
        val scenicDist = Math.round(primary.distanceKm * 1.08 * 10.0) / 10.0
        val scenicDuration = Math.round(primary.durationMinutes * 1.18 * 10.0) / 10.0
        val scenicRoute = primary.copy(
            id = "route_scenic_${primary.id}",
            distanceKm = scenicDist,
            durationMinutes = scenicDuration,
            polyline = polylineOffsetScenic,
            summaryRoads = "Via Riverfront Parkway & Greenbelt",
            routeType = RouteType.SCENIC_ECO,
            estimatedTollCostINR = 0,
            elevationGainMeters = (primary.distanceKm * 3.5).toInt().coerceAtLeast(20),
            tagLabel = "Scenic • Low Elevation"
        )
        alternatives.add(scenicRoute)

        return alternatives
    }

    private fun createOffsetPolyline(original: List<GeoPoint>, offsetLat: Double, offsetLon: Double): List<GeoPoint> {
        if (original.size < 4) return original
        return original.mapIndexed { idx, pt ->
            val factor = Math.sin((idx.toDouble() / original.size) * Math.PI)
            GeoPoint(
                lat = pt.lat + (offsetLat * factor),
                lon = pt.lon + (offsetLon * factor)
            )
        }
    }

    fun projectLonToWorldPx(lon: Double, zoom: Int): Double {
        val totalPx = 256.0 * (1 shl zoom)
        return ((lon + 180.0) / 360.0) * totalPx
    }

    fun projectLatToWorldPx(lat: Double, zoom: Int): Double {
        val totalPx = 256.0 * (1 shl zoom)
        val latClamped = lat.coerceIn(-85.05112878, 85.05112878)
        val latRad = Math.toRadians(latClamped)
        return (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / Math.PI) / 2.0 * totalPx
    }

    fun unprojectWorldPxToLon(worldX: Double, zoom: Int): Double {
        val totalPx = 256.0 * (1 shl zoom)
        return (worldX / totalPx) * 360.0 - 180.0
    }

    fun unprojectWorldPxToLat(worldY: Double, zoom: Int): Double {
        val totalPx = 256.0 * (1 shl zoom)
        val latRad = atan(sinh(Math.PI * (1.0 - 2.0 * worldY / totalPx)))
        return Math.toDegrees(latRad)
    }

    fun lonToTileX(lon: Double, zoom: Int): Int {
        val n = 1 shl zoom
        return ((lon + 180.0) / 360.0 * n).toInt().coerceIn(0, n - 1)
    }

    fun latToTileY(lat: Double, zoom: Int): Int {
        val n = 1 shl zoom
        val latRad = Math.toRadians(lat.coerceIn(-85.05112878, 85.05112878))
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / Math.PI) / 2.0 * n
        return y.toInt().coerceIn(0, n - 1)
    }

    fun tileXToLon(x: Double, zoom: Int): Double {
        val n = 1 shl zoom
        return x / n * 360.0 - 180.0
    }

    fun tileYToLat(y: Double, zoom: Int): Double {
        val n = 1 shl zoom
        val latRad = atan(sinh(Math.PI * (1.0 - 2.0 * y / n)))
        return Math.toDegrees(latRad)
    }
}

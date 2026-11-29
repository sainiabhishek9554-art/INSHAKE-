package com.example.data.api

import android.util.Log
import com.example.data.model.RegionalTelemetryData
import com.example.data.model.WorldMacroTelemetryData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object LiveTelemetryService {
    private const val TAG = "LiveTelemetryService"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    // City & Country Coordinates map for instant accurate Open-Meteo Air Quality & Weather API calls
    private val cityCoordinates = mapOf(
        "new delhi" to Pair(28.6139, 77.2090),
        "delhi" to Pair(28.6139, 77.2090),
        "delhi ncr" to Pair(28.6139, 77.2090),
        "mumbai" to Pair(19.0760, 72.8777),
        "maharashtra" to Pair(19.0760, 72.8777),
        "bengaluru" to Pair(12.9716, 77.5946),
        "karnataka" to Pair(12.9716, 77.5946),
        "chennai" to Pair(13.0827, 80.2707),
        "tamil nadu" to Pair(13.0827, 80.2707),
        "hyderabad" to Pair(17.3850, 78.4867),
        "telangana" to Pair(17.3850, 78.4867),
        "ahmedabad" to Pair(23.0225, 72.5714),
        "gujarat" to Pair(23.0225, 72.5714),
        "chandigarh" to Pair(30.7333, 76.7794),
        "haryana" to Pair(28.4595, 77.0266),
        "punjab" to Pair(30.9010, 75.8573),
        "lucknow" to Pair(26.8467, 80.9462),
        "uttar pradesh" to Pair(26.8467, 80.9462),
        "patna" to Pair(25.5941, 85.1376),
        "bihar" to Pair(25.5941, 85.1376),
        "jaipur" to Pair(26.9124, 75.7873),
        "rajasthan" to Pair(26.9124, 75.7873),
        "kolkata" to Pair(22.5726, 88.3639),
        "west bengal" to Pair(22.5726, 88.3639),
        "thiruvananthapuram" to Pair(8.5241, 76.9366),
        "kerala" to Pair(8.5241, 76.9366),
        "india" to Pair(28.6139, 77.2090),
        "austin" to Pair(30.2672, -97.7431),
        "texas" to Pair(30.2672, -97.7431),
        "sacramento" to Pair(38.5816, -121.4944),
        "california" to Pair(37.7749, -122.4194),
        "new york" to Pair(40.7128, -74.0060),
        "washington state" to Pair(47.6062, -122.3321),
        "washington dc" to Pair(38.9072, -77.0369),
        "washington, d.c." to Pair(38.9072, -77.0369),
        "united states" to Pair(38.9072, -77.0369),
        "usa" to Pair(38.9072, -77.0369),
        "us" to Pair(38.9072, -77.0369),
        "london" to Pair(51.5074, -0.1278),
        "united kingdom" to Pair(51.5074, -0.1278),
        "uk" to Pair(51.5074, -0.1278),
        "england" to Pair(51.5074, -0.1278),
        "scotland" to Pair(55.9533, -3.1883),
        "berlin" to Pair(52.5200, 13.4050),
        "germany" to Pair(52.5200, 13.4050),
        "bavaria" to Pair(48.1351, 11.5820),
        "tokyo" to Pair(35.6762, 139.6503),
        "japan" to Pair(35.6762, 139.6503),
        "dubai" to Pair(25.2048, 55.2708),
        "abu dhabi" to Pair(24.4539, 54.3773),
        "united arab emirates" to Pair(24.4539, 54.3773),
        "uae" to Pair(24.4539, 54.3773),
        "paris" to Pair(48.8566, 2.3522),
        "france" to Pair(48.8566, 2.3522),
        "beijing" to Pair(39.9042, 116.4074),
        "china" to Pair(39.9042, 116.4074),
        "guangdong" to Pair(23.1291, 113.2644),
        "riyadh" to Pair(24.7136, 46.6753),
        "saudi arabia" to Pair(24.7136, 46.6753),
        "toronto" to Pair(43.6532, -79.3832),
        "ottawa" to Pair(45.4215, -75.6972),
        "ontario" to Pair(43.6532, -79.3832),
        "canada" to Pair(45.4215, -75.6972),
        "sydney" to Pair(-33.8688, 151.2093),
        "canberra" to Pair(-35.2809, 149.1300),
        "australia" to Pair(-35.2809, 149.1300),
        "rome" to Pair(41.9028, 12.4964),
        "italy" to Pair(41.9028, 12.4964),
        "madrid" to Pair(40.4168, -3.7038),
        "spain" to Pair(40.4168, -3.7038),
        "brasilia" to Pair(-15.7975, -47.8919),
        "sao paulo" to Pair(-23.5505, -46.6333),
        "brazil" to Pair(-15.7975, -47.8919),
        "moscow" to Pair(55.7558, 37.6173),
        "russia" to Pair(55.7558, 37.6173),
        "seoul" to Pair(37.5665, 126.9780),
        "south korea" to Pair(37.5665, 126.9780),
        "singapore" to Pair(1.3521, 103.8198),
        "amsterdam" to Pair(52.3676, 4.9041),
        "netherlands" to Pair(52.3676, 4.9041),
        "bern" to Pair(46.9480, 7.4474),
        "zurich" to Pair(47.3769, 8.5417),
        "switzerland" to Pair(46.9480, 7.4474),
        "stockholm" to Pair(59.3293, 18.0686),
        "sweden" to Pair(59.3293, 18.0686),
        "oslo" to Pair(59.9139, 10.7522),
        "norway" to Pair(59.9139, 10.7522),
        "copenhagen" to Pair(55.6761, 12.5683),
        "denmark" to Pair(55.6761, 12.5683),
        "helsinki" to Pair(60.1699, 24.9384),
        "finland" to Pair(60.1699, 24.9384),
        "pretoria" to Pair(-25.7479, 28.2293),
        "johannesburg" to Pair(-26.2041, 28.0473),
        "south africa" to Pair(-25.7479, 28.2293),
        "cairo" to Pair(30.0444, 31.2357),
        "egypt" to Pair(30.0444, 31.2357),
        "abuja" to Pair(9.0765, 7.3986),
        "lagos" to Pair(6.5244, 3.3792),
        "nigeria" to Pair(9.0765, 7.3986),
        "nairobi" to Pair(-1.2921, 36.8219),
        "kenya" to Pair(-1.2921, 36.8219),
        "ankara" to Pair(39.9334, 32.8597),
        "istanbul" to Pair(41.0082, 28.9784),
        "turkey" to Pair(39.9334, 32.8597),
        "jerusalem" to Pair(31.7683, 35.2137),
        "tel aviv" to Pair(32.0853, 34.7818),
        "israel" to Pair(31.7683, 35.2137),
        "doha" to Pair(25.2854, 51.5310),
        "qatar" to Pair(25.2854, 51.5310),
        "kuwait city" to Pair(29.3759, 47.9774),
        "kuwait" to Pair(29.3759, 47.9774),
        "muscat" to Pair(23.5880, 58.3829),
        "oman" to Pair(23.5880, 58.3829),
        "mexico city" to Pair(19.4326, -99.1332),
        "mexico" to Pair(19.4326, -99.1332),
        "buenos aires" to Pair(-34.6037, -58.3816),
        "argentina" to Pair(-34.6037, -58.3816),
        "santiago" to Pair(-33.4489, -70.6693),
        "chile" to Pair(-33.4489, -70.6693),
        "bogota" to Pair(4.7110, -74.0721),
        "colombia" to Pair(4.7110, -74.0721),
        "jakarta" to Pair(-6.2088, 106.8456),
        "indonesia" to Pair(-6.2088, 106.8456),
        "kuala lumpur" to Pair(3.1390, 101.6869),
        "malaysia" to Pair(3.1390, 101.6869),
        "bangkok" to Pair(13.7563, 100.5018),
        "thailand" to Pair(13.7563, 100.5018),
        "hanoi" to Pair(21.0285, 105.8542),
        "vietnam" to Pair(21.0285, 105.8542),
        "manila" to Pair(14.5995, 120.9842),
        "philippines" to Pair(14.5995, 120.9842)
    )

    // Country Code ISO mapping for World Bank API
    private val countryIsoMap = mapOf(
        "india" to "IN",
        "united states" to "US",
        "usa" to "US",
        "united kingdom" to "GB",
        "uk" to "GB",
        "germany" to "DE",
        "japan" to "JP",
        "china" to "CN",
        "france" to "FR",
        "brazil" to "BR",
        "italy" to "IT",
        "canada" to "CA",
        "russia" to "RU",
        "mexico" to "MX",
        "australia" to "AU",
        "south korea" to "KR",
        "spain" to "ES",
        "indonesia" to "ID",
        "saudi arabia" to "SA",
        "netherlands" to "NL",
        "turkey" to "TR",
        "switzerland" to "CH",
        "singapore" to "SG",
        "united arab emirates" to "AE",
        "uae" to "AE",
        "sweden" to "SE",
        "argentina" to "AR",
        "norway" to "NO",
        "nigeria" to "NG",
        "egypt" to "EG",
        "south africa" to "ZA",
        "malaysia" to "MY",
        "vietnam" to "VN",
        "philippines" to "PH",
        "thailand" to "TH",
        "israel" to "IL",
        "denmark" to "DK",
        "finland" to "FI",
        "chile" to "CL",
        "colombia" to "CO",
        "qatar" to "QA",
        "kuwait" to "KW",
        "oman" to "OM",
        "kenya" to "KE"
    )

    data class ImfEconomicData(
        val gdpTotalFormatted: String? = null,
        val gdpPerCapitaFormatted: String? = null,
        val pppGdpFormatted: String? = null,
        val year: String? = null
    )

    suspend fun syncLiveEnvironmentalData(telemetry: RegionalTelemetryData): RegionalTelemetryData = withContext(Dispatchers.IO) {
        val queryKey = telemetry.stateOrProvince.lowercase().trim()
        val cityKey = telemetry.capitalOrMajorCity.lowercase().split("/").first().trim()
        val countryKey = telemetry.country.lowercase().trim()

        val coords = cityCoordinates[queryKey]
            ?: cityCoordinates[cityKey]
            ?: cityCoordinates[countryKey]
            ?: cityCoordinates["new delhi"]!!

        try {
            // 1. Fetch live Open-Meteo Weather
            val weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude=${coords.first}&longitude=${coords.second}&current=temperature_2m,relative_humidity_2m,apparent_temperature,wind_speed_10m,uv_index"
            val weatherReq = Request.Builder().url(weatherUrl).build()
            val weatherResp = client.newCall(weatherReq).execute()

            var tempC = telemetry.tempC
            var feelsLikeC = telemetry.feelsLikeC
            var humidity = telemetry.humidity
            var windKmh = telemetry.windKmh
            var uvIndex = telemetry.uvIndex

            if (weatherResp.isSuccessful) {
                weatherResp.body?.string()?.let { bodyStr ->
                    val root = JSONObject(bodyStr)
                    if (root.has("current")) {
                        val current = root.getJSONObject("current")
                        tempC = current.optDouble("temperature_2m", tempC.toDouble()).toInt()
                        feelsLikeC = current.optDouble("apparent_temperature", feelsLikeC.toDouble()).toInt()
                        humidity = current.optInt("relative_humidity_2m", humidity)
                        windKmh = current.optDouble("wind_speed_10m", windKmh.toDouble()).toInt()
                        uvIndex = current.optDouble("uv_index", uvIndex.toDouble()).toInt()
                    }
                }
            }

            // 2. Fetch live Open-Meteo Air Quality (US AQI, European AQI, PM2.5, PM10)
            val aqiUrl = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=${coords.first}&longitude=${coords.second}&current=us_aqi,european_aqi,pm10,pm2_5"
            val aqiReq = Request.Builder().url(aqiUrl).build()
            val aqiResp = client.newCall(aqiReq).execute()

            var aqi = telemetry.aqi
            var pm25 = telemetry.pm25
            var pm10 = telemetry.pm10
            var aqiStatus = telemetry.aqiStatus

            if (aqiResp.isSuccessful) {
                aqiResp.body?.string()?.let { bodyStr ->
                    val root = JSONObject(bodyStr)
                    if (root.has("current")) {
                        val current = root.getJSONObject("current")
                        val liveUsAqi = current.optInt("us_aqi", aqi)
                        val liveEuAqi = current.optInt("european_aqi", aqi)
                        aqi = if (liveUsAqi > 0) liveUsAqi else liveEuAqi
                        pm25 = current.optDouble("pm2_5", pm25)
                        pm10 = current.optDouble("pm10", pm10)

                        aqiStatus = when {
                            aqi <= 50 -> "Good & Pristine"
                            aqi <= 100 -> "Moderate & Satisfactory"
                            aqi <= 150 -> "Unhealthy for Sensitive Groups"
                            aqi <= 200 -> "Unhealthy"
                            else -> "Very Unhealthy / Hazardous"
                        }
                    }
                }
            }

            var updatedGdpTotal = telemetry.gdpTotal
            var updatedGdpPerCapita = telemetry.gdpPerCapita
            var sourceSuffix = "Open-Meteo & Live Sensors"
            val isoCode = countryIsoMap[countryKey] ?: telemetry.countryCode.lowercase()

            if (isoCode.isNotBlank() && (telemetry.stateOrProvince.contains("National", ignoreCase = true) || telemetry.stateOrProvince.contains(telemetry.country, ignoreCase = true))) {
                // 3. Fetch Live IMF World Economic Outlook (WEO) Data
                val imfData = syncImfWeoData(isoCode.uppercase())
                if (imfData.gdpTotalFormatted != null) {
                    updatedGdpTotal = if (imfData.pppGdpFormatted != null) {
                        "${imfData.gdpTotalFormatted} (${imfData.pppGdpFormatted})"
                    } else {
                        imfData.gdpTotalFormatted
                    }
                    if (imfData.gdpPerCapitaFormatted != null) {
                        updatedGdpPerCapita = imfData.gdpPerCapitaFormatted
                    }
                    sourceSuffix = "IMF WEO Database (${imfData.year ?: "2025"}) & Open-Meteo"
                } else {
                    // Fallback to World Bank API
                    val (liveGdp, wbYear) = syncWorldBankGdpData(isoCode)
                    if (liveGdp != null) {
                        updatedGdpTotal = liveGdp
                        sourceSuffix = "World Bank DataBank ($wbYear) & Open-Meteo"
                    }
                }
            }

            telemetry.copy(
                tempC = tempC,
                feelsLikeC = feelsLikeC,
                humidity = humidity,
                windKmh = windKmh,
                uvIndex = uvIndex,
                aqi = aqi,
                pm25 = Math.round(pm25 * 10.0) / 10.0,
                pm10 = Math.round(pm10 * 10.0) / 10.0,
                aqiStatus = aqiStatus,
                gdpTotal = updatedGdpTotal,
                gdpPerCapita = updatedGdpPerCapita,
                officialDataSource = "${telemetry.officialDataSource} • Live Synced via $sourceSuffix"
            )
        } catch (e: Exception) {
            Log.w(TAG, "Live telemetry fetch failed, falling back to verified cached dataset: ${e.message}")
            telemetry
        }
    }

    /**
     * Queries the official IMF World Economic Outlook (WEO) SDMX JSON API
     * Indicators:
     * - NGDPD: Gross Domestic Product, current prices (Billions of U.S. dollars)
     * - NGDPDPC: Gross Domestic Product per capita, current prices (U.S. dollars)
     * - PPPGDP: Gross Domestic Product, current prices (Billions of International dollars, PPP)
     */
    suspend fun syncImfWeoData(countryIso: String): ImfEconomicData = withContext(Dispatchers.IO) {
        try {
            val url = "http://dataservices.imf.org/REST/SDMX_JSON.svc/CompactData/WEO/A.$countryIso.NGDPD+NGDPDPC+PPPGDP?startPeriod=2022&endPeriod=2025"
            val req = Request.Builder()
                .url(url)
                .addHeader("Accept", "application/json")
                .build()
            val resp = client.newCall(req).execute()

            if (resp.isSuccessful) {
                resp.body?.string()?.let { bodyStr ->
                    val root = JSONObject(bodyStr)
                    val compactData = root.optJSONObject("CompactData") ?: return@withContext ImfEconomicData()
                    val dataSet = compactData.optJSONObject("DataSet") ?: return@withContext ImfEconomicData()
                    val seriesObj = dataSet.opt("Series") ?: return@withContext ImfEconomicData()

                    var gdpNominal: Double? = null
                    var gdpPerCapita: Double? = null
                    var pppGdp: Double? = null
                    var latestYear: String? = null

                    fun processSeries(series: JSONObject) {
                        val indicator = series.optString("@INDICATOR")
                        val obsObj = series.opt("Obs") ?: return

                        fun extractObs(obs: JSONObject) {
                            val timePeriod = obs.optString("@TIME_PERIOD")
                            val obsVal = obs.optDouble("@OBS_VALUE", -1.0)
                            if (obsVal > 0) {
                                when (indicator) {
                                    "NGDPD" -> {
                                        gdpNominal = obsVal
                                        latestYear = timePeriod
                                    }
                                    "NGDPDPC" -> {
                                        gdpPerCapita = obsVal
                                    }
                                    "PPPGDP" -> {
                                        pppGdp = obsVal
                                    }
                                }
                            }
                        }

                        if (obsObj is JSONArray) {
                            for (i in 0 until obsObj.length()) {
                                val item = obsObj.optJSONObject(i)
                                if (item != null) extractObs(item)
                            }
                        } else if (obsObj is JSONObject) {
                            extractObs(obsObj)
                        }
                    }

                    if (seriesObj is JSONArray) {
                        for (i in 0 until seriesObj.length()) {
                            val item = seriesObj.optJSONObject(i)
                            if (item != null) processSeries(item)
                        }
                    } else if (seriesObj is JSONObject) {
                        processSeries(seriesObj)
                    }

                    if (gdpNominal != null && gdpNominal!! > 0) {
                        val nomVal = gdpNominal!!
                        val formattedGdp = if (nomVal >= 1000.0) {
                            val inTrillions = nomVal / 1000.0
                            String.format(java.util.Locale.US, "$%.2f Trillion", inTrillions)
                        } else {
                            String.format(java.util.Locale.US, "$%.1f Billion", nomVal)
                        }

                        val formattedPerCapita = if (gdpPerCapita != null && gdpPerCapita!! > 0) {
                            String.format(java.util.Locale.US, "$%,d", gdpPerCapita!!.toLong())
                        } else null

                        val formattedPpp = if (pppGdp != null && pppGdp!! > 0) {
                            val pppVal = pppGdp!!
                            if (pppVal >= 1000.0) {
                                String.format(java.util.Locale.US, "$%.1fT PPP", pppVal / 1000.0)
                            } else {
                                String.format(java.util.Locale.US, "$%.0fB PPP", pppVal)
                            }
                        } else null

                        return@withContext ImfEconomicData(
                            gdpTotalFormatted = formattedGdp,
                            gdpPerCapitaFormatted = formattedPerCapita,
                            pppGdpFormatted = formattedPpp,
                            year = latestYear
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "IMF WEO API query failed: ${e.message}")
        }
        ImfEconomicData()
    }

    suspend fun syncWorldBankGdpData(countryCode: String): Pair<String?, String?> = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.worldbank.org/v2/country/$countryCode/indicator/NY.GDP.MKTP.CD?format=json&date=2020:2025"
            val req = Request.Builder().url(url).build()
            val resp = client.newCall(req).execute()
            if (resp.isSuccessful) {
                resp.body?.string()?.let { bodyStr ->
                    val array = JSONArray(bodyStr)
                    if (array.length() > 1) {
                        val dataArray = array.getJSONArray(1)
                        for (i in 0 until dataArray.length()) {
                            val record = dataArray.getJSONObject(i)
                            val value = record.optDouble("value", -1.0)
                            val year = record.optString("date")
                            if (value > 0) {
                                val gdpInTrillions = value / 1_000_000_000_000.0
                                val formatted = "$${String.format("%.2f", gdpInTrillions)} Trillion ($year WB)"
                                return@withContext Pair(formatted, year)
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "World Bank API fetch failed: ${e.message}")
        }
        Pair(null, null)
    }
}

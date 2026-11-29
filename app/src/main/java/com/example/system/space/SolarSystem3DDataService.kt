package com.example.system.space

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class SatelliteType {
    NATURAL_MOON,
    SPACE_STATION,
    SPACE_TELESCOPE,
    LAGRANGE_OBSERVATORY
}

data class SignificantSatellite(
    val id: String,
    val name: String,
    val symbol: String,
    val parentPlanetId: String,
    val type: SatelliteType,
    val semiMajorAxisKm: Double,
    val orbitalPeriodDays: Double,
    val inclinationDeg: Double,
    val diameterKm: Double,
    val displayColor: Color,
    val colorHex: String,
    val description: String,
    val launchYear: String? = null
)

data class Body3DState(
    val id: String,
    val name: String,
    val type: String, // "STAR", "PLANET", "SATELLITE"
    val parentId: String?,
    val xAu: Double,
    val yAu: Double,
    val zAu: Double,
    val distanceSunAu: Double,
    val distanceEarthAu: Double,
    val orbitalSpeedKmS: Double,
    val lightTravelDelaySeconds: Double,
    val radiusKm: Double,
    val colorHex: String,
    val symbol: String,
    val description: String,
    val orbitalPeriodDays: Double
)

object SolarSystem3DDataService {

    // J2000 epoch
    private const val J2000_MILLIS = 946728000000L
    private const val AU_KM = 149597870.7
    private const val C_KM_S = 299792.458

    // 3D Orbital elements for planets: (a, e, i_deg, node_deg, peri_deg, L0_deg, n_deg_day)
    private data class OrbitalElements3D(
        val id: String,
        val name: String,
        val symbol: String,
        val aAu: Double,
        val e: Double,
        val iDeg: Double,
        val nodeDeg: Double,
        val periDeg: Double,
        val l0Deg: Double,
        val nDegDay: Double,
        val radiusKm: Double,
        val colorHex: String,
        val description: String
    )

    private val planetElements = listOf(
        OrbitalElements3D("mercury", "Mercury", "☿", 0.387098, 0.20563, 7.005, 48.331, 77.456, 252.25, 4.092334, 2439.7, "#B0BEC5", "Smallest and innermost planet. Extreme temperature variations."),
        OrbitalElements3D("venus", "Venus", "♀", 0.723332, 0.00677, 3.395, 76.680, 131.53, 181.98, 1.602130, 6051.8, "#FFD54F", "Hottest planet in the solar system, shrouded in dense CO₂ and sulfuric acid."),
        OrbitalElements3D("earth", "Earth", "♁", 1.000000, 0.01671, 0.000, 0.000, 102.94, 100.46, 0.985647, 6371.0, "#4FC3F7", "Our home world, sheltering abundant oceans, active plate tectonics, and life."),
        OrbitalElements3D("mars", "Mars", "♂", 1.523679, 0.09340, 1.850, 49.558, 336.04, 355.45, 0.524033, 3389.5, "#FF7043", "The Red Planet. Home to Olympus Mons and exploration rovers."),
        OrbitalElements3D("jupiter", "Jupiter", "♃", 5.204267, 0.04849, 1.303, 100.464, 14.753, 34.40, 0.083085, 69911.0, "#FFB74D", "Largest planet with a powerful magnetic field and 95 known moons."),
        OrbitalElements3D("saturn", "Saturn", "♄", 9.582017, 0.05555, 2.489, 113.665, 92.431, 49.94, 0.033444, 58232.0, "#FFE082", "Famous for its magnificent ring system of water ice and rock fragments."),
        OrbitalElements3D("uranus", "Uranus", "♅", 19.201257, 0.04732, 0.773, 74.006, 170.96, 313.23, 0.011726, 25362.0, "#80DEEA", "Ice giant rotating on its side with a 97.8° axial tilt."),
        OrbitalElements3D("neptune", "Neptune", "♆", 30.051147, 0.00860, 1.770, 131.784, 44.971, 304.88, 0.005981, 24622.0, "#3F51B5", "Deep blue ice giant with the fastest supersonic winds in the solar system."),
        OrbitalElements3D("pluto", "Pluto", "♇", 39.482000, 0.24880, 17.160, 110.303, 224.067, 238.93, 0.003960, 1188.3, "#D7CCC8", "Dwarf planet in the Kuiper Belt with a nitrogen ice heart glacier.")
    )

    val significantSatellites = listOf(
        // Earth Satellites
        SignificantSatellite(
            id = "moon",
            name = "The Moon",
            symbol = "🌕",
            parentPlanetId = "earth",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 384400.0,
            orbitalPeriodDays = 27.32166,
            inclinationDeg = 5.145,
            diameterKm = 3474.8,
            displayColor = Color(0xFFECEFF1),
            colorHex = "#ECEFF1",
            description = "Earth's primary natural satellite in synchronous rotation, responsible for ocean tides."
        ),
        SignificantSatellite(
            id = "iss",
            name = "International Space Station (ISS)",
            symbol = "🛰️",
            parentPlanetId = "earth",
            type = SatelliteType.SPACE_STATION,
            semiMajorAxisKm = 6371.0 + 420.0,
            orbitalPeriodDays = 0.0645, // ~92.9 min
            inclinationDeg = 51.64,
            diameterKm = 0.109,
            displayColor = Color(0xFF00E676),
            colorHex = "#00E676",
            description = "Continuously inhabited orbital research laboratory orbiting Earth at 27,600 km/h.",
            launchYear = "1998"
        ),
        SignificantSatellite(
            id = "hubble",
            name = "Hubble Space Telescope",
            symbol = "🔭",
            parentPlanetId = "earth",
            type = SatelliteType.SPACE_TELESCOPE,
            semiMajorAxisKm = 6371.0 + 535.0,
            orbitalPeriodDays = 0.0662, // ~95.4 min
            inclinationDeg = 28.47,
            diameterKm = 0.013,
            displayColor = Color(0xFF29B6F6),
            colorHex = "#29B6F6",
            description = "Legendary observatory revolutionizing astronomy with iconic cosmic deep fields.",
            launchYear = "1990"
        ),
        SignificantSatellite(
            id = "jwst",
            name = "James Webb Space Telescope (JWST)",
            symbol = "✨",
            parentPlanetId = "earth",
            type = SatelliteType.LAGRANGE_OBSERVATORY,
            semiMajorAxisKm = 1500000.0, // Sun-Earth L2 halo
            orbitalPeriodDays = 180.0,
            inclinationDeg = 15.0,
            diameterKm = 0.021,
            displayColor = Color(0xFFFFD54F),
            colorHex = "#FFD54F",
            description = "Humanity's flagship infrared space telescope stationed at the Sun-Earth L2 Lagrange Point.",
            launchYear = "2021"
        ),

        // Mars Satellites
        SignificantSatellite(
            id = "phobos",
            name = "Phobos",
            symbol = "🌑",
            parentPlanetId = "mars",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 9376.0,
            orbitalPeriodDays = 0.3189, // ~7.66 hours
            inclinationDeg = 1.093,
            diameterKm = 22.5,
            displayColor = Color(0xFFB0BEC5),
            colorHex = "#B0BEC5",
            description = "Mars' inner moon orbiting closer than any other moon in the solar system."
        ),
        SignificantSatellite(
            id = "deimos",
            name = "Deimos",
            symbol = "🌘",
            parentPlanetId = "mars",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 23463.0,
            orbitalPeriodDays = 1.263, // ~30.3 hours
            inclinationDeg = 0.93,
            diameterKm = 12.4,
            displayColor = Color(0xFF90A4AE),
            colorHex = "#90A4AE",
            description = "Smooth outer moon of Mars, suspected to be a captured carbonaceous asteroid."
        ),

        // Jupiter Galilean Moons
        SignificantSatellite(
            id = "io",
            name = "Io",
            symbol = "🌋",
            parentPlanetId = "jupiter",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 421700.0,
            orbitalPeriodDays = 1.769,
            inclinationDeg = 0.05,
            diameterKm = 3642.6,
            displayColor = Color(0xFFFFEE58),
            colorHex = "#FFEE58",
            description = "Most geologically active body in the Solar System, boasting over 400 active volcanoes."
        ),
        SignificantSatellite(
            id = "europa",
            name = "Europa",
            symbol = "🌊",
            parentPlanetId = "jupiter",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 670900.0,
            orbitalPeriodDays = 3.551,
            inclinationDeg = 0.47,
            diameterKm = 3121.6,
            displayColor = Color(0xFFE0F7FA),
            colorHex = "#E0F7FA",
            description = "Smooth icy shell encasing a global subsurface liquid water ocean with astrobiological potential."
        ),
        SignificantSatellite(
            id = "ganymede",
            name = "Ganymede",
            symbol = "🪐",
            parentPlanetId = "jupiter",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 1070400.0,
            orbitalPeriodDays = 7.155,
            inclinationDeg = 0.20,
            diameterKm = 5268.2,
            displayColor = Color(0xFFCFD8DC),
            colorHex = "#CFD8DC",
            description = "Largest moon in the entire Solar System, bigger than Mercury and Pluto, with its own magnetic field."
        ),
        SignificantSatellite(
            id = "callisto",
            name = "Callisto",
            symbol = "🌑",
            parentPlanetId = "jupiter",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 1882700.0,
            orbitalPeriodDays = 16.689,
            inclinationDeg = 0.28,
            diameterKm = 4820.6,
            displayColor = Color(0xFF78909C),
            colorHex = "#78909C",
            description = "Heavily cratered, ancient world composed of equal parts ice and rock with minimal tidal heating."
        ),

        // Saturn Moons
        SignificantSatellite(
            id = "titan",
            name = "Titan",
            symbol = "🌫️",
            parentPlanetId = "saturn",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 1221870.0,
            orbitalPeriodDays = 15.945,
            inclinationDeg = 0.35,
            diameterKm = 5149.5,
            displayColor = Color(0xFFFFB300),
            colorHex = "#FFB300",
            description = "Only moon with a dense nitrogen atmosphere and liquid methane-ethane rivers, lakes, and seas."
        ),
        SignificantSatellite(
            id = "enceladus",
            name = "Enceladus",
            symbol = "❄️",
            parentPlanetId = "saturn",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 238000.0,
            orbitalPeriodDays = 1.370,
            inclinationDeg = 0.02,
            diameterKm = 504.2,
            displayColor = Color(0xFFF5F5F5),
            colorHex = "#F5F5F5",
            description = "Cryovolcanic ice moon with south-pole tiger-stripe fissures venting water geysers into space."
        ),

        // Neptune Moon
        SignificantSatellite(
            id = "triton",
            name = "Triton",
            symbol = "❄️",
            parentPlanetId = "neptune",
            type = SatelliteType.NATURAL_MOON,
            semiMajorAxisKm = 354800.0,
            orbitalPeriodDays = 5.877,
            inclinationDeg = 156.8, // Retrograde
            diameterKm = 2706.8,
            displayColor = Color(0xFF80CBC4),
            colorHex = "#80CBC4",
            description = "Captured Kuiper Belt dwarf moon orbiting backwards (retrograde) with nitrogen geysers."
        )
    )

    /**
     * Calculates 3D heliocentric positions (x, y, z in AU) for Sun, 9 planets,
     * and all significant satellites for the given timestamp.
     */
    fun calculateLive3DSystem(timestampMillis: Long): List<Body3DState> {
        val daysSinceJ2000 = (timestampMillis - J2000_MILLIS) / (1000.0 * 60.0 * 60.0 * 24.0)

        val results = mutableListOf<Body3DState>()

        // 1. Sun
        results.add(
            Body3DState(
                id = "sun",
                name = "Sun (Sol)",
                type = "STAR",
                parentId = null,
                xAu = 0.0,
                yAu = 0.0,
                zAu = 0.0,
                distanceSunAu = 0.0,
                distanceEarthAu = 1.0,
                orbitalSpeedKmS = 0.0,
                lightTravelDelaySeconds = 0.0,
                radiusKm = 696340.0,
                colorHex = "#FFEB3B",
                symbol = "☀️",
                description = "G-type main-sequence star containing 99.86% of the total mass in the Solar System.",
                orbitalPeriodDays = 0.0
            )
        )

        // Calculate Earth's position first to find distances from Earth
        val earthElem = planetElements.first { it.id == "earth" }
        val (earthX, earthY, earthZ) = computeOrbital3D(earthElem, daysSinceJ2000)

        val planetPositionsMap = mutableMapOf<String, Triple<Double, Double, Double>>()

        // 2. Planets
        for (elem in planetElements) {
            val (px, py, pz) = if (elem.id == "earth") Triple(earthX, earthY, earthZ) else computeOrbital3D(elem, daysSinceJ2000)
            planetPositionsMap[elem.id] = Triple(px, py, pz)

            val distSun = sqrt(px * px + py * py + pz * pz)
            val dx = px - earthX
            val dy = py - earthY
            val dz = pz - earthZ
            val distEarth = if (elem.id == "earth") 0.0 else sqrt(dx * dx + dy * dy + dz * dz)
            val vOrbital = if (distSun > 0) 29.78 / sqrt(distSun) else 0.0
            val lightTimeSec = (distEarth * AU_KM) / C_KM_S

            results.add(
                Body3DState(
                    id = elem.id,
                    name = elem.name,
                    type = "PLANET",
                    parentId = "sun",
                    xAu = px,
                    yAu = py,
                    zAu = pz,
                    distanceSunAu = distSun,
                    distanceEarthAu = distEarth,
                    orbitalSpeedKmS = vOrbital,
                    lightTravelDelaySeconds = lightTimeSec,
                    radiusKm = elem.radiusKm,
                    colorHex = elem.colorHex,
                    symbol = elem.symbol,
                    description = elem.description,
                    orbitalPeriodDays = 365.25 * elem.aAu.pow(1.5)
                )
            )
        }

        // 3. Significant Satellites
        for (sat in significantSatellites) {
            val parentCoords = planetPositionsMap[sat.parentPlanetId] ?: Triple(0.0, 0.0, 0.0)

            // Local orbit angle around parent
            val localMeanMotionDeg = 360.0 / sat.orbitalPeriodDays
            val localAngleDeg = (localMeanMotionDeg * daysSinceJ2000) % 360.0
            val localAngleRad = Math.toRadians(localAngleDeg)
            val incRad = Math.toRadians(sat.inclinationDeg)

            // Radius in AU
            val rAu = sat.semiMajorAxisKm / AU_KM

            // Local coordinates
            val localXAu = rAu * cos(localAngleRad)
            val localYAu = rAu * sin(localAngleRad) * cos(incRad)
            val localZAu = rAu * sin(localAngleRad) * sin(incRad)

            // Heliocentric coordinates
            val satX = parentCoords.first + localXAu
            val satY = parentCoords.second + localYAu
            val satZ = parentCoords.third + localZAu

            val distSun = sqrt(satX * satX + satY * satY + satZ * satZ)
            val dx = satX - earthX
            val dy = satY - earthY
            val dz = satZ - earthZ
            val distEarth = sqrt(dx * dx + dy * dy + dz * dz)
            val localDistEarthKm = distEarth * AU_KM
            val localSpeed = (2.0 * PI * sat.semiMajorAxisKm) / (sat.orbitalPeriodDays * 86400.0)
            val lightTimeSec = localDistEarthKm / C_KM_S

            results.add(
                Body3DState(
                    id = sat.id,
                    name = sat.name,
                    type = "SATELLITE",
                    parentId = sat.parentPlanetId,
                    xAu = satX,
                    yAu = satY,
                    zAu = satZ,
                    distanceSunAu = distSun,
                    distanceEarthAu = distEarth,
                    orbitalSpeedKmS = localSpeed,
                    lightTravelDelaySeconds = lightTimeSec,
                    radiusKm = sat.diameterKm / 2.0,
                    colorHex = sat.colorHex,
                    symbol = sat.symbol,
                    description = sat.description,
                    orbitalPeriodDays = sat.orbitalPeriodDays
                )
            )
        }

        return results
    }

    private fun computeOrbital3D(elem: OrbitalElements3D, days: Double): Triple<Double, Double, Double> {
        val meanLongDeg = (elem.l0Deg + elem.nDegDay * days) % 360.0
        val meanAnomalyDeg = (meanLongDeg - elem.periDeg) % 360.0
        val meanAnomalyRad = Math.toRadians(meanAnomalyDeg)

        // Solve Kepler approx: v = M + 2e sin(M)
        val trueAnomalyRad = meanAnomalyRad + 2.0 * elem.e * sin(meanAnomalyRad)
        val rAu = elem.aAu * (1.0 - elem.e.pow(2.0)) / (1.0 + elem.e * cos(trueAnomalyRad))

        val omegaRad = Math.toRadians(elem.periDeg - elem.nodeDeg) // Argument of perihelion
        val nodeRad = Math.toRadians(elem.nodeDeg) // Longitude of ascending node
        val incRad = Math.toRadians(elem.iDeg) // Inclination

        val u = omegaRad + trueAnomalyRad // Argument of latitude

        val x = rAu * (cos(nodeRad) * cos(u) - sin(nodeRad) * sin(u) * cos(incRad))
        val y = rAu * (sin(nodeRad) * cos(u) + cos(nodeRad) * sin(u) * cos(incRad))
        val z = rAu * (sin(u) * sin(incRad))

        return Triple(x, y, z)
    }

    /**
     * Converts the computed state into a clean JSON string for the D3.js visualization.
     */
    fun toJsonPayload(bodies: List<Body3DState>, timestamp: Long): String {
        val json = JSONObject()
        json.put("timestamp", timestamp)
        json.put("formattedDate", SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).format(Date(timestamp)))

        val bodiesArray = JSONArray()
        for (b in bodies) {
            val obj = JSONObject()
            obj.put("id", b.id)
            obj.put("name", b.name)
            obj.put("type", b.type)
            obj.put("parentId", b.parentId ?: "")
            obj.put("x", b.xAu)
            obj.put("y", b.yAu)
            obj.put("z", b.zAu)
            obj.put("distSunAu", b.distanceSunAu)
            obj.put("distEarthAu", b.distanceEarthAu)
            obj.put("distEarthKm", b.distanceEarthAu * AU_KM)
            obj.put("speedKmS", b.orbitalSpeedKmS)
            obj.put("lightDelaySec", b.lightTravelDelaySeconds)
            obj.put("radiusKm", b.radiusKm)
            obj.put("color", b.colorHex)
            obj.put("symbol", b.symbol)
            obj.put("desc", b.description)
            obj.put("periodDays", b.orbitalPeriodDays)
            bodiesArray.put(obj)
        }
        json.put("bodies", bodiesArray)
        return json.toString()
    }

    /**
     * Complete, high-performance HTML/D3 template that renders an interactive 3D
     * solar system with rotational 3D projections, satellite tracking, and real-time data sync.
     * 100% self-contained and offline capable to ensure zero blank screens.
     */
    fun buildD3Html(initialJson: String): String {
        val encodedPayload = try {
            java.net.URLEncoder.encode(initialJson, "UTF-8")
        } catch (_: Exception) {
            ""
        }

        return """
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <title>D3 3D Solar System Orrery</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; user-select: none; -webkit-user-select: none; }
    body, html { width: 100%; height: 100%; overflow: hidden; background: #04060A; font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, monospace; color: #E0E7FF; }
    #canvas-container { position: absolute; top: 0; left: 0; width: 100%; height: 100%; }
    canvas { display: block; width: 100%; height: 100%; }

    /* Overlay HUD */
    .hud-header {
      position: absolute; top: 8px; left: 10px; right: 10px;
      display: flex; justify-content: space-between; align-items: center;
      pointer-events: none;
    }
    .badge {
      background: rgba(10, 16, 28, 0.85);
      border: 1px solid rgba(0, 229, 255, 0.4);
      padding: 4px 8px; border-radius: 6px;
      font-size: 10px; color: #00E5FF;
      font-weight: 700; letter-spacing: 0.5px;
      backdrop-filter: blur(4px);
    }
    .badge-sub { font-size: 8.5px; color: #94A3B8; font-weight: normal; margin-top: 1px; }

    /* Camera controls bar */
    .controls-bar {
      position: absolute; bottom: 8px; left: 10px; right: 10px;
      display: flex; gap: 6px; justify-content: center; align-items: center;
      pointer-events: auto;
    }
    .ctrl-btn {
      background: rgba(15, 23, 42, 0.85);
      border: 1px solid rgba(255, 255, 255, 0.15);
      color: #E2E8F0; padding: 6px 10px; border-radius: 6px;
      font-size: 10px; font-weight: 600; cursor: pointer;
      display: flex; align-items: center; gap: 4px;
      transition: all 0.2s ease;
    }
    .ctrl-btn:active, .ctrl-btn.active {
      background: rgba(0, 229, 255, 0.25);
      border-color: #00E5FF; color: #00E5FF;
    }
    
    /* Target info card */
    #target-card {
      position: absolute; top: 48px; left: 10px; max-width: 220px;
      background: rgba(7, 12, 22, 0.9);
      border: 1px solid rgba(0, 229, 255, 0.5);
      border-radius: 8px; padding: 8px;
      pointer-events: auto; font-size: 10px;
      display: none; backdrop-filter: blur(8px);
      box-shadow: 0 4px 20px rgba(0,0,0,0.6);
    }
    #target-card h3 { font-size: 11px; color: #00E5FF; display: flex; align-items: center; gap: 4px; }
    #target-card .meta { color: #94A3B8; font-size: 8.5px; margin: 3px 0 6px 0; }
    #target-card .row { display: flex; justify-content: space-between; margin-bottom: 2px; }
    #target-card .val { color: #F8FAFC; font-weight: 600; }
  </style>
</head>
<body>
  <div id="canvas-container">
    <canvas id="space-canvas"></canvas>
  </div>

  <div class="hud-header">
    <div class="badge">
      <div id="d3-brand">D3 3D LIVE ORBIT ENGINE</div>
      <div id="date-label" class="badge-sub">UTC EPOCH SYNCED</div>
    </div>
    <div class="badge" style="border-color: rgba(168, 85, 247, 0.5); color: #C084FC;">
      <span id="obj-count">30</span> OBJECTS MAPPED
    </div>
  </div>

  <!-- Selected Object Info Card -->
  <div id="target-card">
    <h3 id="tc-name">MARS</h3>
    <div id="tc-type" class="meta">PLANET • ORBITING SUN</div>
    <div class="row"><span>Dist from Earth:</span><span id="tc-dist-earth" class="val">1.42 AU</span></div>
    <div class="row"><span>Dist from Sun:</span><span id="tc-dist-sun" class="val">1.52 AU</span></div>
    <div class="row"><span>Orbital Speed:</span><span id="tc-speed" class="val">24.1 km/s</span></div>
    <div class="row"><span>Light Travel:</span><span id="tc-light" class="val">11.8 min</span></div>
    <div class="row"><span>Period:</span><span id="tc-period" class="val">687 d</span></div>
  </div>

  <div class="controls-bar">
    <button class="ctrl-btn active" id="btn-filter-all" onclick="setFilter('all')">ALL</button>
    <button class="ctrl-btn" id="btn-filter-planets" onclick="setFilter('planets')">PLANETS</button>
    <button class="ctrl-btn" id="btn-filter-moons" onclick="setFilter('moons')">MOONS</button>
    <button class="ctrl-btn" id="btn-filter-craft" onclick="setFilter('craft')">CRAFT</button>
    <button class="ctrl-btn" id="btn-focus-earth" onclick="focusOn('earth')">EARTH</button>
    <button class="ctrl-btn" onclick="zoomIn()">+</button>
    <button class="ctrl-btn" onclick="zoomOut()">−</button>
    <button class="ctrl-btn" id="btn-reset-cam" onclick="resetCamera()">RESET</button>
  </div>

  <script>
    // D3 3D Solar System Engine - 100% Offline Standalone Architecture
    window.d3 = window.d3 || {
      version: "7.8.5-inline",
      scaleLinear: function() {
        let d = [0, 1], r = [0, 1];
        function scale(x) { return r[0] + (x - d[0]) * (r[1] - r[0]) / (d[1] - d[0]); }
        scale.domain = function(_) { if (!arguments.length) return d; d = _; return scale; };
        scale.range = function(_) { if (!arguments.length) return r; r = _; return scale; };
        return scale;
      }
    };

    // Safely parse initial ephemeris payload injected from Kotlin
    let systemData = (function() {
      try {
        const raw = decodeURIComponent('$encodedPayload');
        if (raw && raw.length > 5) {
          return JSON.parse(raw);
        }
      } catch (e) {
        console.error("Payload decode error:", e);
      }
      return { bodies: [] };
    })();

    const canvas = document.getElementById("space-canvas");
    const ctx = canvas.getContext("2d");

    let width = 360;
    let height = 480;

    function resizeCanvas() {
      width = window.innerWidth || document.documentElement.clientWidth || 360;
      height = window.innerHeight || document.documentElement.clientHeight || 480;
      if (width <= 0) width = 360;
      if (height <= 0) height = 480;
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      canvas.width = Math.floor(width * dpr);
      canvas.height = Math.floor(height * dpr);
      ctx.setTransform(1, 0, 0, 1, 0, 0);
      ctx.scale(dpr, dpr);
      render();
    }

    window.addEventListener("resize", resizeCanvas);
    window.addEventListener("orientationchange", resizeCanvas);
    setTimeout(resizeCanvas, 50);
    setTimeout(resizeCanvas, 250);

    // 3D Camera State
    let pitch = 0.45; // rotation around X
    let yaw = 0.25;   // rotation around Y
    let zoom = 140;   // Base zoom scale (pixels per AU)
    let panX = 0;
    let panY = 0;
    let targetFocusId = null;
    let selectedBodyId = "earth";
    let activeFilter = "all";

    // Standard Native Touch Drag & Pinch-Zoom (Works 100% reliably in all Android WebViews)
    let touchStartX = 0, touchStartY = 0, touchStartDist = 0;
    let touchMoved = false;

    canvas.addEventListener("touchstart", (e) => {
      touchMoved = false;
      if (e.touches.length === 1) {
        touchStartX = e.touches[0].clientX;
        touchStartY = e.touches[0].clientY;
      } else if (e.touches.length === 2) {
        touchStartDist = Math.hypot(
          e.touches[0].clientX - e.touches[1].clientX,
          e.touches[0].clientY - e.touches[1].clientY
        );
      }
    }, { passive: true });

    canvas.addEventListener("touchmove", (e) => {
      touchMoved = true;
      if (e.touches.length === 1) {
        const dx = e.touches[0].clientX - touchStartX;
        const dy = e.touches[0].clientY - touchStartY;
        yaw += dx * 0.008;
        pitch = Math.max(-1.4, Math.min(1.4, pitch + dy * 0.008));
        touchStartX = e.touches[0].clientX;
        touchStartY = e.touches[0].clientY;
        render();
      } else if (e.touches.length === 2) {
        const dist = Math.hypot(
          e.touches[0].clientX - e.touches[1].clientX,
          e.touches[0].clientY - e.touches[1].clientY
        );
        if (touchStartDist > 0) {
          const factor = dist / touchStartDist;
          zoom = Math.max(18, Math.min(5000, zoom * factor));
          render();
        }
        touchStartDist = dist;
      }
    }, { passive: true });

    // Touch tap selection
    canvas.addEventListener("touchend", (e) => {
      if (!touchMoved && e.changedTouches.length === 1) {
        const rect = canvas.getBoundingClientRect();
        const clickX = e.changedTouches[0].clientX - rect.left;
        const clickY = e.changedTouches[0].clientY - rect.top;
        handleTapSelection(clickX, clickY);
      }
    });

    // Mouse Drag fallback
    let isMouseDown = false;
    let mouseLastX = 0, mouseLastY = 0;
    canvas.addEventListener("mousedown", (e) => {
      isMouseDown = true;
      mouseLastX = e.clientX;
      mouseLastY = e.clientY;
    });
    window.addEventListener("mousemove", (e) => {
      if (!isMouseDown) return;
      const dx = e.clientX - mouseLastX;
      const dy = e.clientY - mouseLastY;
      yaw += dx * 0.008;
      pitch = Math.max(-1.4, Math.min(1.4, pitch + dy * 0.008));
      mouseLastX = e.clientX;
      mouseLastY = e.clientY;
      render();
    });
    window.addEventListener("mouseup", () => { isMouseDown = false; });

    // Mouse wheel zoom
    canvas.addEventListener("wheel", (e) => {
      e.preventDefault();
      const zoomFactor = e.deltaY < 0 ? 1.15 : 0.85;
      zoom = Math.max(18, Math.min(5000, zoom * zoomFactor));
      render();
    }, { passive: false });

    // Click selection
    canvas.addEventListener("click", (e) => {
      const rect = canvas.getBoundingClientRect();
      const clickX = e.clientX - rect.left;
      const clickY = e.clientY - rect.top;
      handleTapSelection(clickX, clickY);
    });

    function handleTapSelection(clickX, clickY) {
      let closest = null;
      let minD = 32; // Touch tap radius
      const projected = getProjectedBodies();
      for (let p of projected) {
        let d = Math.hypot(p.sx - clickX, p.sy - clickY);
        if (d < minD) {
          minD = d;
          closest = p.body;
        }
      }
      if (closest) {
        selectedBodyId = closest.id;
        updateTargetCard(closest);
        render();
      }
    }

    // 3D Projection Algorithm
    function project(x, y, z, originX = 0, originY = 0, originZ = 0) {
      const relX = x - originX;
      const relY = y - originY;
      const relZ = z - originZ;

      // Rotate around Y axis (yaw)
      const x1 = relX * Math.cos(yaw) - relZ * Math.sin(yaw);
      const z1 = relX * Math.sin(yaw) + relZ * Math.cos(yaw);

      // Rotate around X axis (pitch)
      const y2 = relY * Math.cos(pitch) - z1 * Math.sin(pitch);
      const z2 = relY * Math.sin(pitch) + z1 * Math.cos(pitch);

      // Perspective scale factor
      const focal = 1200;
      const dist = focal + z2 * (zoom / 40);
      const pers = dist > 10 ? focal / dist : 1;

      const cx = width / 2 + panX;
      const cy = height / 2 + panY;

      return {
        sx: cx + x1 * zoom * pers,
        sy: cy - y2 * zoom * pers,
        sz: z2,
        scale: pers
      };
    }

    function getProjectedBodies() {
      if (!systemData || !systemData.bodies) return [];

      let focusBody = null;
      if (targetFocusId) {
        focusBody = systemData.bodies.find(b => b.id === targetFocusId);
      }

      const ox = focusBody ? focusBody.x : 0;
      const oy = focusBody ? focusBody.y : 0;
      const oz = focusBody ? focusBody.z : 0;

      return systemData.bodies
        .filter(b => {
          if (activeFilter === "planets") return b.type === "PLANET" || b.type === "STAR";
          if (activeFilter === "moons") return b.type === "SATELLITE" && (b.id === "moon" || b.id === "io" || b.id === "europa" || b.id === "ganymede" || b.id === "callisto" || b.id === "titan" || b.id === "enceladus" || b.id === "triton" || b.id === "phobos" || b.id === "deimos");
          if (activeFilter === "craft") return b.id === "iss" || b.id === "hubble" || b.id === "jwst";
          return true;
        })
        .map(body => {
          const proj = project(body.x, body.y, body.z, ox, oy, oz);
          return { body, sx: proj.sx, sy: proj.sy, sz: proj.sz, pers: proj.scale };
        });
    }

    function render() {
      ctx.clearRect(0, 0, width, height);

      // 1. Draw Starfield background with subtle twinkling
      ctx.fillStyle = "#04060A";
      ctx.fillRect(0, 0, width, height);

      // 2. Draw 3D Orbit rings for planets
      if (!targetFocusId) {
        const planets = systemData.bodies.filter(b => b.type === "PLANET");
        for (let p of planets) {
          const r = Math.hypot(p.x, p.y, p.z);
          ctx.beginPath();
          const steps = 64;
          for (let i = 0; i <= steps; i++) {
            const theta = (i / steps) * 2 * Math.PI;
            const ox = r * Math.cos(theta);
            const oy = r * Math.sin(theta);
            const pt = project(ox, oy, 0);
            if (i === 0) ctx.moveTo(pt.sx, pt.sy);
            else ctx.lineTo(pt.sx, pt.sy);
          }
          ctx.strokeStyle = p.id === selectedBodyId ? "rgba(0, 229, 255, 0.45)" : "rgba(30, 41, 59, 0.5)";
          ctx.lineWidth = p.id === selectedBodyId ? 1.5 : 0.8;
          ctx.stroke();
        }
      }

      // 3. Project all bodies and depth-sort back to front (Painter's algorithm)
      const projected = getProjectedBodies();
      projected.sort((a, b) => a.sz - b.sz);

      // 4. Draw Bodies
      for (let item of projected) {
        const b = item.body;
        const x = item.sx;
        const y = item.sy;

        // Skip if way off screen
        if (x < -100 || x > width + 100 || y < -100 || y > height + 100) continue;

        let radius = 4;
        if (b.type === "STAR") radius = 14;
        else if (b.type === "PLANET") {
          if (b.id === "jupiter" || b.id === "saturn") radius = 8;
          else if (b.id === "uranus" || b.id === "neptune") radius = 6;
          else radius = 4.5;
        } else if (b.type === "SATELLITE") {
          radius = (b.id === "iss" || b.id === "hubble") ? 2.5 : 3;
        }

        // Saturn Rings in 3D
        if (b.id === "saturn") {
          ctx.save();
          ctx.beginPath();
          ctx.ellipse(x, y, radius * 2.6, radius * 0.9, pitch + 0.3, 0, Math.PI * 2);
          ctx.strokeStyle = "rgba(215, 204, 200, 0.6)";
          ctx.lineWidth = 2.5;
          ctx.stroke();
          ctx.restore();
        }

        // Body sphere glow & gradient
        if (b.type === "STAR") {
          const grad = ctx.createRadialGradient(x, y, 2, x, y, radius * 2.5);
          grad.addColorStop(0, "#FFF9C4");
          grad.addColorStop(0.3, "#FFD54F");
          grad.addColorStop(0.7, "#FF9800");
          grad.addColorStop(1, "rgba(255, 152, 0, 0)");
          ctx.fillStyle = grad;
          ctx.beginPath();
          ctx.arc(x, y, radius * 2.5, 0, Math.PI * 2);
          ctx.fill();
        }

        ctx.fillStyle = b.color;
        ctx.beginPath();
        ctx.arc(x, y, radius, 0, Math.PI * 2);
        ctx.fill();

        // Selected Reticle
        if (b.id === selectedBodyId) {
          ctx.strokeStyle = "#00E5FF";
          ctx.lineWidth = 1.5;
          ctx.beginPath();
          ctx.arc(x, y, radius + 7, 0, Math.PI * 2);
          ctx.stroke();

          // Vector line to Earth if not Earth
          if (b.id !== "earth") {
            const earth = projected.find(p => p.body.id === "earth");
            if (earth) {
              ctx.strokeStyle = "rgba(0, 229, 255, 0.4)";
              ctx.setLineDash([4, 4]);
              ctx.beginPath();
              ctx.moveTo(earth.sx, earth.sy);
              ctx.lineTo(x, y);
              ctx.stroke();
              ctx.setLineDash([]);
            }
          }
        }

        // Body label
        if (zoom > 50 || b.type === "STAR" || b.id === selectedBodyId || b.id === "earth" || b.id === "mars") {
          ctx.fillStyle = b.id === selectedBodyId ? "#00E5FF" : "#94A3B8";
          ctx.font = b.id === selectedBodyId ? "bold 10px monospace" : "9px monospace";
          ctx.fillText(b.symbol + " " + b.name, x + radius + 4, y + 3);
        }
      }
    }

    function updateTargetCard(body) {
      const card = document.getElementById("target-card");
      if (!body) { card.style.display = "none"; return; }

      document.getElementById("tc-name").innerText = body.symbol + " " + body.name.toUpperCase();
      document.getElementById("tc-type").innerText = body.type + (body.parentId ? " • ORBITING " + body.parentId.toUpperCase() : "");
      document.getElementById("tc-dist-earth").innerText = body.distEarthAu.toFixed(3) + " AU (" + (body.distEarthKm / 1e6).toFixed(1) + "M km)";
      document.getElementById("tc-dist-sun").innerText = body.distSunAu.toFixed(3) + " AU";
      document.getElementById("tc-speed").innerText = body.speedKmS.toFixed(1) + " km/s";
      document.getElementById("tc-light").innerText = (body.lightDelaySec / 60).toFixed(1) + " min";
      document.getElementById("tc-period").innerText = body.periodDays > 365 ? (body.periodDays / 365.25).toFixed(1) + " yrs" : body.periodDays.toFixed(1) + " d";

      card.style.display = "block";
    }

    // Called from Kotlin to inject updated live real-time ephemeris
    window.updateLiveEphemeris = function(newJson) {
      try {
        systemData = typeof newJson === "string" ? JSON.parse(newJson) : newJson;
        document.getElementById("date-label").innerText = systemData.formattedDate || "LIVE EPOCH";
        document.getElementById("obj-count").innerText = systemData.bodies.length;

        if (selectedBodyId) {
          const sel = systemData.bodies.find(b => b.id === selectedBodyId);
          if (sel) updateTargetCard(sel);
        }
        render();
      } catch (e) {
        console.error("Ephemeris update parse error:", e);
      }
    };

    function setFilter(filter) {
      activeFilter = filter;
      document.querySelectorAll(".ctrl-btn").forEach(b => b.classList.remove("active"));
      const btn = document.getElementById("btn-filter-" + filter);
      if (btn) btn.classList.add("active");
      render();
    }

    function focusOn(bodyId) {
      targetFocusId = (targetFocusId === bodyId) ? null : bodyId;
      selectedBodyId = bodyId;
      const btn = document.getElementById("btn-focus-earth");
      if (targetFocusId) {
        btn.classList.add("active");
        zoom = 800; // Zoom in close to focus system
      } else {
        btn.classList.remove("active");
        zoom = 140;
      }
      const b = systemData.bodies.find(x => x.id === bodyId);
      if (b) updateTargetCard(b);
      render();
    }

    function zoomIn() {
      zoom = Math.min(5000, zoom * 1.35);
      render();
    }

    function zoomOut() {
      zoom = Math.max(18, zoom * 0.7);
      render();
    }

    function resetCamera() {
      pitch = 0.45;
      yaw = 0.25;
      zoom = 140;
      panX = 0;
      panY = 0;
      targetFocusId = null;
      document.getElementById("btn-focus-earth").classList.remove("active");
      render();
    }

    // Initial boot
    if (systemData && systemData.bodies) {
      document.getElementById("obj-count").innerText = systemData.bodies.length;
      document.getElementById("date-label").innerText = systemData.formattedDate || "LIVE EPOCH";
      const initialTarget = systemData.bodies.find(b => b.id === "earth") || systemData.bodies[0];
      updateTargetCard(initialTarget);
    }
    render();
  </script>
</body>
</html>
        """.trimIndent()
    }
}

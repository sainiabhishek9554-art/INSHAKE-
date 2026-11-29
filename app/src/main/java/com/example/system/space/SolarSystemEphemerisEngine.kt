package com.example.system.space

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class BodyType {
    STAR,
    TERRESTRIAL_PLANET,
    GAS_GIANT,
    ICE_GIANT,
    DWARF_PLANET
}

data class AtmosphericGas(
    val gasName: String,
    val percentage: Float
)

data class SolarSystemBody(
    val id: String,
    val name: String,
    val symbol: String,
    val type: BodyType,
    val semiMajorAxisAu: Double,
    val eccentricity: Double,
    val orbitalPeriodDays: Double,
    val diameterKm: Double,
    val massEarths: Double,
    val gravityG: Double,
    val rotationPeriodHours: Double,
    val moonsCount: Int,
    val minTempC: Double,
    val maxTempC: Double,
    val atmosphere: List<AtmosphericGas>,
    val activeMissions: List<String>,
    val funFact: String,
    val displayColor: Color,
    val baseMagnitude: Double, // Approx apparent visual magnitude at 1 AU
    val j2000LongitudeDeg: Double, // Mean longitude at J2000 epoch
    val meanDailyMotionDeg: Double // Mean daily motion n in deg/day
)

data class LivePlanetaryPosition(
    val body: SolarSystemBody,
    val heliocentricLongitudeDeg: Double,
    val heliocentricDistanceAu: Double,
    val heliocentricXAu: Double,
    val heliocentricYAu: Double,
    val distanceFromEarthAu: Double,
    val lightTravelTimeMinutes: Double,
    val orbitalVelocityKmS: Double,
    val elongationFromSunDeg: Double, // As seen from Earth
    val skyVisibilityStatus: String, // "Evening Star (West after sunset)", "Morning Star (East before sunrise)", "Midnight Transit / Opposition", etc.
    val apparentMagnitude: Double,
    val constellation: String
)

object SolarSystemEphemerisEngine {
    // J2000.0 epoch: 2000-01-01 12:00:00 UTC (Julian Date 2451545.0)
    private const val J2000_MILLIS = 946728000000L

    val bodies = listOf(
        SolarSystemBody(
            id = "mercury",
            name = "Mercury",
            symbol = "☿",
            type = BodyType.TERRESTRIAL_PLANET,
            semiMajorAxisAu = 0.387098,
            eccentricity = 0.20563,
            orbitalPeriodDays = 87.969,
            diameterKm = 4879.4,
            massEarths = 0.0553,
            gravityG = 0.38,
            rotationPeriodHours = 1407.6, // 58.6 Earth days
            moonsCount = 0,
            minTempC = -180.0,
            maxTempC = 430.0,
            atmosphere = listOf(
                AtmosphericGas("Oxygen (Trace exosphere)", 42f),
                AtmosphericGas("Sodium", 29f),
                AtmosphericGas("Hydrogen", 22f),
                AtmosphericGas("Helium", 6f)
            ),
            activeMissions = listOf("BepiColombo (ESA/JAXA, arriving late 2026)", "MESSENGER (NASA Legacy)"),
            funFact = "Mercury has no substantial atmosphere, causing wild temperature swings from 430°C in sunlight to -180°C in shadow.",
            displayColor = Color(0xFFB0BEC5),
            baseMagnitude = -0.4,
            j2000LongitudeDeg = 252.25,
            meanDailyMotionDeg = 4.092334
        ),
        SolarSystemBody(
            id = "venus",
            name = "Venus",
            symbol = "♀",
            type = BodyType.TERRESTRIAL_PLANET,
            semiMajorAxisAu = 0.723332,
            eccentricity = 0.00677,
            orbitalPeriodDays = 224.701,
            diameterKm = 12103.6,
            massEarths = 0.815,
            gravityG = 0.904,
            rotationPeriodHours = -5832.5, // Retrograde rotation (243 Earth days)
            moonsCount = 0,
            minTempC = 462.0,
            maxTempC = 475.0,
            atmosphere = listOf(
                AtmosphericGas("Carbon Dioxide", 96.5f),
                AtmosphericGas("Nitrogen", 3.5f),
                AtmosphericGas("Sulfuric Acid clouds", 0.015f)
            ),
            activeMissions = listOf("Akatsuki (JAXA)", "VERITAS & DAVINCI (NASA upcoming)", "EnVision (ESA)"),
            funFact = "A runaway greenhouse effect makes Venus the hottest planet in the Solar System, hotter even than Mercury!",
            displayColor = Color(0xFFFFD54F),
            baseMagnitude = -4.4,
            j2000LongitudeDeg = 181.98,
            meanDailyMotionDeg = 1.602130
        ),
        SolarSystemBody(
            id = "earth",
            name = "Earth",
            symbol = "♁",
            type = BodyType.TERRESTRIAL_PLANET,
            semiMajorAxisAu = 1.000000,
            eccentricity = 0.01671,
            orbitalPeriodDays = 365.256,
            diameterKm = 12742.0,
            massEarths = 1.0,
            gravityG = 1.0,
            rotationPeriodHours = 23.934,
            moonsCount = 1,
            minTempC = -89.2,
            maxTempC = 56.7,
            atmosphere = listOf(
                AtmosphericGas("Nitrogen", 78.08f),
                AtmosphericGas("Oxygen", 20.95f),
                AtmosphericGas("Argon", 0.93f),
                AtmosphericGas("Carbon Dioxide", 0.04f)
            ),
            activeMissions = listOf("ISS", "Terra / Aqua / Landsat", "DSCOVR (L1)", "Sentinel Fleet"),
            funFact = "The only known planet harboring abundant liquid water, active plate tectonics, and a vibrant biosphere.",
            displayColor = Color(0xFF4FC3F7),
            baseMagnitude = 0.0,
            j2000LongitudeDeg = 100.46,
            meanDailyMotionDeg = 0.985647
        ),
        SolarSystemBody(
            id = "mars",
            name = "Mars",
            symbol = "♂",
            type = BodyType.TERRESTRIAL_PLANET,
            semiMajorAxisAu = 1.523679,
            eccentricity = 0.09340,
            orbitalPeriodDays = 686.980,
            diameterKm = 6779.0,
            massEarths = 0.107,
            gravityG = 0.379,
            rotationPeriodHours = 24.623,
            moonsCount = 2, // Phobos & Deimos
            minTempC = -140.0,
            maxTempC = 20.0,
            atmosphere = listOf(
                AtmosphericGas("Carbon Dioxide", 95.32f),
                AtmosphericGas("Nitrogen", 2.6f),
                AtmosphericGas("Argon", 1.9f),
                AtmosphericGas("Oxygen", 0.13f)
            ),
            activeMissions = listOf("Perseverance (NASA)", "Curiosity (NASA)", "Mars Reconnaissance Orbiter", "Hope (UAE)", "Tianwen-1 (CNSA)", "ExoMars (ESA)"),
            funFact = "Mars hosts Olympus Mons, the largest volcano in the Solar System, towering nearly 22 km (3x Mount Everest)!",
            displayColor = Color(0xFFFF7043),
            baseMagnitude = -1.5,
            j2000LongitudeDeg = 355.45,
            meanDailyMotionDeg = 0.524033
        ),
        SolarSystemBody(
            id = "jupiter",
            name = "Jupiter",
            symbol = "♃",
            type = BodyType.GAS_GIANT,
            semiMajorAxisAu = 5.204267,
            eccentricity = 0.04849,
            orbitalPeriodDays = 4332.59,
            diameterKm = 139820.0,
            massEarths = 317.8,
            gravityG = 2.528,
            rotationPeriodHours = 9.925,
            moonsCount = 95, // Including Galilean: Io, Europa, Ganymede, Callisto
            minTempC = -145.0,
            maxTempC = -110.0,
            atmosphere = listOf(
                AtmosphericGas("Hydrogen", 89.8f),
                AtmosphericGas("Helium", 10.2f),
                AtmosphericGas("Methane & Ammonia", 0.3f)
            ),
            activeMissions = listOf("Juno (NASA active in polar orbit)", "JUICE (ESA en route)", "Europa Clipper (NASA en route)"),
            funFact = "Jupiter has the shortest day of all planets (less than 10 hours) and contains more mass than all other planets combined!",
            displayColor = Color(0xFFFFB74D),
            baseMagnitude = -2.7,
            j2000LongitudeDeg = 34.40,
            meanDailyMotionDeg = 0.083085
        ),
        SolarSystemBody(
            id = "saturn",
            name = "Saturn",
            symbol = "♄",
            type = BodyType.GAS_GIANT,
            semiMajorAxisAu = 9.582017,
            eccentricity = 0.05555,
            orbitalPeriodDays = 10759.22,
            diameterKm = 116460.0,
            massEarths = 95.2,
            gravityG = 1.065,
            rotationPeriodHours = 10.656,
            moonsCount = 146, // Titan, Enceladus, etc.
            minTempC = -178.0,
            maxTempC = -139.0,
            atmosphere = listOf(
                AtmosphericGas("Hydrogen", 96.3f),
                AtmosphericGas("Helium", 3.25f),
                AtmosphericGas("Methane", 0.45f)
            ),
            activeMissions = listOf("Cassini-Huygens (NASA/ESA historic)", "Dragonfly (NASA rotorcraft to Titan, launching 2028)"),
            funFact = "Saturn's density is lower than liquid water (0.687 g/cm³); if you had a gigantic bathtub, Saturn would float!",
            displayColor = Color(0xFFFFE082),
            baseMagnitude = +0.5,
            j2000LongitudeDeg = 49.94,
            meanDailyMotionDeg = 0.033444
        ),
        SolarSystemBody(
            id = "uranus",
            name = "Uranus",
            symbol = "♅",
            type = BodyType.ICE_GIANT,
            semiMajorAxisAu = 19.201257,
            eccentricity = 0.04732,
            orbitalPeriodDays = 30685.4,
            diameterKm = 50724.0,
            massEarths = 14.5,
            gravityG = 0.886,
            rotationPeriodHours = -17.24, // Retrograde sideways tilt (98° tilt)
            moonsCount = 28, // Miranda, Ariel, Umbriel, Titania, Oberon
            minTempC = -224.0,
            maxTempC = -197.0,
            atmosphere = listOf(
                AtmosphericGas("Hydrogen", 83f),
                AtmosphericGas("Helium", 15f),
                AtmosphericGas("Methane", 2.3f)
            ),
            activeMissions = listOf("Voyager 2 (1986 flyby)", "Uranus Orbiter & Probe (Decadal Survey priority)"),
            funFact = "Uranus rotates almost entirely on its side with an axial tilt of 97.77°, rolling around the Sun like a cosmic bowling ball!",
            displayColor = Color(0xFF80DEEA),
            baseMagnitude = +5.7,
            j2000LongitudeDeg = 313.23,
            meanDailyMotionDeg = 0.011726
        ),
        SolarSystemBody(
            id = "neptune",
            name = "Neptune",
            symbol = "♆",
            type = BodyType.ICE_GIANT,
            semiMajorAxisAu = 30.051147,
            eccentricity = 0.00860,
            orbitalPeriodDays = 60189.0,
            diameterKm = 49244.0,
            massEarths = 17.1,
            gravityG = 1.137,
            rotationPeriodHours = 16.11,
            moonsCount = 16, // Triton (retrograde cryovolcanic moon)
            minTempC = -218.0,
            maxTempC = -201.0,
            atmosphere = listOf(
                AtmosphericGas("Hydrogen", 80f),
                AtmosphericGas("Helium", 19f),
                AtmosphericGas("Methane", 1.5f)
            ),
            activeMissions = listOf("Voyager 2 (1989 flyby)", "Hubble / JWST Outer Planet Atmospheres Legacy"),
            funFact = "Neptune experiences the most violent winds in the Solar System, supersonic gusts reaching up to 2,100 km/h!",
            displayColor = Color(0xFF3F51B5),
            baseMagnitude = +7.8,
            j2000LongitudeDeg = 304.88,
            meanDailyMotionDeg = 0.005981
        ),
        SolarSystemBody(
            id = "pluto",
            name = "Pluto",
            symbol = "♇",
            type = BodyType.DWARF_PLANET,
            semiMajorAxisAu = 39.482,
            eccentricity = 0.2488,
            orbitalPeriodDays = 90560.0,
            diameterKm = 2376.6,
            massEarths = 0.0022,
            gravityG = 0.063,
            rotationPeriodHours = -153.3, // 6.39 Earth days
            moonsCount = 5, // Charon, Nix, Hydra, Kerberos, Styx
            minTempC = -240.0,
            maxTempC = -218.0,
            atmosphere = listOf(
                AtmosphericGas("Nitrogen", 99f),
                AtmosphericGas("Methane", 0.5f),
                AtmosphericGas("Carbon Monoxide", 0.1f)
            ),
            activeMissions = listOf("New Horizons (NASA 2015 historic flyby)"),
            funFact = "Pluto's heart-shaped nitrogen glacier (Sputnik Planitia) churns through thermal convection, continually refreshing its frozen surface!",
            displayColor = Color(0xFFD7CCC8),
            baseMagnitude = +14.0,
            j2000LongitudeDeg = 238.93,
            meanDailyMotionDeg = 0.003960
        )
    )

    /**
     * Calculates the live heliocentric coordinates and Earth-relative telemetry
     * for all planets for a given timestamp (in epoch milliseconds).
     */
    fun calculateEphemeris(targetTimestampMillis: Long): List<LivePlanetaryPosition> {
        val daysSinceJ2000 = (targetTimestampMillis - J2000_MILLIS) / (1000.0 * 60.0 * 60.0 * 24.0)

        // First calculate Earth's coordinates to compute relative vectors
        val earthBody = bodies.first { it.id == "earth" }
        val earthMeanLong = (earthBody.j2000LongitudeDeg + earthBody.meanDailyMotionDeg * daysSinceJ2000) % 360.0
        val earthMeanAnomalyRad = Math.toRadians(earthMeanLong - 102.94) // Longitude of perihelion ~102.9°
        val earthTrueLongRad = Math.toRadians(earthMeanLong) + 2.0 * earthBody.eccentricity * sin(earthMeanAnomalyRad)
        val earthDistAu = earthBody.semiMajorAxisAu * (1.0 - earthBody.eccentricity.pow(2.0)) /
                (1.0 + earthBody.eccentricity * cos(earthTrueLongRad - Math.toRadians(102.94)))
        val earthX = earthDistAu * cos(earthTrueLongRad)
        val earthY = earthDistAu * sin(earthTrueLongRad)

        return bodies.map { body ->
            // Mean longitude
            val meanLongDeg = (body.j2000LongitudeDeg + body.meanDailyMotionDeg * daysSinceJ2000) % 360.0
            val normalizedLongDeg = if (meanLongDeg < 0) meanLongDeg + 360.0 else meanLongDeg

            // Approximate Equation of the Center
            val meanAnomalyRad = Math.toRadians(normalizedLongDeg)
            val trueLongRad = Math.toRadians(normalizedLongDeg) + 2.0 * body.eccentricity * sin(meanAnomalyRad)
            val trueLongDeg = (Math.toDegrees(trueLongRad) % 360.0).let { if (it < 0) it + 360.0 else it }

            // Heliocentric distance
            val rAu = body.semiMajorAxisAu * (1.0 - body.eccentricity.pow(2.0)) /
                    (1.0 + body.eccentricity * cos(trueLongRad))

            val xAu = rAu * cos(trueLongRad)
            val yAu = rAu * sin(trueLongRad)

            // Vector from Earth to Planet
            val dx = xAu - earthX
            val dy = yAu - earthY
            val distFromEarthAu = if (body.id == "earth") 0.0 else sqrt(dx * dx + dy * dy)
            val lightTravelMins = (distFromEarthAu * 149597870.7) / (299792.458 * 60.0)

            // Orbital velocity in km/s: v = sqrt(GM_sun * (2/r - 1/a))
            // Approx: v = 29.78 / sqrt(rAu)
            val orbitalSpeedKmS = if (rAu > 0) 29.78 / sqrt(rAu) else 0.0

            // Elongation from Sun as seen from Earth
            // Angle between Sun vector (-earthX, -earthY) and Planet vector (dx, dy)
            val sunAngle = atan2(-earthY, -earthX)
            val planetAngle = atan2(dy, dx)
            var elongationRad = planetAngle - sunAngle
            while (elongationRad > PI) elongationRad -= 2 * PI
            while (elongationRad < -PI) elongationRad += 2 * PI
            val elongationDeg = Math.toDegrees(elongationRad)

            // Sky visibility determination
            val visibilityStatus = when {
                body.id == "earth" -> "Home Observatory Base"
                distFromEarthAu < 0.1 -> "Inferior Conjunction / Solar Glare"
                elongationDeg in 15.0..135.0 -> "🌆 Evening Sky (Visible in West after sunset)"
                elongationDeg in -135.0..-15.0 -> "🌅 Morning Sky (Visible in East before dawn)"
                elongationDeg in 135.0..180.0 || elongationDeg in -180.0..-135.0 -> "🌌 Midnight Opposition (All-Night Visibility)"
                else -> "☀️ Behind / Near Sun (Conjunction Glare)"
            }

            // Approximate visual magnitude
            val phaseFactor = if (body.semiMajorAxisAu > 1.0) 1.0 else (1.0 + cos(elongationRad)) / 2.0
            val appMag = if (body.id == "earth") 0.0 else {
                body.baseMagnitude + 5.0 * kotlin.math.log10((rAu * distFromEarthAu).coerceAtLeast(0.01))
            }

            val constellation = getZodiacConstellation(trueLongDeg)

            LivePlanetaryPosition(
                body = body,
                heliocentricLongitudeDeg = trueLongDeg,
                heliocentricDistanceAu = rAu,
                heliocentricXAu = xAu,
                heliocentricYAu = yAu,
                distanceFromEarthAu = distFromEarthAu,
                lightTravelTimeMinutes = lightTravelMins,
                orbitalVelocityKmS = orbitalSpeedKmS,
                elongationFromSunDeg = elongationDeg,
                skyVisibilityStatus = visibilityStatus,
                apparentMagnitude = appMag,
                constellation = constellation
            )
        }
    }

    private fun getZodiacConstellation(eclipticLongDeg: Double): String {
        val constellations = listOf(
            "Pisces" to 30.0,
            "Aries" to 60.0,
            "Taurus" to 90.0,
            "Gemini" to 120.0,
            "Cancer" to 150.0,
            "Leo" to 180.0,
            "Virgo" to 210.0,
            "Libra" to 240.0,
            "Scorpius" to 270.0,
            "Sagittarius" to 300.0,
            "Capricornus" to 330.0,
            "Aquarius" to 360.0
        )
        return constellations.firstOrNull { eclipticLongDeg < it.second }?.first ?: "Pisces"
    }

    fun formatDate(timestampMillis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).format(Date(timestampMillis))
    }
}

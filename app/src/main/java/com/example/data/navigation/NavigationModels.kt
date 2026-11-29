package com.example.data.navigation

enum class ManeuverIconType {
    STRAIGHT,
    TURN_RIGHT,
    TURN_LEFT,
    SLIGHT_RIGHT,
    SLIGHT_LEFT,
    SHARP_RIGHT,
    SHARP_LEFT,
    U_TURN,
    ROUNDABOUT,
    FORK_LEFT,
    FORK_RIGHT,
    MERGE,
    DESTINATION,
    START
}

enum class TrafficCongestionLevel(val label: String, val colorHex: Long, val speedMultiplier: Double) {
    CLEAR_FLOW("Clear & Smooth Flow", 0xFF00E676, 1.0),
    MODERATE_TRAFFIC("Moderate Traffic", 0xFFFFB300, 0.75),
    HEAVY_CONGESTION("Heavy Congestion", 0xFFFF5252, 0.45),
    SEVERE_DELAY("Severe Gridlock", 0xFFD50000, 0.25)
}

enum class MapLayerType(val label: String, val description: String, val icon: String) {
    SATELLITE_HYBRID("Satellite HD", "High-Resolution Satellite Imagery (ESRI / World Imagery)", "🛰️"),
    CYBER_DARK("Cyberpunk Dark", "Dark-Mode Vector Street Matrix (Carto Dark)", "🌑"),
    OPEN_STREET_MAP("Standard Street", "OpenStreetMap Global Vector Map & POIs", "🗺️"),
    TOPOGRAPHIC("Topographic", "Elevation contours & terrain features", "🏔️")
}

enum class NavigationMode(val label: String, val osrmProfile: String, val speedKmh: Int, val iconName: String) {
    DRIVING("Car / Highway", "driving", 65, "directions_car"),
    MOTORCYCLE("Two-Wheeler", "driving", 50, "two_wheeler"),
    BICYCLE("Bicycle", "bike", 18, "pedal_bike"),
    WALKING("Pedestrian", "foot", 5, "directions_walk"),
    TRAIN("Train / Metro", "driving", 85, "directions_transit")
}

enum class RoadFeatureType(val label: String, val iconHex: Long) {
    TRAFFIC_LIGHT("Traffic Light Signal", 0xFFFFD600),
    SPEED_CAMERA("Speed Radar & Camera", 0xFFFF5252),
    TOLL_BOOTH("Highway Toll Plaza", 0xFF00E5FF),
    FUEL_STATION("Fuel / Gas Station", 0xFFFF9100),
    EV_CHARGER("EV Fast Supercharger", 0xFF00E676),
    HOSPITAL("Emergency Hospital", 0xFFFF1744),
    POLICE("Police Checkpoint", 0xFF2979FF),
    REST_STOP("Highway Rest Area", 0xFF7C4DFF),
    HAZARD("Road Work / Warning", 0xFFFFAB00)
}

enum class IncidentType(
    val title: String,
    val subtitle: String,
    val emoji: String,
    val colorHex: Long,
    val voiceWarning: String
) {
    POLICE_RADAR(
        title = "Police Speed Radar",
        subtitle = "Speed trap / Interceptor checkpoint ahead",
        emoji = "🚓",
        colorHex = 0xFF2979FF,
        voiceWarning = "Caution: Police speed checkpoint reported ahead."
    ),
    TRAFFIC_JAM(
        title = "Heavy Traffic Jam",
        subtitle = "Congestion & slow-moving bottleneck",
        emoji = "🚗",
        colorHex = 0xFFFF5252,
        voiceWarning = "Traffic alert: Heavy congestion reported on your route."
    ),
    ROAD_CONSTRUCTION(
        title = "Road Construction / Work",
        subtitle = "Lane narrowing & road maintenance",
        emoji = "🚧",
        colorHex = 0xFFFF9100,
        voiceWarning = "Road work ahead. Please reduce speed and watch for lane shifts."
    ),
    ACCIDENT(
        title = "Accident / Crash",
        subtitle = "Vehicle collision blocking roadway",
        emoji = "💥",
        colorHex = 0xFFFF1744,
        voiceWarning = "Hazard alert: Accident reported ahead. Drive with caution."
    ),
    STALLED_VEHICLE(
        title = "Stalled / Broken Vehicle",
        subtitle = "Breakdown on shoulder or active lane",
        emoji = "⚠️",
        colorHex = 0xFFFFD600,
        voiceWarning = "Caution: Stalled vehicle reported on the road ahead."
    ),
    WATERLOGGING(
        title = "Flooding / Waterlogging",
        subtitle = "Monsoon deep water / submerged road",
        emoji = "🌊",
        colorHex = 0xFF00E5FF,
        voiceWarning = "Waterlogging alert: Submerged road reported ahead. Avoid deep water."
    ),
    ROAD_CLOSURE(
        title = "Road Closed / Barricade",
        subtitle = "Complete detour required",
        emoji = "⛔",
        colorHex = 0xFFD50000,
        voiceWarning = "Attention: Road closure reported ahead."
    );

    val iconEmoji: String get() = emoji
}

enum class IncidentDirection(val label: String) {
    MY_SIDE("My Side of Road"),
    OPPOSITE_SIDE("Opposite Direction"),
    BOTH_SIDES("Both Directions")
}

data class CrowdsourcedIncident(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: IncidentType,
    val location: GeoPoint,
    val direction: IncidentDirection = IncidentDirection.MY_SIDE,
    val description: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val upvotes: Int = 1,
    val reportedBy: String = "Driver Community",
    val isUserSubmitted: Boolean = false,
    val roadName: String = ""
) {
    val timeAgoFormatted: String
        get() {
            val diffMs = System.currentTimeMillis() - timestamp
            val diffMins = (diffMs / 60000).toInt()
            return when {
                diffMins <= 1 -> "Just now"
                diffMins < 60 -> "$diffMins min ago"
                else -> "${diffMins / 60}h ago"
            }
        }
}

data class GeoPoint(
    val lat: Double,
    val lon: Double
) {
    fun formatCoordinates(): String = String.format(java.util.Locale.US, "%.5f° N, %.5f° E", lat, lon)
}

data class LocationSearchResult(
    val placeId: String,
    val name: String,
    val displayName: String,
    val lat: Double,
    val lon: Double,
    val category: String = "Location",
    val type: String = "place",
    val addressShort: String = "",
    val country: String = ""
) {
    val geoPoint: GeoPoint get() = GeoPoint(lat, lon)
}

data class RouteManeuver(
    val stepIndex: Int,
    val instruction: String,
    val rawType: String,
    val modifier: String?,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val location: GeoPoint,
    val streetName: String,
    val iconType: ManeuverIconType,
    val voiceInstruction: String
) {
    val formattedDistance: String
        get() = if (distanceMeters >= 1000.0) {
            String.format(java.util.Locale.US, "%.1f km", distanceMeters / 1000.0)
        } else {
            "${distanceMeters.toInt()} m"
        }
}

data class RoadFeature(
    val id: String,
    val type: RoadFeatureType,
    val name: String,
    val location: GeoPoint,
    val distanceAlongRouteMeters: Double = 0.0,
    val description: String = ""
)

enum class RouteType(val label: String, val badgeColorHex: Long) {
    FASTEST_EXPRESSWAY("Fastest Expressway", 0xFF00E5FF),
    TOLL_FREE("Toll-Free Route", 0xFF00E676),
    SCENIC_ECO("Scenic Eco Path", 0xFFFFD600)
}

enum class VehicleType(val label: String, val emoji: String, val defaultEfficiency: Double, val unit: String) {
    PETROL("Petrol Car", "⛽", 14.5, "km/L"),
    DIESEL("Diesel SUV", "🛢️", 18.0, "km/L"),
    EV("Electric Vehicle (EV)", "⚡", 6.5, "km/kWh")
}

data class EnergyEstimate(
    val primaryConsumptionText: String,
    val estimatedCostINR: Int,
    val vehicleEmoji: String,
    val details: String
)

data class TripSharingState(
    val isSharingActive: Boolean = false,
    val shareId: String = "TRIP_" + (1000..9999).random(),
    val sharedContacts: List<String> = listOf("+91 98765 43210 (Mom)", "+91 91234 56789 (Spouse)")
)

data class RouteDetails(
    val id: String = java.util.UUID.randomUUID().toString(),
    val startName: String,
    val destinationName: String,
    val startPoint: GeoPoint,
    val destinationPoint: GeoPoint,
    val distanceKm: Double,
    val durationMinutes: Double,
    val polyline: List<GeoPoint>,
    val maneuvers: List<RouteManeuver>,
    val trafficLevel: TrafficCongestionLevel,
    val trafficLights: List<RoadFeature>,
    val speedCameras: List<RoadFeature>,
    val tollPlazas: List<RoadFeature>,
    val amenities: List<RoadFeature>,
    val mode: NavigationMode,
    val summaryRoads: String,
    val estimatedArrival: String,
    val routeType: RouteType = RouteType.FASTEST_EXPRESSWAY,
    val estimatedTollCostINR: Int = 120,
    val elevationGainMeters: Int = 65,
    val tagLabel: String = "Fastest Route",
    val isRecommendedByMl: Boolean = false,
    val mlConfidenceScore: Float = 0f,
    val mlRecommendationReason: String = ""
) {
    val formattedDistance: String
        get() = if (distanceKm >= 1.0) {
            String.format(java.util.Locale.US, "%.1f km", distanceKm)
        } else {
            "${(distanceKm * 1000).toInt()} m"
        }

    val formattedDuration: String
        get() {
            val totalMins = durationMinutes.toInt()
            val hours = totalMins / 60
            val mins = totalMins % 60
            return if (hours > 0) {
                "${hours}h ${mins}m"
            } else {
                "${mins} min"
            }
        }

    val trafficDelayMinutes: Int
        get() = when (trafficLevel) {
            TrafficCongestionLevel.CLEAR_FLOW -> 0
            TrafficCongestionLevel.MODERATE_TRAFFIC -> (durationMinutes * 0.18).toInt().coerceAtLeast(2)
            TrafficCongestionLevel.HEAVY_CONGESTION -> (durationMinutes * 0.38).toInt().coerceAtLeast(6)
            TrafficCongestionLevel.SEVERE_DELAY -> (durationMinutes * 0.65).toInt().coerceAtLeast(14)
        }

    val trafficDelayText: String
        get() = if (trafficDelayMinutes > 0) "+${trafficDelayMinutes} min delay" else "Smooth Flow (No Delays)"

    fun calculateEnergyEstimate(
        vehicleType: VehicleType,
        fuelPriceINR: Double = 96.7,
        evTariffINR: Double = 8.5
    ): EnergyEstimate {
        val dist = distanceKm
        val elev = elevationGainMeters
        return when (vehicleType) {
            VehicleType.PETROL -> {
                val litres = (dist / vehicleType.defaultEfficiency) * (1.0 + (elev / 1000.0) * 0.10)
                val cost = litres * fuelPriceINR
                EnergyEstimate(
                    primaryConsumptionText = String.format(java.util.Locale.US, "%.1f L Petrol", litres),
                    estimatedCostINR = cost.toInt(),
                    vehicleEmoji = "⛽",
                    details = "Est. ${vehicleType.defaultEfficiency} km/L + ${elev}m incline factor"
                )
            }
            VehicleType.DIESEL -> {
                val litres = (dist / vehicleType.defaultEfficiency) * (1.0 + (elev / 1000.0) * 0.10)
                val cost = litres * 89.5
                EnergyEstimate(
                    primaryConsumptionText = String.format(java.util.Locale.US, "%.1f L Diesel", litres),
                    estimatedCostINR = cost.toInt(),
                    vehicleEmoji = "🛢️",
                    details = "Est. ${vehicleType.defaultEfficiency} km/L + ${elev}m incline factor"
                )
            }
            VehicleType.EV -> {
                val kwh = (dist / vehicleType.defaultEfficiency) * (1.0 + (elev / 1000.0) * 0.15)
                val batteryCapacity = 40.0
                val battPercent = (kwh / batteryCapacity) * 100.0
                val cost = kwh * evTariffINR
                EnergyEstimate(
                    primaryConsumptionText = String.format(java.util.Locale.US, "%.1f kWh (-%.1f%%)", kwh, battPercent),
                    estimatedCostINR = cost.toInt(),
                    vehicleEmoji = "⚡",
                    details = "Est. ${vehicleType.defaultEfficiency} km/kWh EV battery drain"
                )
            }
        }
    }
}

data class ActiveNavigationState(
    val isNavigating: Boolean = false,
    val isSimulationRunning: Boolean = false,
    val isGpsLiveTracking: Boolean = false,
    val gpsProviderStatus: String = "GPS Ready",
    val currentStepIndex: Int = 0,
    val currentPosition: GeoPoint = GeoPoint(28.6139, 77.2090),
    val currentHeadingDeg: Float = 0f,
    val currentSpeedKmh: Int = 45,
    val altitudeMeters: Double = 214.0,
    val speedLimitKmh: Int = 60,
    val progressAlongRoutePercent: Float = 0f,
    val remainingDistanceKm: Double = 0.0,
    val remainingDurationMinutes: Double = 0.0,
    val distanceToNextTurnMeters: Double = 0.0,
    val nextManeuver: RouteManeuver? = null,
    val nextNextManeuver: RouteManeuver? = null,
    val upcomingTrafficLightDistanceMeters: Double? = null,
    val voicePromptQueue: List<String> = emptyList(),
    val hasArrived: Boolean = false
)

enum class PoiCategory(
    val label: String,
    val emoji: String,
    val queryKeyword: String,
    val badgeColorHex: Long
) {
    GAS_STATION("Gas Station", "⛽", "gas fuel station", 0xFFFF9100),
    CAFE("Cafe / Coffee", "☕", "cafe coffee starbucks", 0xFF00E5FF),
    EV_CHARGER("EV Charger", "⚡", "ev supercharger charging", 0xFF00E676),
    RESTAURANT("Food & Dining", "🍔", "restaurant food dining", 0xFFFFD600),
    PARKING("Parking", "🅿️", "parking lot garage", 0xFF7C4DFF),
    ATM("ATM / Bank", "🏧", "atm bank cash", 0xFF2979FF),
    HOSPITAL("Hospital", "🏥", "hospital pharmacy medical", 0xFFFF1744),
    REPAIR("Auto Repair", "🛠️", "mechanic auto service", 0xFF00B0FF);
}

data class PointOfInterest(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val category: PoiCategory,
    val location: GeoPoint,
    val address: String,
    val distanceKm: Double = 0.0,
    val rating: Double = 4.6,
    val isOpenNow: Boolean = true,
    val brand: String = "",
    val priceInfo: String = "$$"
) {
    val formattedDistance: String
        get() = if (distanceKm >= 1.0) {
            String.format(java.util.Locale.US, "%.1f km", distanceKm)
        } else {
            "${(distanceKm * 1000).toInt()} m"
        }
}

enum class MarkerPinStyle(val label: String, val icon: String, val description: String) {
    HOLOGRAM_BEAM("Hologram Beam", "🗼", "Vertical laser beam with top pod"),
    GLOWING_POD("Glowing Pod", "💎", "Diamond glowing floating pod"),
    CYBER_FLAG("Cyber Flag", "🏁", "Futuristic flag banner marker"),
    VOICE_PULSE("Voice Mic Pulse", "🎙️", "Pulsing speech wave microphone ring"),
    TARGET_CROSSHAIR("Target Crosshair", "🎯", "Precision radar targeting crosshair"),
    SHIELD_PIN("Shield Marker", "🛡️", "Tactical cyber shield emblem")
}

enum class MarkerColorOption(val label: String, val colorHex: Long) {
    NEON_CYAN("Neon Cyan", 0xFF00E5FF),
    NEON_EMERALD("Neon Emerald", 0xFF00E676),
    NEON_CORAL("Hot Coral", 0xFFFF5252),
    ELECTRIC_PURPLE("Electric Purple", 0xFF7C4DFF),
    SUNSET_AMBER("Sunset Amber", 0xFFFF9100),
    CYBER_YELLOW("Cyber Yellow", 0xFFFFD600),
    MAGENTA_PINK("Magenta Pink", 0xFFFF1744)
}

data class NavigationWaypoint(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val location: GeoPoint,
    val orderIndex: Int = 0,
    val isStart: Boolean = false,
    val isDestination: Boolean = false,
    val customColor: MarkerColorOption = if (isStart) MarkerColorOption.NEON_EMERALD else if (isDestination) MarkerColorOption.NEON_CORAL else MarkerColorOption.NEON_CYAN,
    val pinStyle: MarkerPinStyle = if (isStart) MarkerPinStyle.CYBER_FLAG else if (isDestination) MarkerPinStyle.TARGET_CROSSHAIR else MarkerPinStyle.HOLOGRAM_BEAM,
    val emojiTag: String = if (isStart) "🚩" else if (isDestination) "🎯" else "📍",
    val address: String = "",
    val etaText: String = "",
    val distanceText: String = "",
    val isVoiceGenerated: Boolean = false,
    val notes: String = ""
)

data class VoiceSearchResultMarker(
    val id: String = java.util.UUID.randomUUID().toString(),
    val queryText: String,
    val title: String,
    val address: String,
    val location: GeoPoint,
    val timestamp: Long = System.currentTimeMillis(),
    val customColor: MarkerColorOption = MarkerColorOption.ELECTRIC_PURPLE,
    val pinStyle: MarkerPinStyle = MarkerPinStyle.VOICE_PULSE,
    val emoji: String = "🎙️",
    val distanceText: String = "",
    val category: String = "Voice Search"
)



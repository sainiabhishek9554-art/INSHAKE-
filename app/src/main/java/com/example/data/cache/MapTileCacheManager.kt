package com.example.data.cache

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.api.OpenStreetMapNavigationService
import com.example.data.navigation.MapLayerType
import com.example.data.navigation.RouteDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class MapTileCacheStats(
    val totalTilesCount: Int = 0,
    val totalSizeBytes: Long = 0L,
    val isOfflineModeActive: Boolean = false,
    val isPreloadingActive: Boolean = false,
    val preloadProgressPercent: Float = 0f,
    val preloadStatusText: String = ""
) {
    val formattedSizeMb: String
        get() = String.format(java.util.Locale.US, "%.1f MB", totalSizeBytes / (1024.0 * 1024.0))
}

object MapTileCacheManager {
    private const val TILE_CACHE_DIR_NAME = "offline_map_tiles"
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"

    fun getCacheDir(context: Context): File {
        val dir = File(context.cacheDir, TILE_CACHE_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun getTileFile(context: Context, layerType: MapLayerType, zoom: Int, x: Int, y: Int): File {
        val layerDir = File(getCacheDir(context), "${layerType.name.lowercase()}/$zoom")
        if (!layerDir.exists()) {
            layerDir.mkdirs()
        }
        return File(layerDir, "${x}_${y}.png")
    }

    fun isTileCached(context: Context, layerType: MapLayerType, zoom: Int, x: Int, y: Int): Boolean {
        val file = getTileFile(context, layerType, zoom, x, y)
        return file.exists() && file.length() > 0
    }

    suspend fun saveTileBytes(context: Context, layerType: MapLayerType, zoom: Int, x: Int, y: Int, bytes: ByteArray) {
        withContext(Dispatchers.IO) {
            try {
                val file = getTileFile(context, layerType, zoom, x, y)
                FileOutputStream(file).use { out ->
                    out.write(bytes)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun buildTileImageRequest(
        context: Context,
        tileUrl: String,
        layerType: MapLayerType,
        zoom: Int,
        x: Int,
        y: Int,
        isForceOffline: Boolean = false
    ): ImageRequest {
        val tileFile = getTileFile(context, layerType, zoom, x, y)
        val hasCache = tileFile.exists() && tileFile.length() > 0

        // If tile exists locally or offline mode is forced, target local file if available
        val model: Any = if (hasCache) {
            tileFile
        } else {
            tileUrl
        }

        val builder = ImageRequest.Builder(context)
            .data(model)
            .setHeader("User-Agent", USER_AGENT)
            .crossfade(100)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)

        if (isForceOffline && !hasCache) {
            builder.networkCachePolicy(CachePolicy.DISABLED)
        }

        // Intercept successful image loads to persist tiles into the local map tile cache directory
        builder.listener(
            onSuccess = { _, result ->
                if (!hasCache && result.dataSource != coil.decode.DataSource.DISK) {
                    val drawable = result.drawable
                    if (drawable is BitmapDrawable) {
                        try {
                            val bitmap = drawable.bitmap
                            val stream = ByteArrayOutputStream()
                            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                            val bytes = stream.toByteArray()
                            val file = getTileFile(context, layerType, zoom, x, y)
                            FileOutputStream(file).use { it.write(bytes) }
                        } catch (_: Exception) {}
                    }
                }
            }
        )

        return builder.build()
    }

    fun getCacheStats(context: Context): MapTileCacheStats {
        val rootDir = getCacheDir(context)
        var count = 0
        var totalBytes = 0L

        fun walkDir(dir: File) {
            val files = dir.listFiles() ?: return
            for (f in files) {
                if (f.isDirectory) {
                    walkDir(f)
                } else if (f.isFile) {
                    count++
                    totalBytes += f.length()
                }
            }
        }

        walkDir(rootDir)
        return MapTileCacheStats(totalTilesCount = count, totalSizeBytes = totalBytes)
    }

    fun clearCache(context: Context): Boolean {
        return try {
            val rootDir = getCacheDir(context)
            rootDir.deleteRecursively()
            rootDir.mkdirs()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun preloadRouteTiles(
        context: Context,
        route: RouteDetails,
        layerType: MapLayerType,
        zoomLevels: List<Int> = listOf(14, 15, 16),
        onProgressUpdate: (Int, Int, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val tilesToFetch = mutableSetOf<Triple<Int, Int, Int>>() // zoom, x, y

        // Collect key points along route polyline
        val samplePoints = if (route.polyline.size > 120) {
            val step = (route.polyline.size / 80).coerceAtLeast(1)
            route.polyline.filterIndexed { index, _ -> index % step == 0 }
        } else {
            route.polyline
        }

        for (z in zoomLevels) {
            for (pt in samplePoints) {
                val tileX = OpenStreetMapNavigationService.lonToTileX(pt.lon, z)
                val tileY = OpenStreetMapNavigationService.latToTileY(pt.lat, z)

                // Add tile and neighboring 1-ring margin
                for (dx in -1..1) {
                    for (dy in -1..1) {
                        tilesToFetch.add(Triple(z, tileX + dx, tileY + dy))
                    }
                }
            }
        }

        val totalTiles = tilesToFetch.size
        var fetchedCount = 0

        for (tile in tilesToFetch) {
            val (zoom, x, y) = tile
            val isCached = isTileCached(context, layerType, zoom, x, y)
            if (!isCached) {
                val tileUrl = OpenStreetMapNavigationService.getTileUrl(zoom, x, y, layerType)
                try {
                    val conn = URL(tileUrl).openConnection() as HttpURLConnection
                    conn.setRequestProperty("User-Agent", USER_AGENT)
                    conn.connectTimeout = 4000
                    conn.readTimeout = 4000
                    if (conn.responseCode == 200) {
                        val bytes = conn.inputStream.readBytes()
                        saveTileBytes(context, layerType, zoom, x, y, bytes)
                    }
                    conn.disconnect()
                } catch (_: Exception) {}
            }
            fetchedCount++
            val percent = (fetchedCount.toFloat() / totalTiles * 100f).coerceIn(0f, 100f)
            onProgressUpdate(fetchedCount, totalTiles, "Caching z$zoom map tile ($fetchedCount/$totalTiles)...")
        }
    }
}

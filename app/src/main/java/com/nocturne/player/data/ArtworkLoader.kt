package com.nocturne.player.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class ArtworkDimensions(
    val width: Int,
    val height: Int
)

object ArtworkLoader {
   private val bitmapCache = object : LruCache<String, Bitmap>(
       (Runtime.getRuntime().maxMemory() / 1024 / 6)
           .coerceAtMost(48L * 1024L)
           .toInt()
   ) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            value.allocationByteCount / 1024
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val loaderDispatcher: CoroutineDispatcher =
        Dispatchers.IO.limitedParallelism(3)

    private val missing = ConcurrentHashMap.newKeySet<String>()
    private val colorCache = ConcurrentHashMap<String, Int>()

    private fun cacheKey(uri: Uri, sizePx: Int) = "$uri@$sizePx"

    fun peek(uri: Uri, sizePx: Int): Bitmap? =
        bitmapCache.get(cacheKey(uri, sizePx))

    private fun fullKey(uri: Uri, maxPx: Int) = "$uri@full$maxPx"

    fun peekFull(uri: Uri, maxPx: Int): Bitmap? =
        bitmapCache.get(fullKey(uri, maxPx))


    suspend fun load(
        context: Context,
        uri: Uri,
        sizePx: Int
    ): Bitmap? = withContext(loaderDispatcher) {

        val key = cacheKey(uri, sizePx)

        bitmapCache.get(key)?.let { return@withContext it }

        if (key in missing) return@withContext null

        val bitmap = loadFromThumbnail(context, uri, sizePx)
            ?: loadFromEmbeddedPicture(context, uri, sizePx)

        if (bitmap == null) {
            missing.add(key)
            return@withContext null
        }

        bitmapCache.put(key, bitmap)
        bitmap
    }

    suspend fun preload(
        context: Context,
        uris: List<Uri>,
        sizePx: Int
    ) {
        for (uri in uris) {
            load(context, uri, sizePx)
        }
    }

    suspend fun loadFull(
        context: Context,
        uri: Uri,
        maxPx: Int
    ): Bitmap? = withContext(loaderDispatcher) {

        val key = fullKey(uri, maxPx)

        bitmapCache.get(key)?.let { return@withContext it }

        if (key in missing) return@withContext null

        val original = loadFromEmbeddedPicture(context, uri, maxPx)
            ?: loadFromThumbnail(context, uri, maxPx)

        if (original == null) {
            missing.add(key)
            return@withContext null
        }

        val result = if (original.width > maxPx * 5 / 4) {
            val height = (original.height.toLong() * maxPx / original.width)
                .toInt()
                .coerceAtLeast(1)

            Bitmap.createScaledBitmap(original, maxPx, height, true)
        } else {
            original
        }

        bitmapCache.put(key, result)
        result
    }

    private fun toSoftware(bitmap: Bitmap): Bitmap =
        if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        } else {
            bitmap
        }

    private val paletteCache = ConcurrentHashMap<String, List<Int>>()

    suspend fun paletteColors(
        context: Context,
        uri: Uri
    ): List<Color> = withContext(Dispatchers.Default) {

        val key = uri.toString()

        paletteCache[key]?.let { cached ->
            return@withContext cached.map { Color(it) }
        }

        val bitmap = load(context, uri, 128)

        val colors = if (bitmap == null) {
            emptyList()
        } else {
            val palette = Palette.from(toSoftware(bitmap))
                .maximumColorCount(24)
                .generate()

            listOfNotNull(
                palette.vibrantSwatch,
                palette.lightVibrantSwatch,
                palette.mutedSwatch,
                palette.dominantSwatch,
                palette.darkVibrantSwatch,
                palette.darkMutedSwatch
            )
                .map { it.rgb }
                .distinct()
        }

        paletteCache[key] = colors

        colors.map { Color(it) }
    }


        suspend fun shouldUseDarkAlbumText(
            context: Context,
            uri: Uri,
            targetAspectRatio: Float,
            regionTop: Float = 0.60f,
            regionBottom: Float = 0.90f
        ): Boolean? = withContext(Dispatchers.Default) {

            val bitmap = loadFull(context, uri, 1600)
                ?: return@withContext null

            val softwareBitmap = toSoftware(bitmap)

            val sourceWidth = softwareBitmap.width
            val sourceHeight = softwareBitmap.height

            if (
                sourceWidth <= 0 ||
                sourceHeight <= 0 ||
                targetAspectRatio <= 0f
            ) {
                return@withContext null
            }

            val sourceAspectRatio = sourceWidth.toFloat() / sourceHeight

            val cropWidth: Float
            val cropHeight: Float

            if (sourceAspectRatio > targetAspectRatio) {
                cropHeight = sourceHeight.toFloat()
                cropWidth = cropHeight * targetAspectRatio
            } else {
                cropWidth = sourceWidth.toFloat()
                cropHeight = cropWidth / targetAspectRatio
            }

            val left = (sourceWidth - cropWidth) / 2f
            val top = (sourceHeight - cropHeight) / 2f

            val startY = (top + cropHeight * regionTop)
                .toInt()
                .coerceIn(0, sourceHeight - 1)

            val endY = (top + cropHeight * regionBottom)
                .toInt()
                .coerceIn(startY + 1, sourceHeight)

            val startX = left.toInt().coerceIn(0, sourceWidth - 1)
            val endX = (left + cropWidth)
                .toInt()
                .coerceIn(startX + 1, sourceWidth)

            val luminances = ArrayList<Double>()

            val stepX = ((endX - startX) / 48).coerceAtLeast(1)
            val stepY = ((endY - startY) / 24).coerceAtLeast(1)

            for (y in startY until endY step stepY) {
                for (x in startX until endX step stepX) {
                    val pixel = softwareBitmap.getPixel(x, y)

                    val red = android.graphics.Color.red(pixel) / 255.0
                    val green = android.graphics.Color.green(pixel) / 255.0
                    val blue = android.graphics.Color.blue(pixel) / 255.0

                    fun linearize(value: Double): Double =
                        if (value <= 0.04045) {
                            value / 12.92
                        } else {
                            Math.pow((value + 0.055) / 1.055, 2.4)
                        }

                    val luminance =
                        0.2126 * linearize(red) +
                        0.7152 * linearize(green) +
                        0.0722 * linearize(blue)

                    luminances.add(luminance)
                }
            }

            if (luminances.isEmpty()) {
                return@withContext null
            }

            luminances.sort()
            val median = luminances[luminances.size / 2]
            median > 0.179
        }


suspend fun dominantColor(
    context: Context,
    uri: Uri
): Color? = withContext(Dispatchers.Default) {

    val key = uri.toString()

    colorCache[key]?.let { cached ->
        return@withContext Color(cached)
    }

    val bitmap = load(context, uri, 128)

    val rgb = bitmap?.let { original ->
        val palette = Palette.from(toSoftware(original))
            .maximumColorCount(24)
            .generate()

        val candidates = palette.swatches
            .filter { swatch ->
                val hsl = swatch.hsl
                val saturation = hsl[1]
                val lightness = hsl[2]

                saturation >= 0.18f &&
                    lightness >= 0.12f &&
                    lightness <= 0.88f
            }

        candidates.maxByOrNull { swatch ->
            swatch.population * (0.5f + swatch.hsl[1])
        }?.rgb ?: android.graphics.Color.WHITE
    }

    colorCache[key] = rgb ?: android.graphics.Color.WHITE

    rgb?.let { Color(it) } ?: Color.White
}

    private fun loadFromThumbnail(
        context: Context,
        uri: Uri,
        sizePx: Int
    ): Bitmap? {
        if (Build.VERSION.SDK_INT < 29) return null

        return try {
            context.contentResolver.loadThumbnail(
                uri,
                Size(sizePx, sizePx),
                null
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun loadFromEmbeddedPicture(
        context: Context,
        uri: Uri,
        sizePx: Int
    ): Bitmap? {
        val retriever = MediaMetadataRetriever()

        return try {
            retriever.setDataSource(context, uri)

            val bytes = retriever.embeddedPicture

            if (bytes == null) {
                null
            } else {
                decodeSampled(bytes, sizePx)
            }
        } catch (e: Exception) {
            null
        } finally {
            retriever.release()
        }
    }

    private fun decodeSampled(bytes: ByteArray, targetPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        var sample = 1

        while (
            bounds.outWidth / (sample * 2) >= targetPx &&
            bounds.outHeight / (sample * 2) >= targetPx
        ) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
        }

        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    suspend fun getOriginalDimensions(
        context: Context,
        uri: Uri
    ): ArtworkDimensions? = withContext(loaderDispatcher) {

        val retriever = MediaMetadataRetriever()

        try {
            retriever.setDataSource(context, uri)

            val bytes = retriever.embeddedPicture
                ?: return@withContext null

            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            BitmapFactory.decodeByteArray(
                bytes,
                0,
                bytes.size,
                options
            )

            if (options.outWidth <= 0 || options.outHeight <= 0) {
                return@withContext null
            }

            ArtworkDimensions(
                width = options.outWidth,
                height = options.outHeight
            )

        } catch (e: Exception) {
            null
        } finally {
            retriever.release()
        }
    }
}
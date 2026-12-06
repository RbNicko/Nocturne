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

object ArtworkLoader {

   // Mantiene más portadas de Home durante la sesión sin reservar un tamaño
   // fijo que pueda superar el heap disponible en dispositivos modestos.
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

    /**
     * Carga la portada en alta calidad, para mostrarla a pantalla completa.
     *
     * Se prefiere la imagen incrustada en el archivo de audio (la original).
     * La miniatura que entrega el sistema suele venir reducida y se ve
     * pixelada al ampliarla.
     */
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

        // Si la imagen original es mucho más grande de lo necesario,
        // se reduce un poco para no gastar memoria de más.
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

    // Palette necesita un bitmap normal, no "hardware".
    private fun toSoftware(bitmap: Bitmap): Bitmap =
        if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        } else {
            bitmap
        }

    // Colores característicos por canción (lista vacía = sin portada).
    private val paletteCache = ConcurrentHashMap<String, List<Int>>()

    /**
     * Varios colores de la portada, de los más vivos a los más oscuros.
     * Sirven para el humo animado de la pantalla de reproducción.
     */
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
            return@withContext if (cached == 0) {
                null
            } else {
                Color(cached)
            }
        }

        val bitmap = load(context, uri, 128)

        val rgb = bitmap?.let { original ->
            val palette = Palette.from(toSoftware(original))
                .maximumColorCount(16)
                .generate()

            palette.vibrantSwatch?.rgb ?: palette.dominantSwatch?.rgb
        }

        colorCache[key] = rgb ?: 0

        rgb?.let { Color(it) }
    }

    // Android 10 o superior: el sistema entrega la miniatura ya lista.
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

    // Respaldo (y única opción en Android 9 o inferior):
    // lee la imagen incrustada en el propio archivo de audio.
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

    // Decodifica reduciendo la imagen para no gastar memoria de más.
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
}

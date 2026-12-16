package com.nocturne.player.data.artwork

import android.media.MediaCodecList

object MotionArtworkCodecSupport {

    fun getSupportedCodecs(): Set<String> {
        val supportedCodecs = mutableSetOf<String>()

        val codecList = MediaCodecList(
            MediaCodecList.REGULAR_CODECS
        )

        for (codec in codecList.codecInfos) {
            if (codec.isEncoder) continue

            for (type in codec.supportedTypes) {
                when (type.lowercase()) {
                    "video/avc" -> supportedCodecs.add("avc")
                    "video/hevc" -> supportedCodecs.add("hevc")
                }
            }
        }

        return supportedCodecs
    }

    fun supportsResolution(
        codecFamily: String,
        width: Int,
        height: Int
    ): Boolean {

        require(width > 0 && height > 0) {
            "Las dimensiones deben ser mayores que cero"
        }

        val mimeType = when (codecFamily.lowercase()) {
            "avc" -> "video/avc"
            "hevc" -> "video/hevc"
            else -> return false
        }

        val codecList = MediaCodecList(
            MediaCodecList.REGULAR_CODECS
        )

        return codecList.codecInfos.any { codec ->
            if (codec.isEncoder) {
                return@any false
            }

            val supportedType = codec.supportedTypes.firstOrNull {
                it.equals(mimeType, ignoreCase = true)
            } ?: return@any false

            try {
                val capabilities = codec
                    .getCapabilitiesForType(supportedType)
                    .videoCapabilities

                capabilities?.isSizeSupported(width, height) == true
            } catch (e: Exception) {
                false
            }
        }
    }
}
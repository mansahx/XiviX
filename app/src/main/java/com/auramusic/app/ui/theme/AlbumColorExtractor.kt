package com.auramusic.app.ui.theme

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AlbumPalette(
    val seed: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val surfaceDark: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val gradientTop: Color,
    val gradientMiddle: Color,
    val gradientBottom: Color
) {
    companion object {
        // XiviX Signature Luxury Midnight Black & Sapphire Blue Palette
        val Default = AlbumPalette(
            seed = Color(0xFF3B82F6),
            primary = Color(0xFF4F9CFF),          // Crisp Luminous Sapphire Blue
            onPrimary = Color(0xFF040B16),        // Deep Ink on Blue
            primaryContainer = Color(0xFF102242), // Midnight Cobalt Container
            onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = Color(0xFF93C5FD),        // Soft Ice Blue Highlight
            surfaceDark = Color(0xFF06080D),      // Pure Obsidian Pitch Black
            surfaceContainer = Color(0xFF0E131E), // Deep Midnight Slate Card
            surfaceContainerHigh = Color(0xFF161E2E), // Elevated Slate Card
            gradientTop = Color(0xFF0D2042),      // Deep Sapphire Glow
            gradientMiddle = Color(0xFF090E19),
            gradientBottom = Color(0xFF06080D)
        )

        fun fromSeedColors(vibrant: Color, muted: Color, dark: Color): AlbumPalette {
            // Keep XiviX's obsidian black & blue elegance even when Dynamic Album Accent is enabled
            val blendedAccent = ensureCrispAccent(lerp(vibrant, Color(0xFF4F9CFF), 0.30f))
            val onPrimary = if (blendedAccent.luminance() > 0.40f) Color(0xFF060A12) else Color(0xFFF5F9FF)
            val primaryContainer = lerp(Color(0xFF0F1B30), vibrant, 0.22f)
            val onPrimaryContainer = lerp(Color.White, blendedAccent, 0.25f)
            val surfaceDark = lerp(Color(0xFF06080D), dark, 0.14f)
            val surfaceContainer = lerp(Color(0xFF0E131E), dark, 0.18f)
            val surfaceContainerHigh = lerp(Color(0xFF161E2E), dark, 0.24f)
            val gradientTop = lerp(Color(0xFF0C1A33), vibrant, 0.30f)
            val gradientMiddle = lerp(Color(0xFF090D16), dark, 0.28f)

            return AlbumPalette(
                seed = vibrant,
                primary = blendedAccent,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                secondary = ensureCrispAccent(lerp(muted, Color(0xFF93C5FD), 0.35f)),
                surfaceDark = surfaceDark,
                surfaceContainer = surfaceContainer,
                surfaceContainerHigh = surfaceContainerHigh,
                gradientTop = gradientTop,
                gradientMiddle = gradientMiddle,
                gradientBottom = surfaceDark
            )
        }

        private fun ensureCrispAccent(color: Color): Color {
            return if (color.luminance() < 0.32f) {
                lerp(color, Color(0xFFDCEBFF), 0.45f)
            } else {
                color
            }
        }
    }
}

object AlbumColorExtractor {
    private val cache = LinkedHashMap<String, AlbumPalette>(32, 0.75f, true)

    suspend fun extract(context: Context, imageUrl: String): AlbumPalette? = withContext(Dispatchers.IO) {
        if (imageUrl.isBlank()) return@withContext null
        synchronized(cache) {
            cache[imageUrl]?.let { return@withContext it }
        }

        runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(imageUrl)
                .size(144)
                .allowHardware(false)
                .build()

            val result = loader.execute(request) as? SuccessResult ?: return@runCatching null
            val bitmap = result.image.toBitmap().copy(Bitmap.Config.ARGB_8888, false)
            val palette = Palette.from(bitmap).maximumColorCount(16).generate()

            val vibrantInt = palette.getVibrantColor(
                palette.getLightVibrantColor(
                    palette.getDominantColor(0xFF4F9CFF.toInt())
                )
            )
            val mutedInt = palette.getLightMutedColor(
                palette.getMutedColor(vibrantInt)
            )
            val darkInt = palette.getDarkMutedColor(
                palette.getDarkVibrantColor(0xFF0E182B.toInt())
            )

            val extracted = AlbumPalette.fromSeedColors(
                vibrant = Color(vibrantInt),
                muted = Color(mutedInt),
                dark = Color(darkInt)
            )
            synchronized(cache) {
                if (cache.size > 40) {
                    val firstKey = cache.keys.firstOrNull()
                    if (firstKey != null) cache.remove(firstKey)
                }
                cache[imageUrl] = extracted
            }
            extracted
        }.getOrNull()
    }
}

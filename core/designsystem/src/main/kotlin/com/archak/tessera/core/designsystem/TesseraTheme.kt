package com.archak.tessera.core.designsystem

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.archak.tessera.core.model.WidgetWorld

private val TesseraLightScheme = lightColorScheme(
  primary = Color(0xFF2D5DA8),
  onPrimary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFFD7E2FF),
  onPrimaryContainer = Color(0xFF001B3F),
  secondary = Color(0xFF565E71),
  onSecondary = Color(0xFFFFFFFF),
  secondaryContainer = Color(0xFFDAE2F9),
  onSecondaryContainer = Color(0xFF131C2B),
  tertiary = Color(0xFF705574),
  onTertiary = Color(0xFFFFFFFF),
  tertiaryContainer = Color(0xFFFAD8FD),
  onTertiaryContainer = Color(0xFF28132E),
  surface = Color(0xFFF9F9FF),
  onSurface = Color(0xFF191C20),
  onSurfaceVariant = Color(0xFF44474E),
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFF3F3FA),
  surfaceContainer = Color(0xFFEDEDF4),
  surfaceContainerHigh = Color(0xFFE7E8EE),
  surfaceContainerHighest = Color(0xFFE1E2E8),
  outline = Color(0xFF74777F),
  outlineVariant = Color(0xFFC4C6D0),
)

private val TesseraDarkScheme = darkColorScheme(
  primary = Color(0xFFACC7FF),
  onPrimary = Color(0xFF002F66),
  primaryContainer = Color(0xFF07448E),
  onPrimaryContainer = Color(0xFFD7E2FF),
  secondary = Color(0xFFBEC6DC),
  onSecondary = Color(0xFF283041),
  secondaryContainer = Color(0xFF3E4759),
  onSecondaryContainer = Color(0xFFDAE2F9),
  tertiary = Color(0xFFDDBCE0),
  onTertiary = Color(0xFF3F2844),
  tertiaryContainer = Color(0xFF573E5C),
  onTertiaryContainer = Color(0xFFFAD8FD),
  surface = Color(0xFF111318),
  onSurface = Color(0xFFE1E2E8),
  onSurfaceVariant = Color(0xFFC4C6D0),
  surfaceContainerLowest = Color(0xFF0C0E13),
  surfaceContainerLow = Color(0xFF191C20),
  surfaceContainer = Color(0xFF1E2025),
  surfaceContainerHigh = Color(0xFF282A2F),
  surfaceContainerHighest = Color(0xFF33353A),
  outline = Color(0xFF8E9099),
  outlineVariant = Color(0xFF44474E),
)

val TesseraShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TesseraTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val colorScheme: ColorScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    darkTheme -> TesseraDarkScheme
    else -> TesseraLightScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    shapes = TesseraShapes,
    typography = Typography(),
    content = content,
  )
}

data class WidgetPaletteArgb(
  val background: Int,
  val surfaceVariant: Int,
  val primary: Int,
  val onPrimary: Int,
  val primaryContainer: Int,
  val onPrimaryContainer: Int,
  val secondaryContainer: Int,
  val onSecondaryContainer: Int,
  val onSurface: Int,
  val onSurfaceVariant: Int,
  val accent: Int,
  val outline: Int,
)

object WidgetPaletteResolver {
  fun resolve(
    context: Context,
    world: WidgetWorld,
    darkTheme: Boolean,
    useDynamicColor: Boolean,
    accentOverrideHex: String? = null,
  ): WidgetPaletteArgb {
    val dynamicScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val base = when (world) {
      WidgetWorld.NOTHING_DOT_MATRIX -> if (darkTheme) {
        WidgetPaletteArgb(
          background = 0xFF0E0E10.toInt(),
          surfaceVariant = 0xFF1A1A1E.toInt(),
          primary = 0xFFFFFFFF.toInt(),
          onPrimary = 0xFF0E0E10.toInt(),
          primaryContainer = 0xFF232327.toInt(),
          onPrimaryContainer = 0xFFF2F2F5.toInt(),
          secondaryContainer = 0xFF1F1F23.toInt(),
          onSecondaryContainer = 0xFFD0D0D6.toInt(),
          onSurface = 0xFFF7F7FA.toInt(),
          onSurfaceVariant = 0xFF9E9EA6.toInt(),
          accent = 0xFFFF2D20.toInt(),
          outline = 0xFF34343B.toInt(),
        )
      } else {
        WidgetPaletteArgb(
          background = 0xFFF5F5F7.toInt(),
          surfaceVariant = 0xFFE9E9EE.toInt(),
          primary = 0xFF111113.toInt(),
          onPrimary = 0xFFFFFFFF.toInt(),
          primaryContainer = 0xFFE2E2E8.toInt(),
          onPrimaryContainer = 0xFF111113.toInt(),
          secondaryContainer = 0xFFEAEAEE.toInt(),
          onSecondaryContainer = 0xFF2E2E34.toInt(),
          onSurface = 0xFF111113.toInt(),
          onSurfaceVariant = 0xFF5D5D66.toInt(),
          accent = 0xFFE5251A.toInt(),
          outline = 0xFFD2D2DA.toInt(),
        )
      }

      WidgetWorld.MINIMAL_EDITORIAL -> if (darkTheme) {
        WidgetPaletteArgb(
          background = 0xFF131315.toInt(),
          surfaceVariant = 0xFF1D1D21.toInt(),
          primary = 0xFFEDEAE4.toInt(),
          onPrimary = 0xFF131315.toInt(),
          primaryContainer = 0xFF26262B.toInt(),
          onPrimaryContainer = 0xFFEDEAE4.toInt(),
          secondaryContainer = 0xFF202024.toInt(),
          onSecondaryContainer = 0xFFC5C2BC.toInt(),
          onSurface = 0xFFEDEAE4.toInt(),
          onSurfaceVariant = 0xFFA29F99.toInt(),
          accent = 0xFFD8D2C5.toInt(),
          outline = 0xFF333339.toInt(),
        )
      } else {
        WidgetPaletteArgb(
          background = 0xFFFAF9F6.toInt(),
          surfaceVariant = 0xFFEFECE6.toInt(),
          primary = 0xFF171717.toInt(),
          onPrimary = 0xFFFAF9F6.toInt(),
          primaryContainer = 0xFFE8E4DC.toInt(),
          onPrimaryContainer = 0xFF171717.toInt(),
          secondaryContainer = 0xFFEFECE6.toInt(),
          onSecondaryContainer = 0xFF42403C.toInt(),
          onSurface = 0xFF171717.toInt(),
          onSurfaceVariant = 0xFF6B6760.toInt(),
          accent = 0xFF171717.toInt(),
          outline = 0xFFDAD5CC.toInt(),
        )
      }

      WidgetWorld.PASTEL_FEAST -> if (darkTheme) {
        WidgetPaletteArgb(
          background = 0xFF1B1922.toInt(),
          surfaceVariant = 0xFF292534.toInt(),
          primary = 0xFFFFB5C2.toInt(),
          onPrimary = 0xFF3E101C.toInt(),
          primaryContainer = 0xFF4C2935.toInt(),
          onPrimaryContainer = 0xFFFFD9DF.toInt(),
          secondaryContainer = 0xFF2D3C36.toInt(),
          onSecondaryContainer = 0xFFC5EAD9.toInt(),
          onSurface = 0xFFF3EFF7.toInt(),
          onSurfaceVariant = 0xFFC7C0D1.toInt(),
          accent = 0xFFAEE2CD.toInt(),
          outline = 0xFF454052.toInt(),
        )
      } else {
        WidgetPaletteArgb(
          background = 0xFFFFF6F4.toInt(),
          surfaceVariant = 0xFFF9E5E1.toInt(),
          primary = 0xFFD95F76.toInt(),
          onPrimary = 0xFFFFFFFF.toInt(),
          primaryContainer = 0xFFFFDADE.toInt(),
          onPrimaryContainer = 0xFF3F0D18.toInt(),
          secondaryContainer = 0xFFD9F3E7.toInt(),
          onSecondaryContainer = 0xFF0C3727.toInt(),
          onSurface = 0xFF211A1D.toInt(),
          onSurfaceVariant = 0xFF615559.toInt(),
          accent = 0xFF45A884.toInt(),
          outline = 0xFFE8CEC9.toInt(),
        )
      }

      WidgetWorld.RETRO_DECK -> if (darkTheme) {
        WidgetPaletteArgb(
          background = 0xFF191B1E.toInt(),
          surfaceVariant = 0xFF25282D.toInt(),
          primary = 0xFFFF9E44.toInt(),
          onPrimary = 0xFF2B1600.toInt(),
          primaryContainer = 0xFF422D16.toInt(),
          onPrimaryContainer = 0xFFFFDDBB.toInt(),
          secondaryContainer = 0xFF2D3138.toInt(),
          onSecondaryContainer = 0xFFD9DFE8.toInt(),
          onSurface = 0xFFF2F4F7.toInt(),
          onSurfaceVariant = 0xFFA4ACB8.toInt(),
          accent = 0xFFFF7A2F.toInt(),
          outline = 0xFF3B4048.toInt(),
        )
      } else {
        WidgetPaletteArgb(
          background = 0xFFECEAE4.toInt(),
          surfaceVariant = 0xFFDFDCD4.toInt(),
          primary = 0xFFD65A1F.toInt(),
          onPrimary = 0xFFFFFFFF.toInt(),
          primaryContainer = 0xFFFFDBC9.toInt(),
          onPrimaryContainer = 0xFF3A1300.toInt(),
          secondaryContainer = 0xFFD8D5CC.toInt(),
          onSecondaryContainer = 0xFF2B2A27.toInt(),
          onSurface = 0xFF1C1C1A.toInt(),
          onSurfaceVariant = 0xFF5B5952.toInt(),
          accent = 0xFFE85D1A.toInt(),
          outline = 0xFFC5C1B7.toInt(),
        )
      }

      WidgetWorld.GLASS_BENTO -> WidgetPaletteArgb(
        background = if (darkTheme) 0xCC161B24.toInt() else 0xCCF4F7FC.toInt(),
        surfaceVariant = if (darkTheme) 0xAA242B38.toInt() else 0xAAE6ECF7.toInt(),
        primary = dynamicScheme?.primary?.toArgb() ?: 0xFF5B8CFF.toInt(),
        onPrimary = dynamicScheme?.onPrimary?.toArgb() ?: 0xFFFFFFFF.toInt(),
        primaryContainer = dynamicScheme?.primaryContainer?.toArgb()
          ?: if (darkTheme) 0xFF24375C.toInt() else 0xFFDCE6FF.toInt(),
        onPrimaryContainer = dynamicScheme?.onPrimaryContainer?.toArgb()
          ?: if (darkTheme) 0xFFDCE6FF.toInt() else 0xFF0A214A.toInt(),
        secondaryContainer = dynamicScheme?.secondaryContainer?.toArgb()
          ?: if (darkTheme) 0xFF263042.toInt() else 0xFFE4EBF7.toInt(),
        onSecondaryContainer = dynamicScheme?.onSecondaryContainer?.toArgb()
          ?: if (darkTheme) 0xFFD3DDF0.toInt() else 0xFF192538.toInt(),
        onSurface = if (darkTheme) 0xFFF4F7FF.toInt() else 0xFF121824.toInt(),
        onSurfaceVariant = if (darkTheme) 0xFFB8C2D6.toInt() else 0xFF515B6E.toInt(),
        accent = dynamicScheme?.tertiary?.toArgb() ?: 0xFF47C5B3.toInt(),
        outline = if (darkTheme) 0x44FFFFFF.toInt() else 0x5595A4BD.toInt(),
      )

      WidgetWorld.MATERIAL_EXPRESSIVE,
      WidgetWorld.PIXEL_AMBIENT,
      WidgetWorld.CUSTOM_BLUEPRINT -> {
        val scheme = dynamicScheme ?: if (darkTheme) TesseraDarkScheme else TesseraLightScheme
        WidgetPaletteArgb(
          background = scheme.surfaceContainer.toArgb(),
          surfaceVariant = scheme.surfaceContainerHigh.toArgb(),
          primary = scheme.primary.toArgb(),
          onPrimary = scheme.onPrimary.toArgb(),
          primaryContainer = scheme.primaryContainer.toArgb(),
          onPrimaryContainer = scheme.onPrimaryContainer.toArgb(),
          secondaryContainer = scheme.secondaryContainer.toArgb(),
          onSecondaryContainer = scheme.onSecondaryContainer.toArgb(),
          onSurface = scheme.onSurface.toArgb(),
          onSurfaceVariant = scheme.onSurfaceVariant.toArgb(),
          accent = scheme.tertiary.toArgb(),
          outline = scheme.outlineVariant.toArgb(),
        )
      }
    }

    val overrideColor = accentOverrideHex?.let { parseHexColorOrNull(it) }
    return if (overrideColor != null) base.copy(accent = overrideColor, primary = overrideColor) else base
  }

  fun parseHexColorOrNull(hex: String): Int? = runCatching {
    val clean = hex.trim().removePrefix("#")
    when (clean.length) {
      6 -> (0xFF000000L or clean.toLong(16)).toInt()
      8 -> clean.toLong(16).toInt()
      else -> null
    }
  }.getOrNull()

  fun loadDisplayTypeface(world: WidgetWorld, weight: Int = 600, roundness: Float = 50f): Typeface {
    val base = when (world) {
      WidgetWorld.NOTHING_DOT_MATRIX -> Typeface.MONOSPACE
      WidgetWorld.MINIMAL_EDITORIAL -> Typeface.create("sans-serif-light", Typeface.NORMAL)
      WidgetWorld.RETRO_DECK -> Typeface.MONOSPACE
      else -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    return Typeface.create(base, weight.coerceIn(100, 900), false)
  }
}

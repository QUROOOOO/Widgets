package com.archak.tessera.core.designsystem

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.archak.tessera.core.model.WidgetColorPreset
import com.archak.tessera.core.model.WidgetWorld

private val TesseraLightScheme = lightColorScheme(
  primary = Color(0xFF2B5CE6),
  onPrimary = Color(0xFFFFFFFF),
  primaryContainer = Color(0xFFD8E2FF),
  onPrimaryContainer = Color(0xFF001955),
  secondary = Color(0xFF476357),
  onSecondary = Color(0xFFFFFFFF),
  secondaryContainer = Color(0xFFC9EAD8),
  onSecondaryContainer = Color(0xFF072116),
  tertiary = Color(0xFF8C4A60),
  onTertiary = Color(0xFFFFFFFF),
  tertiaryContainer = Color(0xFFFFD9E2),
  onTertiaryContainer = Color(0xFF3A071D),
  surface = Color(0xFFF3F4FA),
  onSurface = Color(0xFF191B23),
  onSurfaceVariant = Color(0xFF4B4F5C),
  surfaceContainerLowest = Color(0xFFFFFFFF),
  surfaceContainerLow = Color(0xFFFFFFFF),
  surfaceContainer = Color(0xFFEBEDF5),
  surfaceContainerHigh = Color(0xFFE1E4EF),
  surfaceContainerHighest = Color(0xFFD6DAE8),
  outline = Color(0xFF767B8C),
  outlineVariant = Color(0xFFC7CBD9),
)

private val TesseraDarkScheme = darkColorScheme(
  primary = Color(0xFFB0C6FF),
  onPrimary = Color(0xFF002B75),
  primaryContainer = Color(0xFF1E43A4),
  onPrimaryContainer = Color(0xFFD9E2FF),
  secondary = Color(0xFFAED0BE),
  onSecondary = Color(0xFF19372B),
  secondaryContainer = Color(0xFF2B4A3C),
  onSecondaryContainer = Color(0xFFCAECDA),
  tertiary = Color(0xFFFFB1C8),
  onTertiary = Color(0xFF541D32),
  tertiaryContainer = Color(0xFF6F3348),
  onTertiaryContainer = Color(0xFFFFD9E2),
  surface = Color(0xFF11131A),
  onSurface = Color(0xFFE6E8F2),
  onSurfaceVariant = Color(0xFFB7BCCB),
  surfaceContainerLowest = Color(0xFF0D0E14),
  surfaceContainerLow = Color(0xFF1A1D26),
  surfaceContainer = Color(0xFF202430),
  surfaceContainerHigh = Color(0xFF2A2F3D),
  surfaceContainerHighest = Color(0xFF353B4C),
  outline = Color(0xFF8C91A2),
  outlineVariant = Color(0xFF434859),
)

val TesseraShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

val TesseraBrandFontFamily = FontFamily(
  Font(R.font.pixel_wide_medium, FontWeight.Medium),
)

val TesseraExpandedFontFamily = FontFamily(
  Font(R.font.archivo_expanded_bold, FontWeight.ExtraBold),
)

val TesseraDotMatrixFontFamily = FontFamily(
  Font(R.font.doto_variable, FontWeight.Bold),
)

val TesseraExpressiveTypography = Typography(
  displaySmall = TextStyle(
    fontFamily = TesseraBrandFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 27.sp,
    lineHeight = 34.sp,
    letterSpacing = 2.6.sp,
  ),
  headlineSmall = TextStyle(
    fontFamily = TesseraExpandedFontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 22.sp,
    lineHeight = 28.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    lineHeight = 26.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
  ),
)

val LocalTesseraDarkTheme = compositionLocalOf { false }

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

  CompositionLocalProvider(LocalTesseraDarkTheme provides darkTheme) {
    MaterialTheme(
      colorScheme = colorScheme,
      shapes = TesseraShapes,
      typography = TesseraExpressiveTypography,
      content = content,
    )
  }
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
    preset: WidgetColorPreset = WidgetColorPreset.DYNAMIC_MONET,
  ): WidgetPaletteArgb {
    val effectivePreset = when {
      preset != WidgetColorPreset.DYNAMIC_MONET -> preset
      world == WidgetWorld.NOTHING_DOT_MATRIX -> WidgetColorPreset.NOTHING_TRITONE
      world == WidgetWorld.PASTEL_FEAST -> WidgetColorPreset.ROSE_BERRY
      world == WidgetWorld.RETRO_DECK -> WidgetColorPreset.HONEY_ESPRESSO
      else -> WidgetColorPreset.DYNAMIC_MONET
    }

    if (effectivePreset != WidgetColorPreset.DYNAMIC_MONET) {
      val base = resolvePreset(effectivePreset, darkTheme)
      val overrideColor = accentOverrideHex?.let { parseHexColorOrNull(it) }
      return if (overrideColor != null) base.copy(accent = overrideColor, primary = overrideColor) else base
    }

    val dynamicScheme = if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else null

    val base = when (world) {
      WidgetWorld.NOTHING_DOT_MATRIX -> resolvePreset(WidgetColorPreset.NOTHING_TRITONE, darkTheme)

      WidgetWorld.MINIMAL_EDITORIAL -> if (darkTheme) {
        WidgetPaletteArgb(
          background = 0xFF161619.toInt(),
          surfaceVariant = 0xFF232328.toInt(),
          primary = 0xFFEDEAE4.toInt(),
          onPrimary = 0xFF161619.toInt(),
          primaryContainer = 0xFF2B2B31.toInt(),
          onPrimaryContainer = 0xFFEDEAE4.toInt(),
          secondaryContainer = 0xFF242429.toInt(),
          onSecondaryContainer = 0xFFC5C2BC.toInt(),
          onSurface = 0xFFEDEAE4.toInt(),
          onSurfaceVariant = 0xFFA29F99.toInt(),
          accent = 0xFFD8D2C5.toInt(),
          outline = 0xFF3A3A42.toInt(),
        )
      } else {
        WidgetPaletteArgb(
          background = 0xFFFAF8F4.toInt(),
          surfaceVariant = 0xFFEFECE6.toInt(),
          primary = 0xFF171717.toInt(),
          onPrimary = 0xFFFAF8F4.toInt(),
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

      WidgetWorld.GLASS_BENTO -> WidgetPaletteArgb(
        background = if (darkTheme) 0xCC181E28.toInt() else 0xCCF4F7FC.toInt(),
        surfaceVariant = if (darkTheme) 0xAA262F3F.toInt() else 0xAAE6ECF7.toInt(),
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

      else -> {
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

  fun resolvePreset(preset: WidgetColorPreset, darkTheme: Boolean): WidgetPaletteArgb = when (preset) {
    WidgetColorPreset.SAGE_PINE -> if (darkTheme) {
      WidgetPaletteArgb(
        background = 0xFF15291E.toInt(),
        surfaceVariant = 0xFF203D2D.toInt(),
        primary = 0xFF8AD1AE.toInt(),
        onPrimary = 0xFF0A2417.toInt(),
        primaryContainer = 0xFF0F6E47.toInt(),
        onPrimaryContainer = 0xFFC7F2DC.toInt(),
        secondaryContainer = 0xFF264936.toInt(),
        onSecondaryContainer = 0xFFD9F7E7.toInt(),
        onSurface = 0xFFE6F9EF.toInt(),
        onSurfaceVariant = 0xFFA2CCB5.toInt(),
        accent = 0xFF23B574.toInt(),
        outline = 0xFF345E47.toInt(),
      )
    } else {
      WidgetPaletteArgb(
        background = 0xFFC7F2DC.toInt(),
        surfaceVariant = 0xFFAEE5C9.toInt(),
        primary = 0xFF0F6E47.toInt(),
        onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = 0xFF8AD1AE.toInt(),
        onPrimaryContainer = 0xFF0A2417.toInt(),
        secondaryContainer = 0xFFDDF8EA.toInt(),
        onSecondaryContainer = 0xFF12261C.toInt(),
        onSurface = 0xFF12261C.toInt(),
        onSurfaceVariant = 0xFF335945.toInt(),
        accent = 0xFF0F6E47.toInt(),
        outline = 0xFF7BBF9C.toInt(),
      )
    }

    WidgetColorPreset.HONEY_ESPRESSO -> if (darkTheme) {
      WidgetPaletteArgb(
        background = 0xFF2B2210.toInt(),
        surfaceVariant = 0xFF3D3118.toInt(),
        primary = 0xFFF7C844.toInt(),
        onPrimary = 0xFF2B2006.toInt(),
        primaryContainer = 0xFF594314.toInt(),
        onPrimaryContainer = 0xFFFFF0C9.toInt(),
        secondaryContainer = 0xFF47391C.toInt(),
        onSecondaryContainer = 0xFFF7E5B4.toInt(),
        onSurface = 0xFFFFF4D6.toInt(),
        onSurfaceVariant = 0xFFD6C28F.toInt(),
        accent = 0xFFF2C94C.toInt(),
        outline = 0xFF665126.toInt(),
      )
    } else {
      WidgetPaletteArgb(
        background = 0xFFFFF0C9.toInt(),
        surfaceVariant = 0xFFFBE19E.toInt(),
        primary = 0xFF594314.toInt(),
        onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = 0xFFF7C844.toInt(),
        onPrimaryContainer = 0xFF2B2006.toInt(),
        secondaryContainer = 0xFFFFF7E3.toInt(),
        onSecondaryContainer = 0xFF3B2E12.toInt(),
        onSurface = 0xFF2B2210.toInt(),
        onSurfaceVariant = 0xFF6B582E.toInt(),
        accent = 0xFFE6A817.toInt(),
        outline = 0xFFE5C97B.toInt(),
      )
    }

    WidgetColorPreset.PEACH_MAHOGANY -> if (darkTheme) {
      WidgetPaletteArgb(
        background = 0xFF3B1B0E.toInt(),
        surfaceVariant = 0xFF4F2615.toInt(),
        primary = 0xFFF9B996.toInt(),
        onPrimary = 0xFF3B1707.toInt(),
        primaryContainer = 0xFF6E3219.toInt(),
        onPrimaryContainer = 0xFFFFE6D5.toInt(),
        secondaryContainer = 0xFF5C2B17.toInt(),
        onSecondaryContainer = 0xFFFFD8C2.toInt(),
        onSurface = 0xFFFFEADF.toInt(),
        onSurfaceVariant = 0xFFD9AD96.toInt(),
        accent = 0xFFE07A2B.toInt(),
        outline = 0xFF7A3E24.toInt(),
      )
    } else {
      WidgetPaletteArgb(
        background = 0xFFFFE6D5.toInt(),
        surfaceVariant = 0xFFFCD2B6.toInt(),
        primary = 0xFF6E3219.toInt(),
        onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = 0xFFF9B996.toInt(),
        onPrimaryContainer = 0xFF3B1707.toInt(),
        secondaryContainer = 0xFFFFF1E8.toInt(),
        onSecondaryContainer = 0xFF4A2311.toInt(),
        onSurface = 0xFF3B1B0E.toInt(),
        onSurfaceVariant = 0xFF784630.toInt(),
        accent = 0xFFE07A2B.toInt(),
        outline = 0xFFEAB595.toInt(),
      )
    }

    WidgetColorPreset.ROSE_BERRY -> if (darkTheme) {
      WidgetPaletteArgb(
        background = 0xFF381722.toInt(),
        surfaceVariant = 0xFF4C2130.toInt(),
        primary = 0xFFF79CB3.toInt(),
        onPrimary = 0xFF3B0D1B.toInt(),
        primaryContainer = 0xFF782C44.toInt(),
        onPrimaryContainer = 0xFFFFD8E2.toInt(),
        secondaryContainer = 0xFF5E2538.toInt(),
        onSecondaryContainer = 0xFFFFDCE6.toInt(),
        onSurface = 0xFFFFE6ED.toInt(),
        onSurfaceVariant = 0xFFD9A6B5.toInt(),
        accent = 0xFFF05A7E.toInt(),
        outline = 0xFF7D3A50.toInt(),
      )
    } else {
      WidgetPaletteArgb(
        background = 0xFFFFD8E2.toInt(),
        surfaceVariant = 0xFFFBBFD0.toInt(),
        primary = 0xFF782C44.toInt(),
        onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = 0xFFF79CB3.toInt(),
        onPrimaryContainer = 0xFF381722.toInt(),
        secondaryContainer = 0xFFFFECF1.toInt(),
        onSecondaryContainer = 0xFF4A1D2B.toInt(),
        onSurface = 0xFF381722.toInt(),
        onSurfaceVariant = 0xFF783D50.toInt(),
        accent = 0xFFF05A7E.toInt(),
        outline = 0xFFE8A4B6.toInt(),
      )
    }

    WidgetColorPreset.LAVENDER_PLUM -> if (darkTheme) {
      WidgetPaletteArgb(
        background = 0xFF221A2B.toInt(),
        surfaceVariant = 0xFF312540.toInt(),
        primary = 0xFFD1B8FF.toInt(),
        onPrimary = 0xFF26124A.toInt(),
        primaryContainer = 0xFF4D356E.toInt(),
        onPrimaryContainer = 0xFFEFE6FF.toInt(),
        secondaryContainer = 0xFF3D2D54.toInt(),
        onSecondaryContainer = 0xFFE7DBFF.toInt(),
        onSurface = 0xFFF3ECFF.toInt(),
        onSurfaceVariant = 0xFFC1B0D9.toInt(),
        accent = 0xFFE87CE2.toInt(),
        outline = 0xFF564073.toInt(),
      )
    } else {
      WidgetPaletteArgb(
        background = 0xFFEFE6FF.toInt(),
        surfaceVariant = 0xFFE1D0FF.toInt(),
        primary = 0xFF4D356E.toInt(),
        onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = 0xFFD1B8FF.toInt(),
        onPrimaryContainer = 0xFF221A2B.toInt(),
        secondaryContainer = 0xFFF7F2FF.toInt(),
        onSecondaryContainer = 0xFF2A1F33.toInt(),
        onSurface = 0xFF221A2B.toInt(),
        onSurfaceVariant = 0xFF5C4B75.toInt(),
        accent = 0xFFB55CE8.toInt(),
        outline = 0xFFCBB2F5.toInt(),
      )
    }

    WidgetColorPreset.SKY_NAVY -> if (darkTheme) {
      WidgetPaletteArgb(
        background = 0xFF121F33.toInt(),
        surfaceVariant = 0xFF1B2E4B.toInt(),
        primary = 0xFF99C2FF.toInt(),
        onPrimary = 0xFF0A1D38.toInt(),
        primaryContainer = 0xFF24477A.toInt(),
        onPrimaryContainer = 0xFFDCEBFF.toInt(),
        secondaryContainer = 0xFF1E375C.toInt(),
        onSecondaryContainer = 0xFFD6E6FF.toInt(),
        onSurface = 0xFFEAF2FF.toInt(),
        onSurfaceVariant = 0xFF9FB8DE.toInt(),
        accent = 0xFFF59E0B.toInt(),
        outline = 0xFF334E78.toInt(),
      )
    } else {
      WidgetPaletteArgb(
        background = 0xFFDCEBFF.toInt(),
        surfaceVariant = 0xFFC4DCFF.toInt(),
        primary = 0xFF1E447A.toInt(),
        onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = 0xFF99C2FF.toInt(),
        onPrimaryContainer = 0xFF121F33.toInt(),
        secondaryContainer = 0xFFEEF5FF.toInt(),
        onSecondaryContainer = 0xFF132238.toInt(),
        onSurface = 0xFF121F33.toInt(),
        onSurfaceVariant = 0xFF3E567A.toInt(),
        accent = 0xFFF59E0B.toInt(),
        outline = 0xFFA3C2F0.toInt(),
      )
    }

    WidgetColorPreset.NOTHING_TRITONE,
    WidgetColorPreset.DYNAMIC_MONET -> if (darkTheme) {
      WidgetPaletteArgb(
        background = 0xFF111214.toInt(),
        surfaceVariant = 0xFF1D1F23.toInt(),
        primary = 0xFFF5F6F8.toInt(),
        onPrimary = 0xFF111214.toInt(),
        primaryContainer = 0xFF26282E.toInt(),
        onPrimaryContainer = 0xFFF5F6F8.toInt(),
        secondaryContainer = 0xFF1F2126.toInt(),
        onSecondaryContainer = 0xFFD6D8DE.toInt(),
        onSurface = 0xFFF5F6F8.toInt(),
        onSurfaceVariant = 0xFF9EA2AB.toInt(),
        accent = 0xFFD71921.toInt(),
        outline = 0xFF33363F.toInt(),
      )
    } else {
      WidgetPaletteArgb(
        background = 0xFFF5F6F8.toInt(),
        surfaceVariant = 0xFFE6E7EB.toInt(),
        primary = 0xFF111214.toInt(),
        onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = 0xFFE2E4E9.toInt(),
        onPrimaryContainer = 0xFF111214.toInt(),
        secondaryContainer = 0xFFECEEF2.toInt(),
        onSecondaryContainer = 0xFF2D2F36.toInt(),
        onSurface = 0xFF111214.toInt(),
        onSurfaceVariant = 0xFF5D6069.toInt(),
        accent = 0xFFD71921.toInt(),
        outline = 0xFFD0D3DC.toInt(),
      )
    }
  }

  fun parseHexColorOrNull(hex: String): Int? = runCatching {
    val clean = hex.trim().removePrefix("#")
    when (clean.length) {
      6 -> (0xFF000000L or clean.toLong(16)).toInt()
      8 -> clean.toLong(16).toInt()
      else -> null
    }
  }.getOrNull()

  fun loadDotMatrixTypeface(context: Context): Typeface =
    runCatching { context.resources.getFont(R.font.doto_variable) }.getOrNull()
      ?: Typeface.MONOSPACE

  fun loadDisplayTypeface(
    world: WidgetWorld,
    weight: Int = 600,
    roundness: Float = 50f,
    context: Context? = null,
  ): Typeface {
    if (world == WidgetWorld.NOTHING_DOT_MATRIX && context != null) {
      val doto = loadDotMatrixTypeface(context)
      return Typeface.create(doto, weight.coerceIn(100, 900), false)
    }
    val base = when (world) {
      WidgetWorld.NOTHING_DOT_MATRIX -> Typeface.MONOSPACE
      WidgetWorld.MINIMAL_EDITORIAL -> Typeface.create("sans-serif-light", Typeface.NORMAL)
      WidgetWorld.RETRO_DECK -> Typeface.MONOSPACE
      else -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    return Typeface.create(base, weight.coerceIn(100, 900), false)
  }
}

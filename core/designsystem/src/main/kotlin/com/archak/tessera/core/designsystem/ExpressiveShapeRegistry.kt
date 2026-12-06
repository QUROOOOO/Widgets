package com.archak.tessera.core.designsystem

import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import com.archak.tessera.core.model.ExpressiveShapeId

object ExpressiveShapeRegistry {

  private val softRounding = CornerRounding(radius = 0.22f, smoothing = 0.6f)
  private val mediumRounding = CornerRounding(radius = 0.14f, smoothing = 0.5f)
  private val crispRounding = CornerRounding(radius = 0.08f, smoothing = 0.35f)

  fun polygonFor(id: ExpressiveShapeId): RoundedPolygon = when (id) {
    ExpressiveShapeId.CIRCLE -> RoundedPolygon.circle(numVertices = 16)
    ExpressiveShapeId.SQUARE -> RoundedPolygon.rectangle(width = 2f, height = 2f, rounding = softRounding)
    ExpressiveShapeId.SLANTED -> RoundedPolygon(
      vertices = floatArrayOf(-0.82f, -0.95f, 1.0f, -0.95f, 0.82f, 0.95f, -1.0f, 0.95f),
      rounding = softRounding,
    )
    ExpressiveShapeId.ARCH -> RoundedPolygon(
      vertices = floatArrayOf(-0.9f, -0.35f, 0f, -1.0f, 0.9f, -0.35f, 0.9f, 1.0f, -0.9f, 1.0f),
      rounding = CornerRounding(0.32f, 0.7f),
    )
    ExpressiveShapeId.FAN -> RoundedPolygon(
      vertices = floatArrayOf(-0.95f, -0.95f, 0.95f, -0.95f, 0.95f, 0.95f, -0.35f, 0.95f),
      rounding = CornerRounding(0.35f, 0.6f),
    )
    ExpressiveShapeId.ARROW -> RoundedPolygon(
      vertices = floatArrayOf(0f, -1.0f, 1.0f, 0f, 0.45f, 0f, 0.45f, 1.0f, -0.45f, 1.0f, -0.45f, 0f, -1.0f, 0f),
      rounding = mediumRounding,
    )
    ExpressiveShapeId.SEMI_CIRCLE -> RoundedPolygon(
      vertices = floatArrayOf(-1.0f, 0.4f, -0.7f, -0.7f, 0f, -1.0f, 0.7f, -0.7f, 1.0f, 0.4f),
      rounding = CornerRounding(0.30f, 0.7f),
    )
    ExpressiveShapeId.OVAL -> RoundedPolygon.pill(width = 2.0f, height = 1.4f)
    ExpressiveShapeId.PILL -> RoundedPolygon.pill(width = 2.0f, height = 1.0f)
    ExpressiveShapeId.TRIANGLE -> RoundedPolygon(numVertices = 3, rounding = softRounding)
    ExpressiveShapeId.DIAMOND -> RoundedPolygon(numVertices = 4, rounding = softRounding)
    ExpressiveShapeId.CLAM_SHELL -> RoundedPolygon.star(numVerticesPerRadius = 5, innerRadius = 0.78f, rounding = softRounding)
    ExpressiveShapeId.PENTAGON -> RoundedPolygon(numVertices = 5, rounding = softRounding)
    ExpressiveShapeId.GEM -> RoundedPolygon(numVertices = 6, rounding = crispRounding)
    ExpressiveShapeId.SUNNY -> RoundedPolygon.star(numVerticesPerRadius = 8, innerRadius = 0.78f, rounding = mediumRounding)
    ExpressiveShapeId.VERY_SUNNY -> RoundedPolygon.star(numVerticesPerRadius = 10, innerRadius = 0.74f, rounding = mediumRounding)
    ExpressiveShapeId.COOKIE_4 -> RoundedPolygon.star(numVerticesPerRadius = 4, innerRadius = 0.74f, rounding = softRounding)
    ExpressiveShapeId.COOKIE_6 -> RoundedPolygon.star(numVerticesPerRadius = 6, innerRadius = 0.78f, rounding = softRounding)
    ExpressiveShapeId.COOKIE_7 -> RoundedPolygon.star(numVerticesPerRadius = 7, innerRadius = 0.80f, rounding = softRounding)
    ExpressiveShapeId.COOKIE_9 -> RoundedPolygon.star(numVerticesPerRadius = 9, innerRadius = 0.82f, rounding = softRounding)
    ExpressiveShapeId.COOKIE_12 -> RoundedPolygon.star(numVerticesPerRadius = 12, innerRadius = 0.84f, rounding = mediumRounding)
    ExpressiveShapeId.GHOSTISH -> RoundedPolygon(
      vertices = floatArrayOf(-0.85f, -0.85f, 0.85f, -0.85f, 0.95f, 0.85f, 0.35f, 0.65f, 0f, 0.95f, -0.35f, 0.65f, -0.95f, 0.85f),
      rounding = softRounding,
    )
    ExpressiveShapeId.CLOVER_4 -> RoundedPolygon.star(numVerticesPerRadius = 4, innerRadius = 0.56f, rounding = CornerRounding(0.32f, 0.8f))
    ExpressiveShapeId.CLOVER_8 -> RoundedPolygon.star(numVerticesPerRadius = 8, innerRadius = 0.68f, rounding = CornerRounding(0.28f, 0.7f))
    ExpressiveShapeId.BURST -> RoundedPolygon.star(numVerticesPerRadius = 12, innerRadius = 0.62f, rounding = crispRounding)
    ExpressiveShapeId.SOFT_BURST -> RoundedPolygon.star(numVerticesPerRadius = 10, innerRadius = 0.68f, rounding = softRounding)
    ExpressiveShapeId.BOOM -> RoundedPolygon.star(numVerticesPerRadius = 15, innerRadius = 0.52f, rounding = crispRounding)
    ExpressiveShapeId.SOFT_BOOM -> RoundedPolygon.star(numVerticesPerRadius = 12, innerRadius = 0.60f, rounding = mediumRounding)
    ExpressiveShapeId.FLOWER -> RoundedPolygon.star(numVerticesPerRadius = 8, innerRadius = 0.60f, rounding = CornerRounding(0.32f, 0.7f))
    ExpressiveShapeId.PUFFY -> RoundedPolygon.star(numVerticesPerRadius = 6, innerRadius = 0.84f, rounding = CornerRounding(0.34f, 0.8f))
    ExpressiveShapeId.PUFFY_DIAMOND -> RoundedPolygon.star(numVerticesPerRadius = 4, innerRadius = 0.76f, rounding = CornerRounding(0.34f, 0.8f))
    ExpressiveShapeId.PIXEL_CIRCLE -> RoundedPolygon(numVertices = 12, rounding = crispRounding)
    ExpressiveShapeId.PIXEL_TRIANGLE -> RoundedPolygon(numVertices = 3, rounding = crispRounding)
    ExpressiveShapeId.BUN -> RoundedPolygon.pill(width = 2.0f, height = 1.6f)
    ExpressiveShapeId.HEART -> RoundedPolygon(
      vertices = floatArrayOf(0f, 0.95f, -0.95f, 0.1f, -0.85f, -0.75f, -0.2f, -0.85f, 0f, -0.45f, 0.2f, -0.85f, 0.85f, -0.75f, 0.95f, 0.1f),
      rounding = CornerRounding(0.28f, 0.6f),
    )
  }

  @Composable
  fun composeShape(id: ExpressiveShapeId): Shape = remember(id) {
    object : Shape {
      override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        return Outline.Generic(androidPath(id, size.width, size.height).asComposePath())
      }
    }
  }

  fun androidPath(
    id: ExpressiveShapeId,
    width: Float,
    height: Float,
    inset: Float = 0f,
    uniformAspect: Boolean = false,
  ): Path {
    val path = polygonFor(id).toPath(Path())
    val bounds = RectF()
    path.computeBounds(bounds, true)
    val matrix = Matrix()
    val targetW = (width - inset * 2f).coerceAtLeast(1f)
    val targetH = (height - inset * 2f).coerceAtLeast(1f)
    val rawScaleX = if (bounds.width() > 0f) targetW / bounds.width() else 1f
    val rawScaleY = if (bounds.height() > 0f) targetH / bounds.height() else 1f
    val scaleX = if (uniformAspect) minOf(rawScaleX, rawScaleY) else rawScaleX
    val scaleY = if (uniformAspect) minOf(rawScaleX, rawScaleY) else rawScaleY
    val scaledW = bounds.width() * scaleX
    val scaledH = bounds.height() * scaleY
    val offsetX = (width - scaledW) / 2f
    val offsetY = (height - scaledH) / 2f
    matrix.postTranslate(-bounds.left, -bounds.top)
    matrix.postScale(scaleX, scaleY)
    matrix.postTranslate(offsetX, offsetY)
    path.transform(matrix)
    return path
  }
}

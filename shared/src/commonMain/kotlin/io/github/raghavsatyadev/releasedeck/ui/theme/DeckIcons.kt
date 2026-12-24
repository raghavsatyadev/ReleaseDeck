package io.github.raghavsatyadev.releasedeck.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Lightweight 24dp Material Rounded vector glyphs (zero material-icons-extended bloat). */
object DeckIcons {
  val Settings by lazy { icon("Settings") {
    // Material Rounded Settings cog silhouette (distinct from theme Sun icon)
    moveTo(19.14f, 12.94f)
    curveTo(19.18f, 12.64f, 19.2f, 12.33f, 19.2f, 12f)
    curveTo(19.2f, 11.68f, 19.18f, 11.36f, 19.13f, 11.06f)
    lineTo(21.16f, 9.48f)
    curveTo(21.34f, 9.34f, 21.39f, 9.07f, 21.28f, 8.87f)
    lineTo(19.36f, 5.55f)
    curveTo(19.24f, 5.33f, 18.99f, 5.26f, 18.77f, 5.33f)
    lineTo(16.38f, 6.29f)
    curveTo(15.88f, 5.91f, 15.35f, 5.59f, 14.76f, 5.35f)
    lineTo(14.4f, 2.81f)
    curveTo(14.36f, 2.57f, 14.16f, 2.4f, 13.92f, 2.4f)
    horizontalLineTo(10.08f)
    curveTo(9.84f, 2.4f, 9.65f, 2.57f, 9.61f, 2.81f)
    lineTo(9.25f, 5.35f)
    curveTo(8.66f, 5.59f, 8.12f, 5.92f, 7.63f, 6.29f)
    lineTo(5.24f, 5.33f)
    curveTo(5.02f, 5.25f, 4.77f, 5.33f, 4.65f, 5.55f)
    lineTo(2.74f, 8.87f)
    curveTo(2.62f, 9.08f, 2.66f, 9.34f, 2.86f, 9.48f)
    lineTo(4.89f, 11.06f)
    curveTo(4.84f, 11.36f, 4.8f, 11.69f, 4.8f, 12f)
    curveTo(4.8f, 12.31f, 4.82f, 12.64f, 4.87f, 12.94f)
    lineTo(2.84f, 14.52f)
    curveTo(2.66f, 14.66f, 2.61f, 14.93f, 2.72f, 15.13f)
    lineTo(4.64f, 18.45f)
    curveTo(4.76f, 18.67f, 5.01f, 18.74f, 5.23f, 18.67f)
    lineTo(7.62f, 17.71f)
    curveTo(8.12f, 18.09f, 8.65f, 18.41f, 9.24f, 18.65f)
    lineTo(9.6f, 21.19f)
    curveTo(9.65f, 21.43f, 9.84f, 21.6f, 10.08f, 21.6f)
    horizontalLineTo(13.92f)
    curveTo(14.16f, 21.6f, 14.36f, 21.43f, 14.39f, 21.19f)
    lineTo(14.75f, 18.65f)
    curveTo(15.34f, 18.41f, 15.88f, 18.09f, 16.37f, 17.71f)
    lineTo(18.76f, 18.67f)
    curveTo(18.98f, 18.75f, 19.23f, 18.67f, 19.35f, 18.45f)
    lineTo(21.27f, 15.13f)
    curveTo(21.39f, 14.91f, 21.34f, 14.66f, 21.15f, 14.52f)
    close()
    moveTo(12f, 15.6f)
    curveTo(10.02f, 15.6f, 8.4f, 13.98f, 8.4f, 12f)
    curveTo(8.4f, 10.02f, 10.02f, 8.4f, 12f, 8.4f)
    curveTo(13.98f, 8.4f, 15.6f, 10.02f, 15.6f, 12f)
    curveTo(15.6f, 13.98f, 13.98f, 15.6f, 12f, 15.6f)
    close()
  } }
  val Warning by lazy { icon("Warning") {
    moveTo(12f, 3f); lineTo(2f, 20f); horizontalLineTo(22f); close()
    moveTo(13f, 17f); horizontalLineTo(11f); verticalLineTo(15f); horizontalLineTo(13f); close()
    moveTo(13f, 13f); horizontalLineTo(11f); verticalLineTo(9f); horizontalLineTo(13f); close()
  } }
  val Add by lazy { strokeIcon("Add") {
    moveTo(12f, 5f); verticalLineTo(19f); moveTo(5f, 12f); horizontalLineTo(19f)
  } }
  val Delete by lazy { strokeIcon("Delete") {
    moveTo(5f, 6f); horizontalLineTo(19f); moveTo(9f, 6f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(6f)
    moveTo(7f, 6f); lineTo(8f, 20f); horizontalLineTo(16f); lineTo(17f, 6f)
  } }
  val Refresh by lazy { strokeIcon("Refresh") {
    moveTo(19f, 12f); curveTo(19f, 15.87f, 15.87f, 19f, 12f, 19f); curveTo(8.13f, 19f, 5f, 15.87f, 5f, 12f)
    curveTo(5f, 8.13f, 8.13f, 5f, 12f, 5f); curveTo(14.5f, 5f, 16.7f, 6.3f, 17.9f, 8.2f)
    moveTo(18f, 4f); verticalLineTo(8.5f); horizontalLineTo(13.5f)
  } }
  val AutoAwesome by lazy { icon("AutoAwesome") {
    moveTo(12f, 2f); lineTo(14.2f, 8.8f); lineTo(21f, 11f); lineTo(14.2f, 13.2f)
    lineTo(12f, 20f); lineTo(9.8f, 13.2f); lineTo(3f, 11f); lineTo(9.8f, 8.8f); close()
  } }
  val CheckCircle by lazy { strokeIcon("CheckCircle") {
    moveTo(12f, 3f); curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f); curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
    curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f); curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f); close()
    moveTo(8f, 12.2f); lineTo(10.8f, 15f); lineTo(16.2f, 9.5f)
  } }
  val Download by lazy { strokeIcon("Download") {
    moveTo(12f, 4f); verticalLineTo(15f); moveTo(7.5f, 10.5f); lineTo(12f, 15f); lineTo(16.5f, 10.5f)
    moveTo(5f, 19f); horizontalLineTo(19f)
  } }
  val History by lazy { strokeIcon("History") {
    moveTo(12f, 5f); curveTo(15.87f, 5f, 19f, 8.13f, 19f, 12f); curveTo(19f, 15.87f, 15.87f, 19f, 12f, 19f)
    curveTo(8.5f, 19f, 5.6f, 16.4f, 5.1f, 13f)
    moveTo(5f, 7f); verticalLineTo(11f); horizontalLineTo(9f)
    moveTo(12f, 8.5f); verticalLineTo(12f); lineTo(14.8f, 13.8f)
  } }
  val Star by lazy { icon("Star") {
    moveTo(12f, 2.5f); lineTo(14.9f, 8.5f); lineTo(21.5f, 9.4f); lineTo(16.7f, 14f)
    lineTo(17.9f, 20.5f); lineTo(12f, 17.3f); lineTo(6.1f, 20.5f); lineTo(7.3f, 14f)
    lineTo(2.5f, 9.4f); lineTo(9.1f, 8.5f); close()
  } }
  val PlayCircle by lazy { strokeIcon("PlayCircle") {
    moveTo(12f, 3f); curveTo(16.97f, 3f, 21f, 7.03f, 21f, 12f); curveTo(21f, 16.97f, 16.97f, 21f, 12f, 21f)
    curveTo(7.03f, 21f, 3f, 16.97f, 3f, 12f); curveTo(3f, 7.03f, 7.03f, 3f, 12f, 3f); close()
    moveTo(10f, 8.5f); lineTo(16f, 12f); lineTo(10f, 15.5f); close()
  } }
  val Back by lazy { strokeIcon("Back") { moveTo(20f, 12f); lineTo(4f, 12f); moveTo(11f, 5f); lineTo(4f, 12f); lineTo(11f, 19f) } }
  val Close by lazy { strokeIcon("Close") { moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f) } }
  val Search by lazy {
    strokeIcon("Search") {
      moveTo(17f, 10.5f); arcTo(6.5f, 6.5f, 0f, true, true, 4f, 10.5f); arcTo(6.5f, 6.5f, 0f, true, true, 17f, 10.5f); close()
      moveTo(15.2f, 15.2f); lineTo(20.5f, 20.5f)
    }
  }
  val Edit by lazy {
    strokeIcon("Edit") {
      moveTo(4f, 20f); lineTo(4.8f, 16f); lineTo(16.2f, 4.6f); lineTo(19.4f, 7.8f); lineTo(8f, 19.2f); close()
      moveTo(13.8f, 7f); lineTo(17f, 10.2f)
    }
  }
  val Folder by lazy {
    strokeIcon("Folder") {
      moveTo(3.5f, 18.5f); lineTo(3.5f, 5.5f); lineTo(9.5f, 5.5f); lineTo(11.5f, 8f); lineTo(20.5f, 8f); lineTo(20.5f, 18.5f); close()
    }
  }
  val Key by lazy {
    strokeIcon("Key") {
      moveTo(11.5f, 15.5f); arcTo(4f, 4f, 0f, true, true, 3.5f, 15.5f); arcTo(4f, 4f, 0f, true, true, 11.5f, 15.5f); close()
      moveTo(10.4f, 12.6f); lineTo(19f, 4f); moveTo(16f, 7f); lineTo(19f, 10f)
    }
  }
  val Code by lazy {
    strokeIcon("Code") {
      moveTo(8f, 6.5f); lineTo(2.5f, 12f); lineTo(8f, 17.5f); moveTo(16f, 6.5f); lineTo(21.5f, 12f); lineTo(16f, 17.5f)
    }
  }
  val Skip by lazy { strokeIcon("Skip") { moveTo(6f, 5.5f); lineTo(15f, 12f); lineTo(6f, 18.5f); close(); moveTo(18.5f, 5.5f); lineTo(18.5f, 18.5f) } }
  val Apps by lazy {
    strokeIcon("Apps") {
      moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
      moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
      moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
      moveTo(17f, 14f); lineTo(17f, 20f); moveTo(14f, 17f); lineTo(20f, 17f)
    }
  }

  private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
      path(fill = SolidColor(Color.Black), pathBuilder = block)
    }.build()

  private fun strokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
      path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = block,
      )
    }.build()
}

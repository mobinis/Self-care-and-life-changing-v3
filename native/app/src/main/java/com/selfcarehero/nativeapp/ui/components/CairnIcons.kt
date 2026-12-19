package com.selfcarehero.nativeapp.ui.components

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.ui.theme.InkEmberLightText

/**
 * Crisp 24dp Lucide-style outlined vector icons (1.75f stroke, Round cap & join)
 * matching Web Preview icon geometry cleanly across all native Cairn screens.
 */
object CairnIcons {
    private val StrokePaint = SolidColor(InkEmberLightText)

    private fun lucideIcon(
        name: String,
        strokeWidth: Float = 1.75f,
        block: androidx.compose.ui.graphics.vector.ImageVector.Builder.(SolidColor, Float) -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        block(StrokePaint, strokeWidth)
    }.build()

    val CalendarCheck: ImageVector by lazy {
        lucideIcon("CalendarCheck") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 2f); verticalLineTo(6f)
                moveTo(16f, 2f); verticalLineTo(6f)
                moveTo(5f, 4f); horizontalLineTo(19f)
                curveTo(20.1f, 4f, 21f, 4.9f, 21f, 6f); verticalLineTo(20f)
                curveTo(21f, 21.1f, 20.1f, 22f, 19f, 22f); horizontalLineTo(5f)
                curveTo(3.9f, 22f, 3f, 21.1f, 3f, 20f); verticalLineTo(6f)
                curveTo(3f, 4.9f, 3.9f, 4f, 5f, 4f); close()
                moveTo(3f, 10f); horizontalLineTo(21f)
                moveTo(9f, 16f); lineTo(11f, 18f); lineTo(15f, 14f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        lucideIcon("Calendar") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8f, 2f); verticalLineTo(6f)
                moveTo(16f, 2f); verticalLineTo(6f)
                moveTo(5f, 4f); horizontalLineTo(19f)
                curveTo(20.1f, 4f, 21f, 4.9f, 21f, 6f); verticalLineTo(20f)
                curveTo(21f, 21.1f, 20.1f, 22f, 19f, 22f); horizontalLineTo(5f)
                curveTo(3.9f, 22f, 3f, 21.1f, 3f, 20f); verticalLineTo(6f)
                curveTo(3f, 4.9f, 3.9f, 4f, 5f, 4f); close()
                moveTo(3f, 10f); horizontalLineTo(21f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        lucideIcon("Clock") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f)
                arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 2f, 12f)
                arcTo(10f, 10f, 0f, isMoreThanHalf = true, isPositiveArc = true, 22f, 12f)
                close()
                moveTo(12f, 6f); verticalLineTo(12f); lineTo(16f, 14f)
            }
        }
    }

    val Sprout: ImageVector by lazy {
        lucideIcon("Sprout") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 20f); horizontalLineTo(17f)
                moveTo(10f, 20f); curveTo(15.5f, 17.5f, 10.8f, 13.6f, 13f, 10f)
                moveTo(9.5f, 9.4f)
                curveTo(10.6f, 10.2f, 10.3f, 12.1f, 9f, 13f)
                curveTo(7.4f, 13.9f, 5.2f, 13.1f, 4.1f, 11.7f)
                curveTo(3.3f, 10.7f, 3.4f, 8.7f, 3.3f, 7.6f)
                curveTo(5.7f, 7.5f, 8.3f, 8.5f, 9.5f, 9.4f); close()
                moveTo(14.1f, 6f)
                curveTo(13.1f, 6.8f, 13.4f, 8.8f, 14.5f, 9.7f)
                curveTo(16f, 10.8f, 18.5f, 10f, 19.6f, 8.5f)
                curveTo(20.4f, 7.4f, 20.5f, 5.4f, 20.6f, 4.3f)
                curveTo(18f, 4.2f, 15.3f, 5.1f, 14.1f, 6f); close()
            }
        }
    }

    val BarChart3: ImageVector by lazy {
        lucideIcon("BarChart3") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 3f); verticalLineTo(21f); horizontalLineTo(21f)
                moveTo(18f, 17f); verticalLineTo(9f)
                moveTo(13f, 17f); verticalLineTo(5f)
                moveTo(8f, 17f); verticalLineTo(14f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        lucideIcon("Plus", 2.0f) { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(5f, 12f); horizontalLineTo(19f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        lucideIcon("Shield") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 13f)
                curveTo(20f, 18f, 16.5f, 20.5f, 12.3f, 21.9f)
                curveTo(12.1f, 22f, 11.9f, 22f, 11.7f, 21.9f)
                curveTo(7.5f, 20.5f, 4f, 18f, 4f, 13f)
                verticalLineTo(6f)
                curveTo(4f, 5.5f, 4.4f, 5f, 5f, 5f)
                curveTo(7f, 5f, 9.5f, 3.8f, 11.2f, 2.3f)
                curveTo(11.7f, 1.9f, 12.3f, 1.9f, 12.8f, 2.3f)
                curveTo(14.5f, 3.8f, 17f, 5f, 19f, 5f)
                curveTo(19.6f, 5f, 20f, 5.5f, 20f, 6f)
                verticalLineTo(13f); close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        lucideIcon("Bell") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 8f)
                curveTo(6f, 4.7f, 8.7f, 2f, 12f, 2f)
                curveTo(15.3f, 2f, 18f, 4.7f, 18f, 8f)
                curveTo(18f, 15f, 21f, 17f, 21f, 17f)
                horizontalLineTo(3f)
                curveTo(3f, 17f, 6f, 15f, 6f, 8f)
                close()
                moveTo(10.3f, 21f)
                curveTo(10.7f, 21.6f, 11.3f, 22f, 12f, 22f)
                curveTo(12.7f, 22f, 13.3f, 21.6f, 13.7f, 21f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        lucideIcon("Moon") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f)
                curveTo(10.2f, 4.8f, 9.5f, 7.6f, 10.5f, 10.2f)
                curveTo(11.5f, 12.8f, 14f, 14.5f, 16.8f, 14.5f)
                curveTo(18.3f, 14.5f, 19.8f, 14f, 21f, 13f)
                curveTo(20.5f, 17.5f, 16.7f, 21f, 12f, 21f)
                curveTo(7f, 21f, 3f, 17f, 3f, 12f)
                curveTo(3f, 7.3f, 6.5f, 3.5f, 11f, 3f); close()
            }
        }
    }

    val Sun: ImageVector by lazy {
        lucideIcon("Sun") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16f, 12f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 8f, 12f)
                arcTo(4f, 4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 16f, 12f)
                close()
                moveTo(12f, 2f); verticalLineTo(4f)
                moveTo(12f, 20f); verticalLineTo(22f)
                moveTo(4.93f, 4.93f); lineTo(6.34f, 6.34f)
                moveTo(17.66f, 17.66f); lineTo(19.07f, 19.07f)
                moveTo(2f, 12f); horizontalLineTo(4f)
                moveTo(20f, 12f); horizontalLineTo(22f)
                moveTo(6.34f, 17.66f); lineTo(4.93f, 19.07f)
                moveTo(19.07f, 4.93f); lineTo(17.66f, 6.34f)
            }
        }
    }

    val MoreHorizontal: ImageVector by lazy {
        lucideIcon("MoreHorizontal") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(13f, 12f); arcTo(1f, 1f, 0f, true, true, 11f, 12f); arcTo(1f, 1f, 0f, true, true, 13f, 12f); close()
                moveTo(20f, 12f); arcTo(1f, 1f, 0f, true, true, 18f, 12f); arcTo(1f, 1f, 0f, true, true, 20f, 12f); close()
                moveTo(6f, 12f); arcTo(1f, 1f, 0f, true, true, 4f, 12f); arcTo(1f, 1f, 0f, true, true, 6f, 12f); close()
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        lucideIcon("ChevronLeft") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 18f); lineTo(9f, 12f); lineTo(15f, 6f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        lucideIcon("ChevronRight") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 18f); lineTo(15f, 12f); lineTo(9f, 6f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lucideIcon("ChevronDown") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        lucideIcon("ChevronUp") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 15f); lineTo(12f, 9f); lineTo(6f, 15f)
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        lucideIcon("ArrowRight") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12f); horizontalLineTo(19f)
                moveTo(12f, 5f); lineTo(19f, 12f); lineTo(12f, 19f)
            }
        }
    }

    val X: ImageVector by lazy {
        lucideIcon("X") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 6f); lineTo(6f, 18f)
                moveTo(6f, 6f); lineTo(18f, 18f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lucideIcon("Check", 2.0f) { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 6f); lineTo(9f, 17f); lineTo(4f, 12f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        lucideIcon("Settings") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 12f); arcTo(3f, 3f, 0f, true, true, 9f, 12f); arcTo(3f, 3f, 0f, true, true, 15f, 12f); close()
                moveTo(12f, 2f); verticalLineTo(4.5f)
                moveTo(12f, 19.5f); verticalLineTo(22f)
                moveTo(4.93f, 4.93f); lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f); lineTo(19.07f, 19.07f)
                moveTo(2f, 12f); horizontalLineTo(4.5f)
                moveTo(19.5f, 12f); horizontalLineTo(22f)
                moveTo(6.7f, 17.3f); lineTo(4.93f, 19.07f)
                moveTo(19.07f, 4.93f); lineTo(17.3f, 6.7f)
            }
        }
    }

    val SlidersHorizontal: ImageVector by lazy {
        lucideIcon("SlidersHorizontal") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 4f); horizontalLineTo(14f)
                moveTo(10f, 4f); horizontalLineTo(3f)
                moveTo(21f, 12f); horizontalLineTo(12f)
                moveTo(8f, 12f); horizontalLineTo(3f)
                moveTo(21f, 20f); horizontalLineTo(16f)
                moveTo(12f, 20f); horizontalLineTo(3f)
                moveTo(14f, 2f); verticalLineTo(6f)
                moveTo(8f, 10f); verticalLineTo(14f)
                moveTo(16f, 18f); verticalLineTo(22f)
            }
        }
    }

    val Wind: ImageVector by lazy {
        lucideIcon("Wind") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12.8f, 19.6f); curveTo(14.3f, 21f, 16.5f, 20.5f, 17.2f, 18.8f); curveTo(17.8f, 17.2f, 16.6f, 15.5f, 15f, 15.5f); horizontalLineTo(2f)
                moveTo(17.7f, 7.7f); curveTo(18.6f, 6.4f, 18f, 4.6f, 16.5f, 4.1f); curveTo(15f, 3.6f, 13.4f, 4.6f, 13.4f, 6.2f)
                moveTo(9.6f, 4.6f); curveTo(10.9f, 3.5f, 13f, 4.2f, 13.3f, 6f); curveTo(13.6f, 7.6f, 12.3f, 9f, 10.6f, 9f); horizontalLineTo(2f)
                moveTo(19f, 12f); horizontalLineTo(2f)
            }
        }
    }

    val Waves: ImageVector by lazy {
        lucideIcon("Waves") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 6f); curveTo(2.6f, 6.5f, 3.2f, 7f, 4.5f, 7f); curveTo(7f, 7f, 7f, 5f, 9.5f, 5f); curveTo(12f, 5f, 12f, 7f, 14.5f, 7f); curveTo(17f, 7f, 17f, 5f, 19.5f, 5f); curveTo(20.8f, 5f, 21.4f, 5.5f, 22f, 6f)
                moveTo(2f, 12f); curveTo(2.6f, 12.5f, 3.2f, 13f, 4.5f, 13f); curveTo(7f, 13f, 7f, 11f, 9.5f, 11f); curveTo(12f, 11f, 12f, 13f, 14.5f, 13f); curveTo(17f, 13f, 17f, 11f, 19.5f, 11f); curveTo(20.8f, 11f, 21.4f, 11.5f, 22f, 12f)
                moveTo(2f, 18f); curveTo(2.6f, 18.5f, 3.2f, 19f, 4.5f, 19f); curveTo(7f, 19f, 7f, 17f, 9.5f, 17f); curveTo(12f, 17f, 12f, 19f, 14.5f, 19f); curveTo(17f, 19f, 17f, 17f, 19.5f, 17f); curveTo(20.8f, 17f, 21.4f, 17.5f, 22f, 18f)
            }
        }
    }

    val Bot: ImageVector by lazy {
        lucideIcon("Bot") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 8f); verticalLineTo(4f); horizontalLineTo(8f)
                moveTo(6f, 8f); horizontalLineTo(18f); curveTo(19.1f, 8f, 20f, 8.9f, 20f, 10f); verticalLineTo(18f); curveTo(20f, 19.1f, 19.1f, 20f, 18f, 20f); horizontalLineTo(6f); curveTo(4.9f, 20f, 4f, 19.1f, 4f, 18f); verticalLineTo(10f); curveTo(4f, 8.9f, 4.9f, 8f, 6f, 8f); close()
                moveTo(2f, 14f); horizontalLineTo(4f)
                moveTo(20f, 14f); horizontalLineTo(22f)
                moveTo(15f, 13f); verticalLineTo(15f)
                moveTo(9f, 13f); verticalLineTo(15f)
            }
        }
    }

    val Smartphone: ImageVector by lazy {
        lucideIcon("Smartphone") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7f, 2f); horizontalLineTo(17f); curveTo(18.1f, 2f, 19f, 2.9f, 19f, 4f); verticalLineTo(20f); curveTo(19f, 21.1f, 18.1f, 22f, 17f, 22f); horizontalLineTo(7f); curveTo(5.9f, 22f, 5f, 21.1f, 5f, 20f); verticalLineTo(4f); curveTo(5f, 2.9f, 5.9f, 2f, 7f, 2f); close()
                moveTo(12f, 18f); horizontalLineTo(12.01f)
            }
        }
    }

    val Layers: ImageVector by lazy {
        lucideIcon("Layers") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2f); lineTo(2f, 7f); lineTo(12f, 12f); lineTo(22f, 7f); close()
                moveTo(2f, 12f); lineTo(12f, 17f); lineTo(22f, 12f)
                moveTo(2f, 17f); lineTo(12f, 22f); lineTo(22f, 17f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        lucideIcon("Lock") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 11f); horizontalLineTo(19f); curveTo(20.1f, 11f, 21f, 11.9f, 21f, 13f); verticalLineTo(20f); curveTo(21f, 21.1f, 20.1f, 22f, 19f, 22f); horizontalLineTo(5f); curveTo(3.9f, 22f, 3f, 21.1f, 3f, 20f); verticalLineTo(13f); curveTo(3f, 11.9f, 3.9f, 11f, 5f, 11f); close()
                moveTo(7f, 11f); verticalLineTo(7f); curveTo(7f, 4.2f, 9.2f, 2f, 12f, 2f); curveTo(14.8f, 2f, 17f, 4.2f, 17f, 7f); verticalLineTo(11f)
            }
        }
    }

    val Timer: ImageVector by lazy {
        lucideIcon("Timer") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10f, 2f); horizontalLineTo(14f)
                moveTo(12f, 14f); lineTo(15f, 11f)
                moveTo(20f, 14f); arcTo(8f, 8f, 0f, true, true, 4f, 14f); arcTo(8f, 8f, 0f, true, true, 20f, 14f); close()
            }
        }
    }

    val Dumbbell: ImageVector by lazy {
        lucideIcon("Dumbbell") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14.4f, 14.4f); lineTo(9.6f, 9.6f)
                moveTo(18.6f, 21.4f); lineTo(21.4f, 18.6f)
                moveTo(2.6f, 5.4f); lineTo(5.4f, 2.6f)
                moveTo(14.5f, 18.5f); lineTo(18.5f, 14.5f)
                moveTo(5.5f, 9.5f); lineTo(9.5f, 5.5f)
                moveTo(16f, 20f); lineTo(20f, 16f)
                moveTo(4f, 8f); lineTo(8f, 4f)
            }
        }
    }

    val BookOpen: ImageVector by lazy {
        lucideIcon("BookOpen") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 7f); verticalLineTo(21f)
                moveTo(3f, 18f); curveTo(3f, 18.5f, 3.5f, 19f, 4f, 19f); horizontalLineTo(9f); curveTo(10.7f, 19f, 12f, 20f, 12f, 21f); curveTo(12f, 20f, 13.3f, 19f, 15f, 19f); horizontalLineTo(20f); curveTo(20.5f, 19f, 21f, 18.5f, 21f, 18f); verticalLineTo(6f); curveTo(21f, 5.5f, 20.5f, 5f, 20f, 5f); horizontalLineTo(15f); curveTo(13.3f, 5f, 12f, 6.2f, 12f, 7.5f); curveTo(12f, 6.2f, 10.7f, 5f, 9f, 5f); horizontalLineTo(4f); curveTo(3.5f, 5f, 3f, 5.5f, 3f, 6f); close()
            }
        }
    }

    val Puzzle: ImageVector by lazy {
        lucideIcon("Puzzle") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19.4f, 12.9f); horizontalLineTo(17f); verticalLineTo(7f); curveTo(17f, 6.4f, 16.6f, 6f, 16f, 6f); horizontalLineTo(10.5f); verticalLineTo(4.2f); curveTo(10.5f, 3f, 9.6f, 2f, 8.5f, 2f); curveTo(7.4f, 2f, 6.5f, 3f, 6.5f, 4.2f); verticalLineTo(6f); horizontalLineTo(4f); curveTo(3.4f, 6f, 3f, 6.4f, 3f, 7f); verticalLineTo(11.5f); horizontalLineTo(4.8f); curveTo(6f, 11.5f, 7f, 12.4f, 7f, 13.5f); curveTo(7f, 14.6f, 6f, 15.5f, 4.8f, 15.5f); horizontalLineTo(3f); verticalLineTo(20f); curveTo(3f, 20.6f, 3.4f, 21f, 4f, 21f); horizontalLineTo(16f); curveTo(16.6f, 21f, 17f, 20.6f, 17f, 20f); verticalLineTo(17.2f); horizontalLineTo(19.4f); curveTo(20.6f, 17.2f, 21.5f, 16.2f, 21.5f, 15.1f); curveTo(21.5f, 13.9f, 20.6f, 12.9f, 19.4f, 12.9f); close()
            }
        }
    }

    val Download: ImageVector by lazy {
        lucideIcon("Download") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 15f); verticalLineTo(19f); curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f); horizontalLineTo(5f); curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f); verticalLineTo(15f)
                moveTo(7f, 10f); lineTo(12f, 15f); lineTo(17f, 10f)
                moveTo(12f, 15f); verticalLineTo(3f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        lucideIcon("Flame") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8.5f, 14.5f); curveTo(8.5f, 11f, 10.5f, 9f, 12f, 7f); curveTo(13.5f, 9f, 15.5f, 11f, 15.5f, 14.5f); curveTo(15.5f, 16.4f, 13.9f, 18f, 12f, 18f); curveTo(10.1f, 18f, 8.5f, 16.4f, 8.5f, 14.5f); close()
                moveTo(12f, 2f); curveTo(16f, 5.5f, 19f, 9.5f, 19f, 14f); curveTo(19f, 18.4f, 15.9f, 22f, 12f, 22f); curveTo(8.1f, 22f, 5f, 18.4f, 5f, 14f); curveTo(5f, 10.5f, 7f, 7f, 9f, 5f); curveTo(9.3f, 6.2f, 10f, 7f, 10.5f, 7f); curveTo(10.8f, 4.5f, 11.5f, 3f, 12f, 2f); close()
            }
        }
    }

    val Brain: ImageVector by lazy {
        lucideIcon("Brain") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 5f); curveTo(12f, 3.3f, 10.7f, 2f, 9f, 2f); curveTo(7.4f, 2f, 6.1f, 3.2f, 6f, 4.8f); curveTo(4.3f, 5.3f, 3f, 6.9f, 3f, 8.8f); curveTo(3f, 10f, 3.5f, 11.1f, 4.3f, 11.9f); curveTo(3.5f, 12.7f, 3f, 13.8f, 3f, 15f); curveTo(3f, 17.5f, 5f, 19.5f, 7.5f, 19.5f); curveTo(8.3f, 21f, 10f, 22f, 12f, 22f); verticalLineTo(5f)
                moveTo(12f, 5f); curveTo(12f, 3.3f, 13.3f, 2f, 15f, 2f); curveTo(16.6f, 2f, 17.9f, 3.2f, 18f, 4.8f); curveTo(19.7f, 5.3f, 21f, 6.9f, 21f, 8.8f); curveTo(21f, 10f, 20.5f, 11.1f, 19.7f, 11.9f); curveTo(20.5f, 12.7f, 21f, 13.8f, 21f, 15f); curveTo(21f, 17.5f, 19f, 19.5f, 16.5f, 19.5f); curveTo(15.7f, 21f, 14f, 22f, 12f, 22f)
            }
        }
    }

    val Compass: ImageVector by lazy {
        lucideIcon("Compass") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); arcTo(10f, 10f, 0f, true, true, 2f, 12f); arcTo(10f, 10f, 0f, true, true, 22f, 12f); close()
                moveTo(16.2f, 7.8f); lineTo(14.1f, 14.1f); lineTo(7.8f, 16.2f); lineTo(9.9f, 9.9f); close()
            }
        }
    }

    val Target: ImageVector by lazy {
        lucideIcon("Target") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); arcTo(10f, 10f, 0f, true, true, 2f, 12f); arcTo(10f, 10f, 0f, true, true, 22f, 12f); close()
                moveTo(18f, 12f); arcTo(6f, 6f, 0f, true, true, 6f, 12f); arcTo(6f, 6f, 0f, true, true, 18f, 12f); close()
                moveTo(14f, 12f); arcTo(2f, 2f, 0f, true, true, 10f, 12f); arcTo(2f, 2f, 0f, true, true, 14f, 12f); close()
            }
        }
    }

    val Lightbulb: ImageVector by lazy {
        lucideIcon("Lightbulb") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 14f); curveTo(15.2f, 13f, 15.7f, 12.3f, 16.5f, 11.5f); curveTo(17.5f, 10.6f, 18f, 9.4f, 18f, 8f); curveTo(18f, 4.7f, 15.3f, 2f, 12f, 2f); curveTo(8.7f, 2f, 6f, 4.7f, 6f, 8f); curveTo(6f, 9.4f, 6.5f, 10.6f, 7.5f, 11.5f); curveTo(8.3f, 12.3f, 8.8f, 13f, 9f, 14f); close()
                moveTo(9f, 18f); horizontalLineTo(15f)
                moveTo(10f, 22f); horizontalLineTo(14f)
            }
        }
    }

    val TrendingUp: ImageVector by lazy {
        lucideIcon("TrendingUp") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 7f); lineTo(13.5f, 15.5f); lineTo(8.5f, 10.5f); lineTo(2f, 17f)
                moveTo(16f, 7f); horizontalLineTo(22f); verticalLineTo(13f)
            }
        }
    }

    val Play: ImageVector by lazy {
        lucideIcon("Play") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 3f); lineTo(20f, 12f); lineTo(6f, 21f); close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        lucideIcon("Pause") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 4f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(6f); close()
                moveTo(14f, 4f); horizontalLineTo(18f); verticalLineTo(20f); horizontalLineTo(14f); close()
            }
        }
    }

    val Square: ImageVector by lazy {
        lucideIcon("Square") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 3f); horizontalLineTo(19f); curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f); verticalLineTo(19f); curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f); horizontalLineTo(5f); curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f); verticalLineTo(5f); curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f); close()
            }
        }
    }

    val RefreshCw: ImageVector by lazy {
        lucideIcon("RefreshCw") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 12f); curveTo(3f, 7f, 7f, 3f, 12f, 3f); curveTo(15.2f, 3f, 18f, 4.7f, 19.6f, 7.2f); lineTo(21f, 9f)
                moveTo(21f, 3f); verticalLineTo(9f); horizontalLineTo(15f)
                moveTo(21f, 12f); curveTo(21f, 17f, 17f, 21f, 12f, 21f); curveTo(8.8f, 21f, 6f, 19.3f, 4.4f, 16.8f); lineTo(3f, 15f)
                moveTo(3f, 21f); verticalLineTo(15f); horizontalLineTo(9f)
            }
        }
    }

    val Heart: ImageVector by lazy {
        lucideIcon("Heart") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 14f); curveTo(20.5f, 12.5f, 22f, 10.7f, 22f, 8.5f); curveTo(22f, 5.5f, 19.5f, 3f, 16.5f, 3f); curveTo(14.7f, 3f, 13.1f, 3.9f, 12f, 5.1f); curveTo(10.9f, 3.9f, 9.3f, 3f, 7.5f, 3f); curveTo(4.5f, 3f, 2f, 5.5f, 2f, 8.5f); curveTo(2f, 10.7f, 3.5f, 12.5f, 5f, 14f); lineTo(12f, 21f); close()
            }
        }
    }

    val Award: ImageVector by lazy {
        lucideIcon("Award") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 8f); arcTo(6f, 6f, 0f, true, true, 6f, 8f); arcTo(6f, 6f, 0f, true, true, 18f, 8f); close()
                moveTo(15.5f, 12.9f); lineTo(17f, 22f); lineTo(12f, 19f); lineTo(7f, 22f); lineTo(8.5f, 12.9f)
            }
        }
    }

    val Trash2: ImageVector by lazy {
        lucideIcon("Trash2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 6f); horizontalLineTo(21f)
                moveTo(19f, 6f); verticalLineTo(20f); curveTo(19f, 21f, 18f, 22f, 17f, 22f); horizontalLineTo(7f); curveTo(6f, 22f, 5f, 21f, 5f, 20f); verticalLineTo(6f)
                moveTo(8f, 6f); verticalLineTo(4f); curveTo(8f, 3f, 9f, 2f, 10f, 2f); horizontalLineTo(14f); curveTo(15f, 2f, 16f, 3f, 16f, 4f); verticalLineTo(6f)
                moveTo(10f, 11f); verticalLineTo(17f)
                moveTo(14f, 11f); verticalLineTo(17f)
            }
        }
    }

    val Edit3: ImageVector by lazy {
        lucideIcon("Edit3") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 20f); horizontalLineTo(21f)
                moveTo(16.5f, 3.5f); curveTo(17.3f, 2.7f, 18.7f, 2.7f, 19.5f, 3.5f); curveTo(20.3f, 4.3f, 20.3f, 5.7f, 19.5f, 6.5f); lineTo(7f, 19f); lineTo(3f, 20f); lineTo(4f, 16f); close()
            }
        }
    }

    val AlertTriangle: ImageVector by lazy {
        lucideIcon("AlertTriangle") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10.3f, 3.9f); lineTo(1.8f, 18f); curveTo(1.4f, 18.8f, 2f, 20f, 3f, 20f); horizontalLineTo(21f); curveTo(22f, 20f, 22.6f, 18.8f, 22.2f, 18f); lineTo(13.7f, 3.9f); curveTo(13.3f, 3.1f, 12.7f, 3f, 12f, 3f); curveTo(11.3f, 3f, 10.7f, 3.1f, 10.3f, 3.9f); close()
                moveTo(12f, 9f); verticalLineTo(13f)
                moveTo(12f, 17f); horizontalLineTo(12.01f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        lucideIcon("Copy") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10f, 8f); horizontalLineTo(20f); curveTo(21.1f, 8f, 22f, 8.9f, 22f, 10f); verticalLineTo(20f); curveTo(22f, 21.1f, 21.1f, 22f, 20f, 22f); horizontalLineTo(10f); curveTo(8.9f, 22f, 8f, 21.1f, 8f, 20f); verticalLineTo(10f); curveTo(8f, 8.9f, 8.9f, 8f, 10f, 8f); close()
                moveTo(4f, 16f); curveTo(2.9f, 16f, 2f, 15.1f, 2f, 14f); verticalLineTo(4f); curveTo(2f, 2.9f, 2.9f, 2f, 4f, 2f); horizontalLineTo(14f); curveTo(15.1f, 2f, 16f, 2.9f, 16f, 4f)
            }
        }
    }

    val Share2: ImageVector by lazy {
        lucideIcon("Share2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 5f); arcTo(3f, 3f, 0f, true, true, 15f, 5f); arcTo(3f, 3f, 0f, true, true, 21f, 5f); close()
                moveTo(9f, 12f); arcTo(3f, 3f, 0f, true, true, 3f, 12f); arcTo(3f, 3f, 0f, true, true, 9f, 12f); close()
                moveTo(21f, 19f); arcTo(3f, 3f, 0f, true, true, 15f, 19f); arcTo(3f, 3f, 0f, true, true, 21f, 19f); close()
                moveTo(8.6f, 13.5f); lineTo(15.4f, 17.5f)
                moveTo(15.4f, 6.5f); lineTo(8.6f, 10.5f)
            }
        }
    }

    val Database: ImageVector by lazy {
        lucideIcon("Database") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 5f); arcTo(9f, 3f, 0f, true, true, 3f, 5f); arcTo(9f, 3f, 0f, true, true, 21f, 5f); close()
                moveTo(3f, 5f); verticalLineTo(19f); curveTo(3f, 20.7f, 7f, 22f, 12f, 22f); curveTo(17f, 22f, 21f, 20.7f, 21f, 19f); verticalLineTo(5f)
                moveTo(3f, 12f); curveTo(3f, 13.7f, 7f, 15f, 12f, 15f); curveTo(17f, 15f, 21f, 13.7f, 21f, 12f)
            }
        }
    }

    val Search: ImageVector by lazy {
        lucideIcon("Search") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 11f); arcTo(8f, 8f, 0f, true, true, 3f, 11f); arcTo(8f, 8f, 0f, true, true, 19f, 11f); close()
                moveTo(21f, 21f); lineTo(16.65f, 16.65f)
            }
        }
    }

    val Activity: ImageVector by lazy {
        lucideIcon("Activity") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); horizontalLineTo(18f); lineTo(15f, 21f); lineTo(9f, 3f); lineTo(6f, 12f); horizontalLineTo(2f)
            }
        }
    }

    val Zap: ImageVector by lazy {
        lucideIcon("Zap") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(13f, 2f); lineTo(3f, 14f); horizontalLineTo(12f); lineTo(11f, 22f); lineTo(21f, 10f); horizontalLineTo(12f); close()
            }
        }
    }

    val Delete: ImageVector by lazy {
        lucideIcon("Delete") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(10f, 5f); lineTo(3f, 12f); lineTo(10f, 19f)
                horizontalLineTo(20f); curveTo(21.1f, 19f, 22f, 18.1f, 22f, 17f)
                verticalLineTo(7f); curveTo(22f, 5.9f, 21.1f, 5f, 20f, 5f); close()
                moveTo(18f, 9f); lineTo(12f, 15f)
                moveTo(12f, 9f); lineTo(18f, 15f)
            }
        }
    }

    val Fingerprint: ImageVector by lazy {
        lucideIcon("Fingerprint") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 10f); curveTo(10.9f, 10f, 10f, 10.9f, 10f, 12f); verticalLineTo(15f); curveTo(10f, 17.5f, 11f, 20f, 13f, 21.5f)
                moveTo(14f, 14f); curveTo(14f, 16.5f, 15f, 18.5f, 17f, 20f)
                moveTo(6f, 15f); verticalLineTo(12f); curveTo(6f, 8.7f, 8.7f, 6f, 12f, 6f); curveTo(15.3f, 6f, 18f, 8.7f, 18f, 12f); verticalLineTo(14f)
                moveTo(2f, 12f); curveTo(2f, 6.5f, 6.5f, 2f, 12f, 2f); curveTo(17.5f, 2f, 22f, 6.5f, 22f, 12f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        lucideIcon("Minus", 2.0f) { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12f); horizontalLineTo(19f)
            }
        }
    }

    val SkipNext: ImageVector by lazy {
        lucideIcon("SkipNext") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 4f); lineTo(15f, 12f); lineTo(5f, 20f); close()
                moveTo(19f, 5f); verticalLineTo(19f)
            }
        }
    }

    val CheckCircle2: ImageVector by lazy {
        lucideIcon("CheckCircle2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); arcTo(10f, 10f, 0f, true, true, 2f, 12f); arcTo(10f, 10f, 0f, true, true, 22f, 12f); close()
                moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15f, 10f)
            }
        }
    }

    val Palette: ImageVector by lazy {
        lucideIcon("Palette") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 2f); curveTo(6.5f, 2f, 2f, 6.5f, 2f, 12f); curveTo(2f, 17.5f, 6.5f, 22f, 12f, 22f); curveTo(13.1f, 22f, 14f, 21.1f, 14f, 20f); verticalLineTo(19.5f); curveTo(14f, 18.7f, 14.7f, 18f, 15.5f, 18f); horizontalLineTo(17f); curveTo(19.8f, 18f, 22f, 15.8f, 22f, 13f); curveTo(22f, 6.9f, 17.5f, 2f, 12f, 2f); close()
                moveTo(7.5f, 10.5f); horizontalLineTo(7.51f)
                moveTo(10.5f, 6.5f); horizontalLineTo(10.51f)
                moveTo(15.5f, 7.5f); horizontalLineTo(15.51f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        lucideIcon("Sparkles") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(13.8f, 8.2f); lineTo(19f, 10f); lineTo(13.8f, 11.8f); lineTo(12f, 17f); lineTo(10.2f, 11.8f); lineTo(5f, 10f); lineTo(10.2f, 8.2f); close()
                moveTo(19f, 16f); verticalLineTo(20f)
                moveTo(17f, 18f); horizontalLineTo(21f)
            }
        }
    }

    val Archive: ImageVector by lazy {
        lucideIcon("Archive") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 4f); horizontalLineTo(21f); verticalLineTo(8f); horizontalLineTo(3f); close()
                moveTo(5f, 8f); verticalLineTo(20f); horizontalLineTo(19f); verticalLineTo(8f)
                moveTo(10f, 12f); horizontalLineTo(14f)
            }
        }
    }

    val Undo2: ImageVector by lazy {
        lucideIcon("Undo2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 14f); lineTo(4f, 9f); lineTo(9f, 4f)
                moveTo(4f, 9f); horizontalLineTo(14.5f); curveTo(17.5f, 9f, 20f, 11.5f, 20f, 14.5f); curveTo(20f, 17.5f, 17.5f, 20f, 14.5f, 20f); horizontalLineTo(11f)
            }
        }
    }

    val Redo2: ImageVector by lazy {
        lucideIcon("Redo2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 14f); lineTo(20f, 9f); lineTo(15f, 4f)
                moveTo(20f, 9f); horizontalLineTo(9.5f); curveTo(6.5f, 9f, 4f, 11.5f, 4f, 14.5f); curveTo(4f, 17.5f, 6.5f, 20f, 9.5f, 20f); horizontalLineTo(13f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        lucideIcon("Upload") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(21f, 15f); verticalLineTo(19f); curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f); horizontalLineTo(5f); curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f); verticalLineTo(15f)
                moveTo(17f, 8f); lineTo(12f, 3f); lineTo(7f, 8f)
                moveTo(12f, 3f); verticalLineTo(15f)
            }
        }
    }

    val FolderOpen: ImageVector by lazy {
        lucideIcon("FolderOpen") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(6f, 14f); lineTo(7.45f, 11.1f); curveTo(7.8f, 10.4f, 8.5f, 10f, 9.3f, 10f); horizontalLineTo(20f); curveTo(21.1f, 10f, 22f, 10.9f, 22f, 12f); lineTo(20.1f, 18.6f); curveTo(19.9f, 19.4f, 19.1f, 20f, 18.2f, 20f); horizontalLineTo(4f); curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f); verticalLineTo(6f); curveTo(2f, 4.9f, 2.9f, 4f, 4f, 4f); horizontalLineTo(7.9f); curveTo(8.6f, 4f, 9.2f, 4.3f, 9.6f, 4.9f); lineTo(10.4f, 6.1f); curveTo(10.8f, 6.7f, 11.4f, 7f, 12.1f, 7f); horizontalLineTo(18f); curveTo(19.1f, 7f, 20f, 7.9f, 20f, 9f); verticalLineTo(10f)
            }
        }
    }

    val Link2: ImageVector by lazy {
        lucideIcon("Link2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 17f); horizontalLineTo(7f); curveTo(4.2f, 17f, 2f, 14.8f, 2f, 12f); curveTo(2f, 9.2f, 4.2f, 7f, 7f, 7f); horizontalLineTo(9f)
                moveTo(15f, 7f); horizontalLineTo(17f); curveTo(19.8f, 7f, 22f, 9.2f, 22f, 12f); curveTo(22f, 14.8f, 19.8f, 17f, 17f, 17f); horizontalLineTo(15f)
                moveTo(8f, 12f); horizontalLineTo(16f)
            }
        }
    }

    val ZoomIn: ImageVector by lazy {
        lucideIcon("ZoomIn") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 11f); arcTo(8f, 8f, 0f, true, true, 3f, 11f); arcTo(8f, 8f, 0f, true, true, 19f, 11f); close()
                moveTo(21f, 21f); lineTo(16.65f, 16.65f)
                moveTo(11f, 8f); verticalLineTo(14f)
                moveTo(8f, 11f); horizontalLineTo(14f)
            }
        }
    }

    val ZoomOut: ImageVector by lazy {
        lucideIcon("ZoomOut") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 11f); arcTo(8f, 8f, 0f, true, true, 3f, 11f); arcTo(8f, 8f, 0f, true, true, 19f, 11f); close()
                moveTo(21f, 21f); lineTo(16.65f, 16.65f)
                moveTo(8f, 11f); horizontalLineTo(14f)
            }
        }
    }

    val Maximize2: ImageVector by lazy {
        lucideIcon("Maximize2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 3f); horizontalLineTo(21f); verticalLineTo(9f)
                moveTo(9f, 21f); horizontalLineTo(3f); verticalLineTo(15f)
                moveTo(21f, 3f); lineTo(14f, 10f)
                moveTo(3f, 21f); lineTo(10f, 14f)
            }
        }
    }

    val Crosshair: ImageVector by lazy {
        lucideIcon("Crosshair") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); arcTo(10f, 10f, 0f, true, true, 2f, 12f); arcTo(10f, 10f, 0f, true, true, 22f, 12f); close()
                moveTo(22f, 12f); horizontalLineTo(18f)
                moveTo(6f, 12f); horizontalLineTo(2f)
                moveTo(12f, 6f); verticalLineTo(2f)
                moveTo(12f, 22f); verticalLineTo(18f)
            }
        }
    }

    val FileText: ImageVector by lazy {
        lucideIcon("FileText") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14.5f, 2f); horizontalLineTo(6f); curveTo(4.9f, 2f, 4f, 2.9f, 4f, 4f); verticalLineTo(20f); curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); horizontalLineTo(18f); curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); verticalLineTo(7.5f); close()
                moveTo(14f, 2f); verticalLineTo(8f); horizontalLineTo(20f)
                moveTo(16f, 13f); horizontalLineTo(8f)
                moveTo(16f, 17f); horizontalLineTo(8f)
                moveTo(10f, 9f); horizontalLineTo(8f)
            }
        }
    }

    val Code2: ImageVector by lazy {
        lucideIcon("Code2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(18f, 16f); lineTo(22f, 12f); lineTo(18f, 8f)
                moveTo(6f, 8f); lineTo(2f, 12f); lineTo(6f, 16f)
                moveTo(14.5f, 4f); lineTo(9.5f, 20f)
            }
        }
    }

    val Save: ImageVector by lazy {
        lucideIcon("Save") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 21f); horizontalLineTo(5f); curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f); verticalLineTo(5f); curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f); horizontalLineTo(16f); lineTo(21f, 8f); verticalLineTo(19f); curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f); close()
                moveTo(17f, 21f); verticalLineTo(13f); horizontalLineTo(7f); verticalLineTo(21f)
                moveTo(7f, 3f); verticalLineTo(8f); horizontalLineTo(15f)
            }
        }
    }

    val FolderInput: ImageVector by lazy {
        lucideIcon("FolderInput") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2f, 9f); verticalLineTo(5f); curveTo(2f, 3.9f, 2.9f, 3f, 4f, 3f); horizontalLineTo(7.9f); curveTo(8.6f, 3f, 9.2f, 3.3f, 9.6f, 3.9f); lineTo(10.4f, 5.1f); curveTo(10.8f, 5.7f, 11.4f, 6f, 12.1f, 6f); horizontalLineTo(20f); curveTo(21.1f, 6f, 22f, 6.9f, 22f, 8f); verticalLineTo(18f); curveTo(22f, 19.1f, 21.1f, 20f, 20f, 20f); horizontalLineTo(4f); curveTo(2.9f, 20f, 2f, 19.1f, 2f, 18f); verticalLineTo(17f)
                moveTo(2f, 13f); horizontalLineTo(12f)
                moveTo(9f, 10f); lineTo(12f, 13f); lineTo(9f, 16f)
            }
        }
    }

    val Menu: ImageVector by lazy {
        lucideIcon("Menu") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 8f); horizontalLineTo(20f)
                moveTo(4f, 16f); horizontalLineTo(20f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        lucideIcon("ArrowUp") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 19f); verticalLineTo(5f)
                moveTo(5f, 12f); lineTo(12f, 5f); lineTo(19f, 12f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        lucideIcon("ArrowDown") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 5f); verticalLineTo(19f)
                moveTo(19f, 12f); lineTo(12f, 19f); lineTo(5f, 12f)
            }
        }
    }

    val CloudRain: ImageVector by lazy {
        lucideIcon("CloudRain") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 14.9f)
                curveTo(3.1f, 13.9f, 2.5f, 12.6f, 2.5f, 11f)
                curveTo(2.5f, 7.7f, 5.2f, 5f, 8.5f, 5f)
                curveTo(11f, 5f, 13.2f, 6.5f, 14f, 8.7f)
                curveTo(14.5f, 8.3f, 15.2f, 8f, 16f, 8f)
                curveTo(18.5f, 8f, 20.5f, 10f, 20.5f, 12.5f)
                curveTo(20.5f, 13.7f, 20f, 14.8f, 19.2f, 15.6f)
                moveTo(8f, 15f); verticalLineTo(21f)
                moveTo(12f, 17f); verticalLineTo(22f)
                moveTo(16f, 15f); verticalLineTo(21f)
            }
        }
    }

    val Frown: ImageVector by lazy {
        lucideIcon("Frown") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); arcTo(10f, 10f, 0f, true, true, 2f, 12f); arcTo(10f, 10f, 0f, true, true, 22f, 12f); close()
                moveTo(16f, 16f); curveTo(14.8f, 14.3f, 13.5f, 13.8f, 12f, 13.8f); curveTo(10.5f, 13.8f, 9.2f, 14.3f, 8f, 16f)
                moveTo(9f, 9f); horizontalLineTo(9.01f)
                moveTo(15f, 9f); horizontalLineTo(15.01f)
            }
        }
    }

    val Meh: ImageVector by lazy {
        lucideIcon("Meh") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); arcTo(10f, 10f, 0f, true, true, 2f, 12f); arcTo(10f, 10f, 0f, true, true, 22f, 12f); close()
                moveTo(8f, 15f); horizontalLineTo(16f)
                moveTo(9f, 9f); horizontalLineTo(9.01f)
                moveTo(15f, 9f); horizontalLineTo(15.01f)
            }
        }
    }

    val Smile: ImageVector by lazy {
        lucideIcon("Smile") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); arcTo(10f, 10f, 0f, true, true, 2f, 12f); arcTo(10f, 10f, 0f, true, true, 22f, 12f); close()
                moveTo(8f, 14f); curveTo(9.2f, 15.7f, 10.5f, 16.2f, 12f, 16.2f); curveTo(13.5f, 16.2f, 14.8f, 15.7f, 16f, 14f)
                moveTo(9f, 9f); horizontalLineTo(9.01f)
                moveTo(15f, 9f); horizontalLineTo(15.01f)
            }
        }
    }

    val Wrench: ImageVector by lazy {
        lucideIcon("Wrench") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14.7f, 6.3f)
                curveTo(14.3f, 6.7f, 14.3f, 7.3f, 14.7f, 7.7f)
                lineTo(16.3f, 9.3f)
                curveTo(16.7f, 9.7f, 17.3f, 9.7f, 17.7f, 9.3f)
                lineTo(21.47f, 5.53f)
                curveTo(22.1f, 7.1f, 21.8f, 9f, 20.5f, 10.5f)
                curveTo(19f, 12.2f, 16.5f, 12.6f, 14.6f, 11.7f)
                lineTo(6.9f, 19.4f)
                curveTo(6.1f, 20.2f, 4.9f, 20.2f, 4.1f, 19.4f)
                curveTo(3.3f, 18.6f, 3.3f, 17.4f, 4.1f, 16.6f)
                lineTo(11.8f, 8.9f)
                curveTo(10.9f, 7f, 11.3f, 4.5f, 13f, 3f)
                curveTo(14.5f, 1.7f, 16.4f, 1.4f, 17.97f, 2.03f)
                lineTo(14.7f, 6.3f)
                close()
            }
        }
    }

    val Volume2: ImageVector by lazy {
        lucideIcon("Volume2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 5f); lineTo(6f, 9f); horizontalLineTo(2f); verticalLineTo(15f); horizontalLineTo(6f); lineTo(11f, 19f); close()
                moveTo(15.54f, 8.46f); curveTo(16.48f, 9.4f, 17f, 10.67f, 17f, 12f); curveTo(17f, 13.33f, 16.48f, 14.6f, 15.54f, 15.54f)
                moveTo(19.07f, 4.93f); curveTo(20.94f, 6.8f, 22f, 9.35f, 22f, 12f); curveTo(22f, 14.65f, 20.94f, 17.2f, 19.07f, 19.07f)
            }
        }
    }

    val VolumeX: ImageVector by lazy {
        lucideIcon("VolumeX") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(11f, 5f); lineTo(6f, 9f); horizontalLineTo(2f); verticalLineTo(15f); horizontalLineTo(6f); lineTo(11f, 19f); close()
                moveTo(22f, 9f); lineTo(16f, 15f)
                moveTo(16f, 9f); lineTo(22f, 15f)
            }
        }
    }

    val User: ImageVector by lazy {
        lucideIcon("User") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 21f); verticalLineTo(19f); curveTo(19f, 16.8f, 17.2f, 15f, 15f, 15f); horizontalLineTo(9f); curveTo(6.8f, 15f, 5f, 16.8f, 5f, 19f); verticalLineTo(21f)
                moveTo(16f, 7f); arcTo(4f, 4f, 0f, true, true, 8f, 7f); arcTo(4f, 4f, 0f, true, true, 16f, 7f); close()
            }
        }
    }

    val Info: ImageVector by lazy {
        lucideIcon("Info") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); arcTo(10f, 10f, 0f, true, true, 2f, 12f); arcTo(10f, 10f, 0f, true, true, 22f, 12f); close()
                moveTo(12f, 16f); verticalLineTo(12f)
                moveTo(12f, 8f); horizontalLineTo(12.01f)
            }
        }
    }

    val Utensils: ImageVector by lazy {
        lucideIcon("Utensils") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 2f); verticalLineTo(9f); curveTo(3f, 10.1f, 3.9f, 11f, 5f, 11f); horizontalLineTo(9f); curveTo(10.1f, 11f, 11f, 10.1f, 11f, 9f); verticalLineTo(2f)
                moveTo(7f, 2f); verticalLineTo(22f)
                moveTo(21f, 15f); verticalLineTo(2f); curveTo(18.2f, 2f, 16f, 4.2f, 16f, 7f); verticalLineTo(13f); curveTo(16f, 14.1f, 16.9f, 15f, 18f, 15f); horizontalLineTo(21f); close()
                moveTo(21f, 15f); verticalLineTo(22f)
            }
        }
    }

    val LayoutGrid: ImageVector by lazy {
        lucideIcon("LayoutGrid") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 3f); horizontalLineTo(9f); curveTo(9.6f, 3f, 10f, 3.4f, 10f, 4f); verticalLineTo(9f); curveTo(10f, 9.6f, 9.6f, 10f, 9f, 10f); horizontalLineTo(4f); curveTo(3.4f, 10f, 3f, 9.6f, 3f, 9f); verticalLineTo(4f); curveTo(3f, 3.4f, 3.4f, 3f, 4f, 3f); close()
                moveTo(15f, 3f); horizontalLineTo(20f); curveTo(20.6f, 3f, 21f, 3.4f, 21f, 4f); verticalLineTo(9f); curveTo(21f, 9.6f, 20.6f, 10f, 20f, 10f); horizontalLineTo(15f); curveTo(14.4f, 10f, 14f, 9.6f, 14f, 9f); verticalLineTo(4f); curveTo(14f, 3.4f, 14.4f, 3f, 15f, 3f); close()
                moveTo(15f, 14f); horizontalLineTo(20f); curveTo(20.6f, 14f, 21f, 14.4f, 21f, 15f); verticalLineTo(20f); curveTo(21f, 20.6f, 20.6f, 21f, 20f, 21f); horizontalLineTo(15f); curveTo(14.4f, 21f, 14f, 20.6f, 14f, 20f); verticalLineTo(15f); curveTo(14f, 14.4f, 14.4f, 14f, 15f, 14f); close()
                moveTo(4f, 14f); horizontalLineTo(9f); curveTo(9.6f, 14f, 10f, 14.4f, 10f, 15f); verticalLineTo(20f); curveTo(10f, 20.6f, 9.6f, 21f, 9f, 21f); horizontalLineTo(4f); curveTo(3.4f, 21f, 3f, 20.6f, 3f, 20f); verticalLineTo(15f); curveTo(3f, 14.4f, 3.4f, 14f, 4f, 14f); close()
            }
        }
    }

    val Coins: ImageVector by lazy {
        lucideIcon("Coins") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(14f, 8f); arcTo(6f, 6f, 0f, true, true, 2f, 8f); arcTo(6f, 6f, 0f, true, true, 14f, 8f); close()
                moveTo(18.09f, 10.37f); curveTo(20.4f, 11.1f, 22f, 13.3f, 22f, 15.8f); curveTo(22f, 19.1f, 19.3f, 21.8f, 16f, 21.8f); curveTo(13.5f, 21.8f, 11.3f, 20.2f, 10.6f, 17.9f)
                moveTo(7f, 6f); horizontalLineTo(8f); verticalLineTo(10f)
            }
        }
    }

    val Hammer: ImageVector by lazy {
        lucideIcon("Hammer") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(15f, 12f); lineTo(6.6f, 20.4f); curveTo(5.8f, 21.2f, 4.4f, 21.2f, 3.6f, 20.4f); curveTo(2.8f, 19.6f, 2.8f, 18.2f, 3.6f, 17.4f); lineTo(12f, 9f)
                moveTo(17.6f, 15f); lineTo(16f, 16.6f); lineTo(7.4f, 8f); lineTo(9f, 6.4f); curveTo(11.3f, 4.1f, 14.8f, 3.8f, 17.4f, 5.4f); lineTo(19f, 7f); lineTo(21f, 9f); lineTo(17.6f, 15f); close()
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        lucideIcon("ShieldCheck") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 13f); curveTo(20f, 18f, 16.5f, 20.5f, 12.3f, 21.9f); curveTo(12.1f, 22f, 11.9f, 22f, 11.7f, 21.9f); curveTo(7.5f, 20.5f, 4f, 18f, 4f, 13f); verticalLineTo(6f); curveTo(4f, 5.5f, 4.4f, 5f, 5f, 5f); curveTo(7f, 5f, 9.5f, 3.8f, 11.2f, 2.3f); curveTo(11.7f, 1.9f, 12.3f, 1.9f, 12.8f, 2.3f); curveTo(14.5f, 3.8f, 17f, 5f, 19f, 5f); curveTo(19.6f, 5f, 20f, 5.5f, 20f, 6f); verticalLineTo(13f); close()
                moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15f, 10f)
            }
        }
    }

    val Scale: ImageVector by lazy {
        lucideIcon("Scale") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(16f, 16f); lineTo(19f, 8f); lineTo(22f, 16f); curveTo(21.1f, 16.7f, 20.1f, 17f, 19f, 17f); curveTo(17.9f, 17f, 16.9f, 16.7f, 16f, 16f); close()
                moveTo(2f, 16f); lineTo(5f, 8f); lineTo(8f, 16f); curveTo(7.1f, 16.7f, 6.1f, 17f, 5f, 17f); curveTo(3.9f, 17f, 2.9f, 16.7f, 2f, 16f); close()
                moveTo(7f, 21f); horizontalLineTo(17f)
                moveTo(12f, 3f); verticalLineTo(21f)
                moveTo(3f, 7f); horizontalLineTo(5f); curveTo(7f, 7f, 10f, 6f, 12f, 5f); curveTo(14f, 6f, 17f, 7f, 19f, 7f); horizontalLineTo(21f)
            }
        }
    }

    val Gauge: ImageVector by lazy {
        lucideIcon("Gauge") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 14f); lineTo(16f, 10f)
                moveTo(3.34f, 19f); curveTo(2.48f, 17.5f, 2f, 15.8f, 2f, 14f); curveTo(2f, 8.5f, 6.5f, 4f, 12f, 4f); curveTo(17.5f, 4f, 22f, 8.5f, 22f, 14f); curveTo(22f, 15.8f, 21.52f, 17.5f, 20.66f, 19f)
            }
        }
    }

    val HeartHandshake: ImageVector by lazy {
        lucideIcon("HeartHandshake") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 14f); curveTo(20.5f, 12.5f, 22f, 10.7f, 22f, 8.5f); curveTo(22f, 5.5f, 19.5f, 3f, 16.5f, 3f); curveTo(14.7f, 3f, 13.1f, 3.9f, 12f, 5.1f); curveTo(10.9f, 3.9f, 9.3f, 3f, 7.5f, 3f); curveTo(4.5f, 3f, 2f, 5.5f, 2f, 8.5f); curveTo(2f, 10.7f, 3.5f, 12.5f, 5f, 14f); lineTo(12f, 21f); close()
                moveTo(12f, 5.1f); lineTo(9.1f, 8f); curveTo(8.3f, 8.8f, 8.3f, 10f, 9.1f, 10.8f); curveTo(9.9f, 11.6f, 11.1f, 11.6f, 11.9f, 10.8f); lineTo(14.5f, 8.2f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        lucideIcon("Globe") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); arcTo(10f, 10f, 0f, true, true, 2f, 12f); arcTo(10f, 10f, 0f, true, true, 22f, 12f); close()
                moveTo(2f, 12f); horizontalLineTo(22f)
                moveTo(12f, 2f); curveTo(14.5f, 4.7f, 16f, 8.2f, 16f, 12f); curveTo(16f, 15.8f, 14.5f, 19.3f, 12f, 22f); curveTo(9.5f, 19.3f, 8f, 15.8f, 8f, 12f); curveTo(8f, 8.2f, 9.5f, 4.7f, 12f, 2f); close()
            }
        }
    }

    val Inbox: ImageVector by lazy {
        lucideIcon("Inbox") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(22f, 12f); horizontalLineTo(16f); lineTo(14f, 15f); horizontalLineTo(10f); lineTo(8f, 12f); horizontalLineTo(2f)
                moveTo(5.45f, 5.11f); lineTo(2f, 12f); verticalLineTo(18f)
                curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); horizontalLineTo(20f)
                curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); verticalLineTo(12f)
                lineTo(18.55f, 5.11f)
                curveTo(18.21f, 4.43f, 17.52f, 4f, 16.76f, 4f); horizontalLineTo(7.24f)
                curveTo(6.48f, 4f, 5.79f, 4.43f, 5.45f, 5.11f); close()
            }
        }
    }

    val Grid2x2: ImageVector by lazy {
        lucideIcon("Grid2x2") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); verticalLineTo(21f)
                moveTo(3f, 12f); horizontalLineTo(21f)
                moveTo(5f, 3f); horizontalLineTo(19f)
                curveTo(20.1f, 3f, 21f, 3.9f, 21f, 5f); verticalLineTo(19f)
                curveTo(21f, 20.1f, 20.1f, 21f, 19f, 21f); horizontalLineTo(5f)
                curveTo(3.9f, 21f, 3f, 20.1f, 3f, 19f); verticalLineTo(5f)
                curveTo(3f, 3.9f, 3.9f, 3f, 5f, 3f); close()
            }
        }
    }

    val RotateCcw: ImageVector by lazy {
        lucideIcon("RotateCcw") { stroke, w ->
            path(stroke = stroke, strokeLineWidth = w, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 12f)
                arcTo(9f, 9f, 0f, isMoreThanHalf = true, isPositiveArc = false, 12f, 3f)
                curveTo(9.48f, 3.01f, 7.06f, 3.99f, 5.26f, 5.74f); lineTo(3f, 8f)
                moveTo(3f, 3f); verticalLineTo(8f); horizontalLineTo(8f)
            }
        }
    }

    fun forEmojiOrKey(raw: String?): ImageVector = when (raw?.trim()) {
        "✨", "🌟", "⭐", "💫", "sparkles" -> Sparkles
        "💪", "🏋️", "🏋", "dumbbell" -> Dumbbell
        "🤸", "🧍", "🏃", "🚶", "🥾", "activity" -> Activity
        "🧘", "🫁", "🌊", "waves" -> Waves
        "🌙", "😴", "🛏️", "moon" -> Moon
        "📖", "📚", "📘", "📙", "📗", "📕", "📓", "book" -> BookOpen
        "🧠", "brain" -> Brain
        "🌱", "🌿", "🪴", "🌳", "sprout" -> Sprout
        "🔥", "⚡", "flame" -> Flame
        "⚖️", "⚖", "scale" -> Scale
        "💡", "lightbulb" -> Lightbulb
        "🧭", "🗺️", "compass" -> Compass
        "❤️", "❤", "💗", "🫶", "heart" -> Heart
        "🤝", "👥", "users" -> HeartHandshake
        "⏱️", "⏳", "⏰", "timer" -> Timer
        "🎯", "target" -> Target
        "💰", "🪙", "💵", "coins" -> Coins
        "🎨", "palette" -> Palette
        "🛠️", "🛠", "🔧", "⚙️", "⚙", "wrench" -> Wrench
        "💧", "🚰", "droplets" -> Waves
        "✍️", "✍", "📝", "pen_line" -> Edit3
        "🛡️", "🛡", "shield" -> ShieldCheck
        "✅", "check" -> CheckCircle2
        "🎥", "🎬", "📹", "video" -> Play
        "🌍", "🌐", "globe" -> Globe
        "🥗", "🍎", "🥦", "🍽️" -> Utensils
        "💼", "💻", "🏠", "🏡" -> LayoutGrid
        "📈", "📊", "trending_up" -> TrendingUp
        "📌", "🏷️", "tag" -> Target
        "📱", "smartphone" -> Smartphone
        "🔔", "🔕", "bell" -> Bell
        "🔍", "🔎", "search" -> Search
        "🪨", "layers" -> Layers
        "☕", "🍵", "wind" -> Wind
        "🟢", "🔵", "🟣", "🟡", "🔴", "circle" -> Target
        "✓", "○" -> CheckCircle2
        else -> Sparkles
    }
}

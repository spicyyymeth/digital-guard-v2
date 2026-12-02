package com.example.digitalguard.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object ShieldIcons {

    val Shield: ImageVector by lazy {
        icon("Shield") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(4f, 5.5f)
                verticalLineTo(11.1f)
                curveTo(4f, 16.3f, 7.4f, 21.1f, 12f, 22.5f)
                curveTo(16.6f, 21.1f, 20f, 16.3f, 20f, 11.1f)
                verticalLineTo(5.5f)
                lineTo(12f, 2f)
                close()
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        icon("ShieldCheck") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(4f, 5.5f)
                verticalLineTo(11.1f)
                curveTo(4f, 16.3f, 7.4f, 21.1f, 12f, 22.5f)
                curveTo(16.6f, 21.1f, 20f, 16.3f, 20f, 11.1f)
                verticalLineTo(5.5f)
                lineTo(12f, 2f)
                close()
                moveTo(10.5f, 16.2f)
                lineTo(7.1f, 12.8f)
                lineTo(8.5f, 11.4f)
                lineTo(10.5f, 13.4f)
                lineTo(15.5f, 8.4f)
                lineTo(16.9f, 9.8f)
                lineTo(10.5f, 16.2f)
                close()
            }
        }
    }

    val ShieldAlert: ImageVector by lazy {
        icon("ShieldAlert") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(4f, 5.5f)
                verticalLineTo(11.1f)
                curveTo(4f, 16.3f, 7.4f, 21.1f, 12f, 22.5f)
                curveTo(16.6f, 21.1f, 20f, 16.3f, 20f, 11.1f)
                verticalLineTo(5.5f)
                lineTo(12f, 2f)
                close()
                moveTo(11f, 7.5f)
                horizontalLineTo(13f)
                verticalLineTo(13.5f)
                horizontalLineTo(11f)
                verticalLineTo(7.5f)
                close()
                moveTo(11f, 15.2f)
                horizontalLineTo(13f)
                verticalLineTo(17.2f)
                horizontalLineTo(11f)
                verticalLineTo(15.2f)
                close()
            }
        }
    }

    val ShieldDanger: ImageVector by lazy {
        icon("ShieldDanger") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(4f, 5.5f)
                verticalLineTo(11.1f)
                curveTo(4f, 16.3f, 7.4f, 21.1f, 12f, 22.5f)
                curveTo(16.6f, 21.1f, 20f, 16.3f, 20f, 11.1f)
                verticalLineTo(5.5f)
                lineTo(12f, 2f)
                close()
                moveTo(15.2f, 14.2f)
                lineTo(13.8f, 15.6f)
                lineTo(12f, 13.8f)
                lineTo(10.2f, 15.6f)
                lineTo(8.8f, 14.2f)
                lineTo(10.6f, 12.4f)
                lineTo(8.8f, 10.6f)
                lineTo(10.2f, 9.2f)
                lineTo(12f, 11.0f)
                lineTo(13.8f, 9.2f)
                lineTo(15.2f, 10.6f)
                lineTo(13.4f, 12.4f)
                lineTo(15.2f, 14.2f)
                close()
            }
        }
    }

    val Link: ImageVector by lazy {
        icon("Link") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3.9f, 12f)
                curveTo(3.9f, 10.29f, 5.29f, 8.9f, 7f, 8.9f)
                horizontalLineTo(11f)
                verticalLineTo(7f)
                horizontalLineTo(7f)
                curveTo(4.24f, 7f, 2f, 9.24f, 2f, 12f)
                curveTo(2f, 14.76f, 4.24f, 17f, 7f, 17f)
                horizontalLineTo(11f)
                verticalLineTo(15.1f)
                horizontalLineTo(7f)
                curveTo(5.29f, 15.1f, 3.9f, 13.71f, 3.9f, 12f)
                close()
                moveTo(8f, 13f)
                horizontalLineTo(16f)
                verticalLineTo(11f)
                horizontalLineTo(8f)
                verticalLineTo(13f)
                close()
                moveTo(17f, 7f)
                horizontalLineTo(13f)
                verticalLineTo(8.9f)
                horizontalLineTo(17f)
                curveTo(18.71f, 8.9f, 20.1f, 10.29f, 20.1f, 12f)
                curveTo(20.1f, 13.71f, 18.71f, 15.1f, 17f, 15.1f)
                horizontalLineTo(13f)
                verticalLineTo(17f)
                horizontalLineTo(17f)
                curveTo(19.76f, 17f, 22f, 14.76f, 22f, 12f)
                curveTo(22f, 9.24f, 19.76f, 7f, 17f, 7f)
                close()
            }
        }
    }

    val OpenInBrowser: ImageVector by lazy {
        icon("OpenInBrowser") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19f, 4f)
                horizontalLineTo(5f)
                curveTo(3.89f, 4f, 3f, 4.9f, 3f, 6f)
                verticalLineTo(18f)
                curveTo(3f, 19.1f, 3.89f, 20f, 5f, 20f)
                horizontalLineTo(9f)
                verticalLineTo(18f)
                horizontalLineTo(5f)
                verticalLineTo(8f)
                horizontalLineTo(19f)
                verticalLineTo(18f)
                horizontalLineTo(15f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                curveTo(20.1f, 20f, 21f, 19.1f, 21f, 18f)
                verticalLineTo(6f)
                curveTo(21f, 4.9f, 20.1f, 4f, 19f, 4f)
                close()
                moveTo(12f, 10f)
                lineTo(8f, 14f)
                horizontalLineTo(11f)
                verticalLineTo(20f)
                horizontalLineTo(13f)
                verticalLineTo(14f)
                horizontalLineTo(16f)
                lineTo(12f, 10f)
                close()
            }
        }
    }

    val Globe: ImageVector by lazy {
        icon("Globe") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
                curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
                curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f)
                close()
                moveTo(11f, 19.93f)
                curveTo(7.05f, 19.44f, 4f, 16.08f, 4f, 12f)
                curveTo(4f, 11.38f, 4.08f, 10.79f, 4.21f, 10.21f)
                lineTo(9f, 15f)
                verticalLineTo(16f)
                curveTo(9f, 17.1f, 9.9f, 18f, 11f, 18f)
                verticalLineTo(19.93f)
                close()
                moveTo(17.9f, 17.39f)
                curveTo(17.64f, 16.58f, 16.9f, 16f, 16f, 16f)
                horizontalLineTo(15f)
                verticalLineTo(13f)
                curveTo(15f, 12.45f, 14.55f, 12f, 14f, 12f)
                horizontalLineTo(8f)
                verticalLineTo(10f)
                horizontalLineTo(10f)
                curveTo(10.55f, 10f, 11f, 9.55f, 11f, 9f)
                verticalLineTo(7f)
                horizontalLineTo(13f)
                curveTo(14.1f, 7f, 15f, 6.1f, 15f, 5f)
                verticalLineTo(4.59f)
                curveTo(17.93f, 5.78f, 20f, 8.65f, 20f, 12f)
                curveTo(20f, 14.08f, 19.2f, 15.97f, 17.9f, 17.39f)
                close()
            }
        }
    }

    private inline fun icon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }
}

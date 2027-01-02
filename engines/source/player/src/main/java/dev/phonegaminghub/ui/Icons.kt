package dev.phonegaminghub.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Line icons on a 24 by 24 grid. The general ones are from Tabler Icons (MIT, see THIRD_PARTY_NOTICES.md).
 * The consoles are our own generic drawings, because the real logos are trademarks.
 */
@Suppress("MaxLineLength")
object Icons {
    val Home by lazy { icon("M5 12l-2 0l9 -9l9 9l-2 0 M5 12v7a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2v-7 M9 21v-6a2 2 0 0 1 2 -2h2a2 2 0 0 1 2 2v6") }
    val Library by lazy { icon("M4 5a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1l0 -4 M14 5a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1l0 -4 M4 15a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1l0 -4 M14 15a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1l0 -4") }
    val Browse by lazy { icon("M8 16l2 -6l6 -2l-2 6l-6 2 M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0 M12 3l0 2 M12 19l0 2 M3 12l2 0 M19 12l2 0") }
    val Vibration by lazy { icon("M9 5h6a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-6a1 1 0 0 1 -1 -1v-12a1 1 0 0 1 1 -1 M4.5 9v6 M19.5 9v6 M1.8 10.5v3 M22.2 10.5v3") }
    val Sound by lazy { icon("M15 8a5 5 0 0 1 0 8 M17.7 5a9 9 0 0 1 0 14 M6 15h-2a1 1 0 0 1 -1 -1v-4a1 1 0 0 1 1 -1h2l3.5 -4.5a0.8 0.8 0 0 1 1.5 0.5v14a0.8 0.8 0 0 1 -1.5 0.5l-3.5 -4.5") }
    val Get by lazy { icon("M4 17v2a2 2 0 0 0 2 2h12a2 2 0 0 0 2 -2v-2 M7 11l5 5l5 -5 M12 4l0 12") }
    val Settings by lazy { icon("M10.325 4.317c.426 -1.756 2.924 -1.756 3.35 0a1.724 1.724 0 0 0 2.573 1.066c1.543 -.94 3.31 .826 2.37 2.37a1.724 1.724 0 0 0 1.065 2.572c1.756 .426 1.756 2.924 0 3.35a1.724 1.724 0 0 0 -1.066 2.573c.94 1.543 -.826 3.31 -2.37 2.37a1.724 1.724 0 0 0 -2.572 1.065c-.426 1.756 -2.924 1.756 -3.35 0a1.724 1.724 0 0 0 -2.573 -1.066c-1.543 .94 -3.31 -.826 -2.37 -2.37a1.724 1.724 0 0 0 -1.065 -2.572c-1.756 -.426 -1.756 -2.924 0 -3.35a1.724 1.724 0 0 0 1.066 -2.573c-.94 -1.543 .826 -3.31 2.37 -2.37c1 .608 2.296 .07 2.572 -1.065 M9 12a3 3 0 1 0 6 0a3 3 0 0 0 -6 0") }
    val Search by lazy { icon("M3 10a7 7 0 1 0 14 0a7 7 0 1 0 -14 0 M21 21l-6 -6") }
    val Star by lazy { icon("M12 17.75l-6.172 3.245l1.179 -6.873l-5 -4.867l6.9 -1l3.086 -6.253l3.086 6.253l6.9 1l-5 4.867l1.179 6.873l-6.158 -3.245") }
    val Check by lazy { icon("M5 12l5 5l10 -10") }
    val Folder by lazy { icon("M5 4h4l3 3h7a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-11a2 2 0 0 1 2 -2") }
    val Save by lazy { icon("M6 4h10l4 4v10a2 2 0 0 1 -2 2h-12a2 2 0 0 1 -2 -2v-12a2 2 0 0 1 2 -2 M10 14a2 2 0 1 0 4 0a2 2 0 1 0 -4 0 M14 4l0 4l-6 0l0 -4") }
    val Pad by lazy { icon("M12 5h3.5a5 5 0 0 1 0 10h-5.5l-4.015 4.227a2.3 2.3 0 0 1 -3.923 -2.035l1.634 -8.173a5 5 0 0 1 4.904 -4.019h3.4 M14 15l4.07 4.284a2.3 2.3 0 0 0 3.925 -2.023l-1.6 -8.232 M8 9v2 M7 10h2 M14 10h2") }
    val Update by lazy { icon("M20 11a8.1 8.1 0 0 0 -15.5 -2m-.5 -4v4h4 M4 13a8.1 8.1 0 0 0 15.5 2m.5 4v-4h-4") }
    val BatteryLow by lazy { icon("M6 7h11a2 2 0 0 1 2 2v.5a.5 .5 0 0 0 .5 .5a.5 .5 0 0 1 .5 .5v3a.5 .5 0 0 1 -.5 .5a.5 .5 0 0 0 -.5 .5v.5a2 2 0 0 1 -2 2h-11a2 2 0 0 1 -2 -2v-6a2 2 0 0 1 2 -2 M7 10v4") }
    val Phone by lazy { icon("M6 5a2 2 0 0 1 2 -2h8a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-8a2 2 0 0 1 -2 -2v-14 M11 4h2 M12 17v.01") }
    val Play by lazy { icon("M7 4v16l13 -8l-13 -8") }
    val Checklist by lazy { icon("M3.5 5.5l1.5 1.5l2.5 -2.5 M3.5 11.5l1.5 1.5l2.5 -2.5 M3.5 17.5l1.5 1.5l2.5 -2.5 M11 6l9 0 M11 12l9 0 M11 18l9 0") }
    val Cast by lazy { icon("M3 19l.01 0 M7 19a4 4 0 0 0 -4 -4 M11 19a8 8 0 0 0 -8 -8 M15 19h3a3 3 0 0 0 3 -3v-8a3 3 0 0 0 -3 -3h-12a3 3 0 0 0 -2.8 2") }
    val Desktop by lazy { icon("M3 5a1 1 0 0 1 1 -1h16a1 1 0 0 1 1 1v10a1 1 0 0 1 -1 1h-16a1 1 0 0 1 -1 -1v-10 M7 20h10 M9 16v4 M15 16v4") }
    val Chip by lazy { icon("M5 6a1 1 0 0 1 1 -1h12a1 1 0 0 1 1 1v12a1 1 0 0 1 -1 1h-12a1 1 0 0 1 -1 -1l0 -12 M9 9h6v6h-6l0 -6 M3 10h2 M3 14h2 M10 3v2 M14 3v2 M21 10h-2 M21 14h-2 M14 21v-2 M10 21v-2") }
    val Apps by lazy { icon("M4 5a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1l0 -4 M4 15a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1l0 -4 M14 15a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v4a1 1 0 0 1 -1 1h-4a1 1 0 0 1 -1 -1l0 -4 M14 7l6 0 M17 4l0 6") }
    val Plus by lazy { icon("M12 5l0 14 M5 12l14 0") }
    val Trash by lazy { icon("M4 7l16 0 M10 11l0 6 M14 11l0 6 M5 7l1 12a2 2 0 0 0 2 2h8a2 2 0 0 0 2 -2l1 -12 M9 7v-3a1 1 0 0 1 1 -1h4a1 1 0 0 1 1 1v3") }
    val Open by lazy { icon("M12 6h-6a2 2 0 0 0 -2 2v10a2 2 0 0 0 2 2h10a2 2 0 0 0 2 -2v-6 M11 13l9 -9 M15 4h5v5") }
    val History by lazy { icon("M12 7v5l3 3 M13 20.94a9 9 0 1 0 -4.087 -.49 M4 21h5v-5") }
    val Scan by lazy { icon("M11 19h-6a2 2 0 0 1 -2 -2v-11a2 2 0 0 1 2 -2h4l3 3h7a2 2 0 0 1 2 2v2.5 M15 18a3 3 0 1 0 6 0a3 3 0 1 0 -6 0 M20.2 20.2l1.8 1.8") }
    val Swap by lazy { icon("M7 10h14l-4 -4 M17 14h-14l4 4") }
    val Info by lazy { icon("M3 12a9 9 0 1 0 18 0a9 9 0 0 0 -18 0 M12 9h.01 M11 12h1v4h1") }
    val Key by lazy { icon("M16.555 3.843l3.602 3.602a2.877 2.877 0 0 1 0 4.069l-2.643 2.643a2.877 2.877 0 0 1 -4.069 0l-.301 -.301l-6.558 6.558a2 2 0 0 1 -1.239 .578l-.175 .008h-1.172a1 1 0 0 1 -.993 -.883l-.007 -.117v-1.172a2 2 0 0 1 .467 -1.284l.119 -.13l.414 -.414h2v-2h2v-2l2.144 -2.144l-.301 -.301a2.877 2.877 0 0 1 0 -4.069l2.643 -2.643a2.877 2.877 0 0 1 4.069 0 M15 9h.01") }
    val More by lazy { icon("M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0 M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0 M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0") }
    val Gift by lazy { icon("M3 9a1 1 0 0 1 1 -1h16a1 1 0 0 1 1 1v2a1 1 0 0 1 -1 1h-16a1 1 0 0 1 -1 -1l0 -2 M12 8l0 13 M19 12v7a2 2 0 0 1 -2 2h-10a2 2 0 0 1 -2 -2v-7 M7.5 8a2.5 2.5 0 0 1 0 -5a4.8 8 0 0 1 4.5 5a4.8 8 0 0 1 4.5 -5a2.5 2.5 0 0 1 0 5") }
    val All by lazy { icon("M12 4l-8 4l8 4l8 -4l-8 -4 M4 12l8 4l8 -4 M4 16l8 4l8 -4") }
    val Photo by lazy { icon("M15 8h.01 M3 6a3 3 0 0 1 3 -3h12a3 3 0 0 1 3 3v12a3 3 0 0 1 -3 3h-12a3 3 0 0 1 -3 -3v-12 M3 16l5 -5c.928 -.893 2.072 -.893 3 0l5 5 M14 14l1 -1c.928 -.893 2.072 -.893 3 0l3 3") }
    val StarFilled by lazy { icon("M12 17.75l-6.172 3.245l1.179 -6.873l-5 -4.867l6.9 -1l3.086 -6.253l3.086 6.253l6.9 1l-5 4.867l1.179 6.873l-6.158 -3.245", filled = true) }

    private val systems by lazy {
        mapOf(
            "nes" to icon("M3 8h18a1 1 0 0 1 1 1v6a1 1 0 0 1 -1 1h-18a1 1 0 0 1 -1 -1v-6a1 1 0 0 1 1 -1 M6.5 10.5v3 M5 12h3 M15 13v.01 M18.5 13v.01 M11 13h1.2"),
            "snes" to icon("M7 7.5a4.5 4.5 0 1 0 3.5 7.3h3a4.5 4.5 0 1 0 0 -5.6h-3a4.5 4.5 0 0 0 -3.5 -1.7 M7 10.5v3 M5.5 12h3 M17 10v.01 M17 14v.01 M15 12v.01 M19 12v.01"),
            "n64" to icon("M5 6h14a2 2 0 0 1 2 2l-1 9a1.5 1.5 0 0 1 -3 0l-1 -5h-1.5l-1 7a1.5 1.5 0 0 1 -3 0l-1 -7h-1.5l-1 5a1.5 1.5 0 0 1 -3 0l-1 -9a2 2 0 0 1 2 -2 M6.5 8v2 M5.5 9h2 M12 9v.01 M17 8.2v.01 M18 10v.01"),
            "gc" to icon("M4 7.5l8 -4l8 4v9l-8 4l-8 -4z M4 7.5l8 4l8 -4 M12 11.5v9 M15 16.2l2.2 -1.1"),
            "wii" to icon("M9.5 3h5a1 1 0 0 1 1 1v16a1 1 0 0 1 -1 1h-5a1 1 0 0 1 -1 -1v-16a1 1 0 0 1 1 -1 M12 5.5v3 M10.5 7h3 M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0 M12 16v.01 M12 18.3v.01"),
            "wiiu" to icon("M4 6.5h16a2 2 0 0 1 2 2v7a2 2 0 0 1 -2 2h-16a2 2 0 0 1 -2 -2v-7a2 2 0 0 1 2 -2 M7.5 9.5h9v5h-9z M4.8 10.5v.01 M19.2 10.5v.01 M4.8 13.5v.01 M19.2 13.5v.01"),
            "gb" to icon("M7 3h10a1 1 0 0 1 1 1v14a3 3 0 0 1 -3 3h-8a1 1 0 0 1 -1 -1v-16a1 1 0 0 1 1 -1 M9 6h6v5h-6z M9.6 14v3 M8.1 15.5h3 M15.2 14.5v.01 M13.6 16.5v.01"),
            "gbc" to icon("M8.5 3h7a2.5 2.5 0 0 1 2.5 2.5v11a4.5 4.5 0 0 1 -4.5 4.5h-3a4.5 4.5 0 0 1 -4.5 -4.5v-11a2.5 2.5 0 0 1 2.5 -2.5 M9 6h6v4.5h-6z M9.6 13v3 M8.1 14.5h3 M15.2 13.5v.01 M13.6 15.5v.01 M11.2 18.5h1.6"),
            "gba" to icon("M5 7.5c2 -1 12 -1 14 0a3 3 0 0 1 3 3v3a3.5 3.5 0 0 1 -3.5 3.5h-13a3.5 3.5 0 0 1 -3.5 -3.5v-3a3 3 0 0 1 3 -3 M8.8 9.7h6.4v4.3h-6.4z M5.2 10.5v2.6 M3.9 11.8h2.6 M17.6 12.7v.01 M19.4 11.2v.01"),
            "nds" to icon("M6 3h12a1 1 0 0 1 1 1v7h-14v-7a1 1 0 0 1 1 -1 M5 13h14v7a1 1 0 0 1 -1 1h-12a1 1 0 0 1 -1 -1z M8.7 5.6h6.6v3h-6.6z M8.7 15.5h6.6v3h-6.6z"),
            "n3ds" to icon("M4 3h16a1 1 0 0 1 1 1v7h-18v-7a1 1 0 0 1 1 -1 M4 13h16v7a1 1 0 0 1 -1 1h-14a1 1 0 0 1 -1 -1z M6.5 5.6h11v3h-11z M9.7 15.5h4.6v3h-4.6z M6.8 15.8v.01 M17.2 15.8v.01 M17.2 18.2v.01"),
            "mastersystem" to icon("M3 7.5h18a1 1 0 0 1 1 1v7a1 1 0 0 1 -1 1h-18a1 1 0 0 1 -1 -1v-7a1 1 0 0 1 1 -1 M5 10h4v4h-4z M13.3 12.5a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0 M17.3 12.5a1.2 1.2 0 1 0 2.4 0a1.2 1.2 0 1 0 -2.4 0"),
            "megadrive" to icon("M6.5 6.5h11a4.7 4.7 0 0 1 3.4 7.9a4 4 0 0 1 -5.7 .1l-.9 -1h-4.6l-.9 1a4 4 0 0 1 -5.7 -.1a4.7 4.7 0 0 1 3.4 -7.9 M6.8 9v3 M5.3 10.5h3 M14 11.3v.01 M16.3 10.5v.01 M18.6 9.7v.01"),
            "dreamcast" to icon("M7 5h10a4 4 0 0 1 4 4l.5 6.5a2.8 2.8 0 0 1 -5.2 1.6l-1.3 -2.6h-6l-1.3 2.6a2.8 2.8 0 0 1 -5.2 -1.6l.5 -6.5a4 4 0 0 1 4 -4 M10 5v4h4v-4 M6.5 9.5v2.4 M5.3 10.7h2.4 M16.6 10.7v.01 M18.6 10.7v.01"),
            "psx" to icon("M6.5 6.5h2l1 1h5l1 -1h2a3.5 3.5 0 0 1 3.4 2.8l1.1 6.5a2 2 0 0 1 -3.7 1.3l-1.8 -3.1h-9l-1.8 3.1a2 2 0 0 1 -3.7 -1.3l1.1 -6.5a3.5 3.5 0 0 1 3.4 -2.8 M7 9v2.4 M5.8 10.2h2.4 M17 8.8v.01 M17 11.6v.01 M15.6 10.2v.01 M18.4 10.2v.01"),
            "ps2" to icon("M8 3h8a1 1 0 0 1 1 1v16h-10v-16a1 1 0 0 1 1 -1 M13.5 3v17 M10.2 6.5v7 M15.3 6.5v.01 M5 20h14"),
            "psp" to icon("M6.5 7h11a5 5 0 0 1 0 10h-11a5 5 0 0 1 0 -10 M8 9.5h8v5h-8z M5 10.8v2.4 M3.8 12h2.4 M18.9 10.9v.01 M18.9 13.1v.01"),
            "arcade" to icon("M9.8 5.3a2.2 2.2 0 1 0 4.4 0a2.2 2.2 0 1 0 -4.4 0 M12 7.5v7.5 M5 15h14a1 1 0 0 1 1 1v3a1 1 0 0 1 -1 1h-14a1 1 0 0 1 -1 -1v-3a1 1 0 0 1 1 -1 M16 12.5h2.5"),
            "steam" to Desktop,
        )
    }

    fun system(id: String): ImageVector = systems[id] ?: Pad

    private fun icon(path: String, filled: Boolean = false): ImageVector =
        ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                addPathNodes(path),
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black), // Replaced by the tint of whoever draws it.
                strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
            .build()
}

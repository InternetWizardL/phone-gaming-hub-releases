package dev.phonegaminghub.engines

import android.content.Context
import dev.phonegaminghub.play.Console
import dev.phonegaminghub.play.PlayerActivity
import dev.phonegaminghub.play.Switch

/** Plays what src/main/cpp/engines.cmake has engines for. JoyRide starts it. */
class PlayActivity : PlayerActivity() {
    override val credits = "notices.md"

    override fun console(id: String): Console? = consoles.firstOrNull { it.id == id } ?: nintendo64(this).takeIf { it.id == id }

    companion object {
        /** RETRO_DEVICE_SUBCLASS(RETRO_DEVICE_ANALOG, 1), which is what PCSX ReARMed calls a DualShock. */
        private const val DUALSHOCK = 517

        val consoles = listOf(
            Console(
                "nes", "NES", "libfceumm_libretro.so", setOf("nes", "fds", "unf", "unif", "zip", "7z"),
                bios = Regex("disksys\\.rom"), // For games on Nintendo's own disks
            ),
            Console(
                "psx", "PlayStation", "libpcsx_libretro.so", setOf("chd", "cue", "pbp", "m3u", "iso", "bin", "img", "ccd"),
                onDisc = true, allButtons = true, controller = DUALSHOCK, bios = Regex("""scph\w*\.bin|psxonpsp660\.bin|ps1_rom\.bin"""),
            ),
        )

        fun nintendo64(context: Context) = Console(
            "n64", "Nintendo 64", "libmupen_libretro.so", setOf("z64", "n64", "v64", "zip", "7z"), allButtons = true,
            options = mapOf(
                "mupen64plus-43screensize" to "960x720", // Three times as sharp as the console was
                // A at the bottom, B at the left, and the four C buttons at the right, the top and the shoulders, as well as on the right
                // stick. Z is L2 and R is R2.
                "mupen64plus-alt-map" to "True",
            ),
            switch = Switch(
                "Rumble Pak", "Off puts in a Memory Pak, which a few games save on", "mupen64plus-pak1", on = "rumble", off = "memory", shakes = true,
            ) { game -> Paks(context.assets.open("n64-rumble.txt").use { it.readBytes() }.decodeToString()).rumble(game) },
        )
    }
}

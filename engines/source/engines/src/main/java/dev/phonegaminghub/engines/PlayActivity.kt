package dev.phonegaminghub.engines

import dev.phonegaminghub.play.Console
import dev.phonegaminghub.play.PlayerActivity

/** Plays what src/main/cpp/engines.cmake has engines for. JoyRide starts it. */
class PlayActivity : PlayerActivity() {
    override val credits = "notices.md"

    override fun console(id: String): Console? = consoles.firstOrNull { it.id == id }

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
    }
}

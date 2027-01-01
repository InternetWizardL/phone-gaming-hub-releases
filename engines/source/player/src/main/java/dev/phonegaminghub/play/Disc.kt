package dev.phonegaminghub.play

/** Everything that belongs to a game on one or more discs, found among the files next to it. */
class Disc(
    /** What the engine has to open. */
    val start: String,
    /** The list of discs to give the engine as [start], if the game comes without one. */
    val list: String?,
    /** What the files are called in the folder, by what the engine will ask for. */
    val files: Map<String, String>,
    /** The disc to begin with, from 0, and its name. */
    val first: Int,
    val firstName: String,
    /** What its saves are called. All discs of a game share them. */
    val saveName: String,
) {
    companion object {
        private val number = Regex("""\s*[(\[](?:disc|disk|cd)\s*(\d+)[^)\]]*[)\]]""", RegexOption.IGNORE_CASE)
        private val listed = Regex("""^\s*FILE\s+"?(.+?)"?\s+\w+\s*$""", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE))
        private val sheets = setOf("cue", "m3u", "toc", "ccd")

        /** [beside] are the names of all files in the folder, and [read] gets the text of one. */
        fun of(name: String, beside: List<String>, read: (String) -> String): Disc {
            val files = linkedMapOf<String, String>()
            fun collect(file: String) {
                if (files.put(file, file) != null) return
                // Beside Game.cue that's Game.bin, and Game.sbi or Game.sub for a few that are protected against copying.
                beside.filter { it.stem.equals(file.stem, ignoreCase = true) && it !in files && it.ending !in sheets }.forEach { files[it] = it }
                if (file.ending !in sheets) return
                val text = read(file)
                val lower = text.lowercase()
                beside.filter { it !in files && it.lowercase() in lower }.forEach(::collect)
                // A renamed game, whose sheet still has the old name.
                val wanted = listed.findAll(text).map { it.groupValues[1].substringAfterLast('/').substringAfterLast('\\') }.toList().singleOrNull() ?: return
                if (beside.none { it.equals(wanted, ignoreCase = true) }) {
                    beside.firstOrNull { it.stem.equals(file.stem, ignoreCase = true) && it.ending in setOf("bin", "img", "iso") }?.let { files[wanted] = it }
                }
            }

            val discs = if (name.ending == "m3u" || number.find(name.stem) == null) emptyList() else {
                beside.filter { it.ending == name.ending && number.find(it.stem) != null && bare(it).equals(bare(name), ignoreCase = true) }
                    .sortedBy { number.find(it.stem)!!.groupValues[1].toIntOrNull() ?: 0 }
            }
            if (discs.size < 2) {
                collect(name)
                return Disc(name, null, files, 0, name, name.stem)
            }
            discs.forEach(::collect)
            return Disc("${bare(name)}.m3u", discs.joinToString("\n", postfix = "\n"), files, discs.indexOf(name).coerceAtLeast(0), name, bare(name))
        }

        private fun bare(name: String) = number.replace(name.stem, "").trim()
        private val String.stem get() = substringBeforeLast('.')
        private val String.ending get() = substringAfterLast('.', "").lowercase()
    }
}

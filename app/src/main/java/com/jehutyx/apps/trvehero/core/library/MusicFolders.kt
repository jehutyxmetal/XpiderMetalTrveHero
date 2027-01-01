package com.jehutyx.apps.trvehero.core.library

/**
 * Which folders of the phone the game takes its songs from. All of them, unless the player says otherwise. Each folder does as the
 * nearest one over it that has a rule, so the ones that are made later need nothing.
 *
 * @property rules whether the songs of a folder are in the game, by its path
 */
data class FolderRules(private val rules: Map<String, Boolean> = emptyMap()) {
    fun isOn(folder: String): Boolean {
        var at = folder
        while (true) {
            rules[at]?.let { return it }
            val end = at.lastIndexOf('/')
            if (end < 0) return true
            at = at.substring(0, end)
        }
    }

    /** With all that is inside of it, whatever it was before. */
    fun set(folder: String, isOn: Boolean): FolderRules {
        val others = FolderRules(rules.filterKeys { it != folder && !it.startsWith("$folder/") })
        return if (others.isOn(folder) == isOn) others else FolderRules(others.rules + (folder to isOn))
    }

    /** To keep them. */
    val texts: Set<String> get() = rules.mapTo(HashSet()) { (folder, isOn) -> (if (isOn) ON else OFF) + folder }

    companion object {
        private const val ON = "+"
        private const val OFF = "-"

        fun of(texts: Set<String>) = FolderRules(texts.filter { it.startsWith(ON) || it.startsWith(OFF) }.associate { it.drop(1) to it.startsWith(ON) })
    }
}

/**
 * A folder with songs, in it or in the ones [inside].
 *
 * @property path from its storage, which is the first part
 * @property name the one that is shown. With more than one folder if there is nothing else in the way to it
 * @property songs all of them, and [used] the ones that are in the game
 */
data class MusicFolder(val path: String, val name: String, val songs: Int, val used: Int, val inside: List<MusicFolder>) {
    /** A whole storage, such as a card. */
    val isStorage: Boolean get() = '/' !in path

    companion object {
        /** @param folders the one of each song */
        fun tree(folders: Collection<String>, rules: FolderRules): List<MusicFolder> {
            val counts = folders.groupingBy { it }.eachCount()
            val storages = inside(null, counts, rules)
            // With only one there is nothing to tell apart, unless it has songs in no folder
            val only = storages.singleOrNull() ?: return storages
            return if (only.path in counts) storages else only.inside
        }

        private fun inside(parent: String?, counts: Map<String, Int>, rules: FolderRules): List<MusicFolder> {
            val start = if (parent == null) "" else "$parent/"
            return counts.entries.filter { it.key.startsWith(start) }.groupBy { start + it.key.substring(start.length).substringBefore('/') }
                .map { (path, all) -> folder(path, path.substring(start.length), all.associate { it.key to it.value }, rules) }
                .sortedBy { it.name.lowercase() }
        }

        private fun folder(path: String, name: String, counts: Map<String, Int>, rules: FolderRules): MusicFolder {
            val inside = inside(path, counts, rules)
            val only = inside.singleOrNull()
            if (only != null && path !in counts && '/' in path) return only.copy(name = "$name/${only.name}")
            return MusicFolder(path, name, counts.values.sum(), counts.filterKeys(rules::isOn).values.sum(), inside)
        }
    }
}

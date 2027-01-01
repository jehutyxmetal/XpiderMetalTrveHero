package com.jehutyx.apps.trvehero.core.career

import kotlin.random.Random

/** What the ones of a band are called until the player says something else. The same in all the languages. */
object StageNames {
    const val LONGEST = 20

    private val first = listOf(
        "Chuy", "Lupe", "Nacho", "Itzel", "Beto", "Citlali", "Memo", "Nayeli", "Toño", "Xóchitl", "Chava", "Yara", "Quique", "Ximena", "Rufino", "Malinalli", "Pancho", "Tonantzin", "Lalo", "Meche"
    )
    private val last = listOf(
        "Trueno", "Colmillo", "Navaja", "Hueso", "Cuervo", "Obsidiana", "Ceniza", "Jaguar", "Tormenta", "Espina", "Peyote", "Chaquira", "Calavera", "Venado", "Mezcal", "Relámpago", "Cempasúchil", "Nahual"
    ).filter { it.length + 1 + first.maxOf(String::length) <= LONGEST }

    /** One that shares nothing with the [taken] ones. */
    fun draw(chance: Random, taken: Collection<String> = emptyList()): String {
        val words = taken.flatMapTo(HashSet()) { it.split(' ') }
        fun List<String>.free() = filter { it !in words }.ifEmpty { this }.random(chance)
        return "${first.free()} ${last.free()}"
    }
}

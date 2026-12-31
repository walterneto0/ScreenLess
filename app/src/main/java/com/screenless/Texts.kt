package com.screenless

import java.text.Normalizer

private val MARKS = Regex("\\p{M}+")

private fun fold(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(MARKS, "").lowercase().trim()

/** Busca sem diferenciar acentos nem maiúsculas. */
fun matches(query: String, name: String) = fold(query) in fold(name)

/** 200 -> "3 h 20 min". */
fun duration(minutes: Long): String = when {
    minutes < 60 -> "$minutes min"
    minutes % 60 == 0L -> "${minutes / 60} h"
    else -> "${minutes / 60} h ${minutes % 60} min"
}

/** Arredonda para cima: enquanto houver bloqueio, nunca mostra 0 min. */
fun minutesLeft(millis: Long) = (millis + 59_999) / 60_000

fun unlocksText(left: Int) = when (left) {
    0 -> "Sem desbloqueios hoje"
    1 -> "1 desbloqueio restante hoje"
    else -> "$left desbloqueios restantes hoje"
}

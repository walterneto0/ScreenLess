package com.screenless

/** 1320 -> "22:00". */
fun clock(minute: Int) = "%02d:%02d".format(minute / 60, minute % 60)

/** Horário diário em minutos do dia. Pode atravessar a meia-noite. */
data class Window(val start: Int, val end: Int) {
    override fun toString() = "${clock(start)} às ${clock(end)}"
}

data class Version(val from: Long, val window: Window?)

/** Ocorrência em andamento: dia em que começou e minutos que faltam. */
data class Occurrence(val day: Long, val left: Int)

object Schedule {
    fun at(versions: List<Version>, day: Long) = versions.lastOrNull { it.from <= day }?.window

    /**
     * Criar vale na hora (inclusive a ocorrência iniciada ontem); mudar ou apagar, só amanhã.
     * Se um bloqueio de ontem ainda corre, o novo começa hoje e não o substitui.
     */
    fun change(versions: List<Version>, window: Window?, today: Long, minute: Int): List<Version> {
        val from = if (window == null) today + 1 else startDay(versions, today, minute)
        return (versions.filter { it.from < from } + Version(from, window)).takeLast(3)
    }

    /** Primeiro dia em que uma mudança pode valer sem encurtar o bloqueio em andamento. */
    fun startDay(versions: List<Version>, today: Long, minute: Int) = when {
        at(versions, today) != null -> today + 1
        active(versions, today, minute).isNotEmpty() -> today
        else -> today - 1
    }

    /** Podem ser duas: a de ontem, pelas regras antigas, e a de hoje. */
    fun active(versions: List<Version>, today: Long, minute: Int): List<Occurrence> =
        listOf(today, today - 1).mapNotNull { day ->
            val w = at(versions, day) ?: return@mapNotNull null
            val since = ((today - day) * 1440).toInt() + minute - w.start
            val length = (w.end - w.start + 1440) % 1440
            if (since in 0 until length) Occurrence(day, length - since) else null
        }

    fun encode(v: List<Version>) =
        v.joinToString("|") { "${it.from}:${it.window?.start ?: -1}:${it.window?.end ?: -1}" }

    fun decode(s: String?) = s?.split("|")?.map {
        val (from, start, end) = it.split(":").map(String::toLong)
        Version(from, if (start < 0) null else Window(start.toInt(), end.toInt()))
    } ?: emptyList()
}

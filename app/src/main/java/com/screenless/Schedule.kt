package com.screenless

/** Horário diário em minutos do dia. Pode atravessar a meia-noite. */
data class Window(val start: Int, val end: Int) {
    override fun toString() = "%02d:%02d às %02d:%02d".format(start / 60, start % 60, end / 60, end % 60)
}

data class Version(val from: Long, val window: Window?)

/** Ocorrência em andamento: dia em que começou e minutos que faltam. */
data class Occurrence(val day: Long, val left: Int)

object Schedule {
    fun at(versions: List<Version>, day: Long) = versions.lastOrNull { it.from <= day }?.window

    /** Criar vale na hora (inclusive a ocorrência iniciada ontem); mudar ou apagar, só amanhã. */
    fun change(versions: List<Version>, window: Window?, today: Long): List<Version> {
        val from = if (at(versions, today) == null && window != null) today - 1 else today + 1
        return (versions.filter { it.from < from } + Version(from, window)).takeLast(3)
    }

    fun active(versions: List<Version>, today: Long, minute: Int): Occurrence? {
        for (day in listOf(today, today - 1)) {
            val w = at(versions, day) ?: continue
            val since = ((today - day) * 1440).toInt() + minute - w.start
            val length = (w.end - w.start + 1440) % 1440
            if (since in 0 until length) return Occurrence(day, length - since)
        }
        return null
    }

    fun encode(v: List<Version>) =
        v.joinToString("|") { "${it.from}:${it.window?.start ?: -1}:${it.window?.end ?: -1}" }

    fun decode(s: String?) = s?.split("|")?.map {
        val (from, start, end) = it.split(":").map(String::toLong)
        Version(from, if (start < 0) null else Window(start.toInt(), end.toInt()))
    } ?: emptyList()
}

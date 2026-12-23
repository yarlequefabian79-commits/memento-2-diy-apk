package com.example.ai

import com.example.data.model.ChecklistMode
import com.example.util.AgendaDate
import com.example.util.AgendaTime
import com.example.util.DateTimeUtils
import java.text.Normalizer
import java.util.Calendar
import java.util.Locale

enum class TaskChangePermission {
    CREATIVE_ALLOWED,
    SURVIVAL_ONCE_ALLOWED,
    SURVIVAL_EXHAUSTED,
    HARDCORE_LOCKED,
    HARDCORE_LOST
}

data class ParsedDateTimeChange(
    val newDate: AgendaDate?,
    val newTime: AgendaTime?,
    val resolvedDate: AgendaDate,
    val resolvedTime: AgendaTime,
    val resolvedMillis: Long
)

data class TaskCommandMatch(
    val item: OrganizedTask,
    val permission: TaskChangePermission,
    val modeExplanation: String,
    val proposedChange: ParsedDateTimeChange?
)

data class TaskCommandEvaluation(
    val query: String,
    val extractedName: String,
    val matches: List<TaskCommandMatch>
)

object TaskNameChangeParser {

    private val diacriticsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val leadingVerbs = setOf(
        "cambiar", "cambia", "mover", "mueve", "reprogramar", "reprograma",
        "posponer", "pospon", "editar", "edita", "pasar", "pasa",
        "poner", "pon", "actualizar", "actualiza", "ajustar", "ajusta"
    )
    private val stopWords = setOf(
        "a", "al", "de", "del", "el", "la", "las", "los", "para", "en",
        "por", "un", "una", "mi", "mis", "tarea", "tareas", "dia", "hora",
        "fecha", "que", "quiero", "quieres", "favor"
    )

    private val monthMap = mapOf(
        "enero" to 1, "ene" to 1,
        "febrero" to 2, "feb" to 2,
        "marzo" to 3, "mar" to 3,
        "abril" to 4, "abr" to 4,
        "mayo" to 5, "may" to 5,
        "junio" to 6, "jun" to 6,
        "julio" to 7, "jul" to 7,
        "agosto" to 8, "ago" to 8,
        "septiembre" to 9, "setiembre" to 9, "sep" to 9, "set" to 9,
        "octubre" to 10, "oct" to 10,
        "noviembre" to 11, "nov" to 11,
        "diciembre" to 12, "dic" to 12
    )

    private val weekdayMap = mapOf(
        "lunes" to Calendar.MONDAY,
        "martes" to Calendar.TUESDAY,
        "miercoles" to Calendar.WEDNESDAY,
        "jueves" to Calendar.THURSDAY,
        "viernes" to Calendar.FRIDAY,
        "sabado" to Calendar.SATURDAY,
        "domingo" to Calendar.SUNDAY
    )

    private val numericDateRegex = Regex("\\b(\\d{1,2})[/\\-](\\d{1,2})(?:[/\\-](\\d{2,4}))?\\b")
    private val namedDateRegex = Regex(
        "\\b(\\d{1,2})\\s+(?:de\\s+)?(enero|ene|febrero|feb|marzo|mar|abril|abr|mayo|may|junio|jun|julio|jul|agosto|ago|septiembre|setiembre|sep|set|octubre|oct|noviembre|nov|diciembre|dic)(?:\\s+(?:de\\s+)?(\\d{4}))?\\b"
    )
    private val relativeDateRegex = Regex("\\b(pasado manana|manana|hoy)\\b")
    private val weekdayRegex = Regex("\\b(lunes|martes|miercoles|jueves|viernes|sabado|domingo)\\b")

    private val timeAmPmRegex = Regex("(?:a\\s+las?\\s+)?\\b(\\d{1,2})(?::(\\d{2}))?\\s*(a\\.?\\s*m\\.?|p\\.?\\s*m\\.?)\\b")
    private val time24Regex = Regex("(?:a\\s+las?\\s+)?\\b(\\d{1,2}):(\\d{2})\\b")
    private val timeALasRegex = Regex("\\ba\\s+las?\\s+(\\d{1,2})\\b")

    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        return diacriticsRegex.replace(decomposed, "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun evaluatePermission(item: OrganizedTask): Pair<TaskChangePermission, String> = when {
        item.isLostHardcore ->
            TaskChangePermission.HARDCORE_LOST to
                "Upss, estás muerto. Es Hardcore, ya venció y está bloqueada. No permite cambios."
        item.task.mode == ChecklistMode.HARDCORE ->
            TaskChangePermission.HARDCORE_LOCKED to
                "Upss, estás muerto. Es modo Hardcore (0 cambios permitidos). Solo puedes marcarla como realizada."
        item.task.mode == ChecklistMode.SURVIVAL && item.task.rescheduleCount < 1 ->
            TaskChangePermission.SURVIVAL_ONCE_ALLOWED to
                "Modo Supervivencia: ¿qué deseas cambiar en «${item.task.title}»? ¿El día o la hora? (Solo 1 cambio disponible)."
        item.task.mode == ChecklistMode.SURVIVAL ->
            TaskChangePermission.SURVIVAL_EXHAUSTED to
                "Upss, estás muerto. Ya usaste tu único cambio en Supervivencia (0 de 1 restantes)."
        else ->
            TaskChangePermission.CREATIVE_ALLOWED to
                "Modo Creativo: ¿qué deseas cambiar en «${item.task.title}»? ¿El día o la hora? (Sin límite, o puedes quitarla)."
    }

    fun evaluateCommand(
        rawQuery: String,
        allCandidates: List<OrganizedTask>,
        nowMillis: Long
    ): TaskCommandEvaluation {
        val query = rawQuery.trim()
        if (query.isEmpty()) {
            return TaskCommandEvaluation(query = "", extractedName = "", matches = emptyList())
        }

        val normalized = normalize(query)
        val todayLima = AgendaDate.fromMillis(nowMillis)

        var working = normalized
        val parsedDate = parseDate(working, todayLima) { matched ->
            working = working.replaceFirst(matched, " ")
        }
        val parsedTime = parseTime(working) { matched ->
            working = working.replaceFirst(matched, " ")
        }

        val extractedTokens = working
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { token ->
                token.isNotBlank() && token !in leadingVerbs && token !in stopWords
            }
        val extractedName = extractedTokens.joinToString(" ").trim()

        val scoredMatches = allCandidates.mapNotNull { item ->
            val normTitle = normalize(item.task.title)
            val score = matchScore(normTitle, extractedName, extractedTokens, normalized)
            if (score <= 0) return@mapNotNull null

            val (permission, explanation) = evaluatePermission(item)
            val proposed = if (parsedDate != null || parsedTime != null) {
                val baseMillis = item.task.dueAtMillis ?: (nowMillis + 3_600_000L)
                val resolvedDate = parsedDate ?: AgendaDate.fromMillis(baseMillis)
                val resolvedTime = parsedTime ?: AgendaTime.fromMillis(baseMillis)
                ParsedDateTimeChange(
                    newDate = parsedDate,
                    newTime = parsedTime,
                    resolvedDate = resolvedDate,
                    resolvedTime = resolvedTime,
                    resolvedMillis = resolvedDate.toMillis(resolvedTime.hour, resolvedTime.minute)
                )
            } else {
                null
            }

            Triple(
                score,
                if (item.isLostHardcore) 1 else 0,
                TaskCommandMatch(
                    item = item,
                    permission = permission,
                    modeExplanation = explanation,
                    proposedChange = proposed
                )
            )
        }.sortedWith(
            compareByDescending<Triple<Int, Int, TaskCommandMatch>> { it.first }
                .thenBy { it.second }
                .thenBy { it.third.item.rank }
        ).map { it.third }

        return TaskCommandEvaluation(
            query = query,
            extractedName = extractedName,
            matches = scoredMatches
        )
    }

    private fun matchScore(
        normTitle: String,
        extractedName: String,
        extractedTokens: List<String>,
        fullNormalized: String
    ): Int {
        if (normTitle.isEmpty()) return 0
        if (extractedName.isNotEmpty()) {
            if (normTitle == extractedName) return 100
            if (normTitle.contains(extractedName)) return 85
            if (extractedName.contains(normTitle)) return 80
            val titleTokens = normTitle.split(Regex("\\s+")).filter { it.isNotBlank() }.toSet()
            val hits = extractedTokens.count { token ->
                titleTokens.any { it == token || (token.length >= 3 && it.contains(token)) }
            }
            if (hits > 0) {
                return (hits * 60) / extractedTokens.size.coerceAtLeast(1)
            }
        }
        return if (fullNormalized.contains(normTitle)) 70 else 0
    }

    private fun parseDate(
        input: String,
        todayLima: AgendaDate,
        onConsumed: (String) -> Unit
    ): AgendaDate? {
        namedDateRegex.find(input)?.let { match ->
            val day = match.groupValues[1].toIntOrNull() ?: return@let
            val month = monthMap[match.groupValues[2]] ?: return@let
            val year = match.groupValues[3].toIntOrNull() ?: todayLima.year
            var candidate = safeDate(year, month, day) ?: return@let
            if (match.groupValues[3].isEmpty() && candidate < todayLima) {
                candidate = safeDate(year + 1, month, day) ?: candidate
            }
            onConsumed(match.value)
            return candidate
        }

        numericDateRegex.find(input)?.let { match ->
            val day = match.groupValues[1].toIntOrNull() ?: return@let
            val month = match.groupValues[2].toIntOrNull() ?: return@let
            val rawYear = match.groupValues[3]
            val year = when (rawYear.length) {
                2 -> 2000 + (rawYear.toIntOrNull() ?: return@let)
                4 -> rawYear.toIntOrNull() ?: return@let
                else -> todayLima.year
            }
            var candidate = safeDate(year, month, day) ?: return@let
            if (rawYear.isEmpty() && candidate < todayLima) {
                candidate = safeDate(year + 1, month, day) ?: candidate
            }
            onConsumed(match.value)
            return candidate
        }

        relativeDateRegex.find(input)?.let { match ->
            val offset = when (match.groupValues[1]) {
                "pasado manana" -> 2
                "manana" -> 1
                else -> 0
            }
            onConsumed(match.value)
            return todayLima.plusDays(offset)
        }

        weekdayRegex.find(input)?.let { match ->
            val targetDow = weekdayMap[match.groupValues[1]] ?: return@let
            val cal = todayLima.toCalendar(12, 0)
            val currentDow = cal.get(Calendar.DAY_OF_WEEK)
            var delta = (targetDow - currentDow + 7) % 7
            if (delta == 0) delta = 7
            onConsumed(match.value)
            return todayLima.plusDays(delta)
        }

        return null
    }

    private fun parseTime(
        input: String,
        onConsumed: (String) -> Unit
    ): AgendaTime? {
        timeAmPmRegex.find(input)?.let { match ->
            val rawHour = match.groupValues[1].toIntOrNull() ?: return@let
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            val periodRaw = match.groupValues[3]
            if (rawHour !in 1..12 || minute !in 0..59) return@let
            val isPm = periodRaw.startsWith("p")
            val hour24 = when {
                isPm && rawHour < 12 -> rawHour + 12
                !isPm && rawHour == 12 -> 0
                else -> rawHour
            }
            onConsumed(match.value)
            return AgendaTime(hour24, minute)
        }

        time24Regex.find(input)?.let { match ->
            val hour = match.groupValues[1].toIntOrNull() ?: return@let
            val minute = match.groupValues[2].toIntOrNull() ?: return@let
            if (hour !in 0..23 || minute !in 0..59) return@let
            onConsumed(match.value)
            return AgendaTime(hour, minute)
        }

        timeALasRegex.find(input)?.let { match ->
            val hour = match.groupValues[1].toIntOrNull() ?: return@let
            if (hour !in 0..23) return@let
            onConsumed(match.value)
            return AgendaTime(hour, 0)
        }

        return null
    }

    private fun safeDate(year: Int, month: Int, day: Int): AgendaDate? {
        if (month !in 1..12 || day !in 1..31) return null
        val cal = Calendar.getInstance(com.example.util.LIMA_TIMEZONE).apply {
            isLenient = false
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return runCatching {
            cal.timeInMillis
            AgendaDate(year, month, day)
        }.getOrNull()
    }
}

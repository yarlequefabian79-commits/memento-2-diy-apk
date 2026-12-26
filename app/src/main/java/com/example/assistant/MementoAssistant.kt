package com.example.assistant

import com.example.data.model.ChecklistMode
import com.example.data.model.ChecklistTaskEntity
import com.example.util.LIMA_TIMEZONE
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

data class AssistantActions(
    val reprogramar: Boolean,
    val quitar: Boolean,
    val etiquetaReprogramar: String?
)

data class AssistantSuggestion(
    val tarea: ChecklistTaskEntity,
    val minutos: Double,
    val vencida: Boolean,
    val puntaje: Double,
    val motivo: String,
    val acciones: AssistantActions
)

data class AssistantPlan(
    val primera: AssistantSuggestion?,
    val despues: List<AssistantSuggestion>,
    val perdidas: List<ChecklistTaskEntity>,
    val sinFecha: List<ChecklistTaskEntity> = emptyList(),
    val resumen: String
)

sealed interface RescheduleResult {
    data class Ok(val tarea: ChecklistTaskEntity) : RescheduleResult
    data class Error(val mensaje: String) : RescheduleResult
}

/**
 * Asistente local de Memento (sin IA).
 * Ordena las tareas, indica cuál hacer primero y qué se puede modificar según el modo.
 * Todo se calcula en el dispositivo usando la zona horaria America/Lima (UTC-5).
 */
object MementoAssistant {

    const val ZONA: String = "America/Lima"
    private const val MIN_POR_DIA: Long = 1440L
    private const val TOLERANCIA_EMPATE: Double = 1.0

    private fun peso(mode: ChecklistMode): Double = when (mode) {
        ChecklistMode.HARDCORE -> 2.0
        ChecklistMode.SURVIVAL -> 1.5
        ChecklistMode.CREATIVE -> 1.0
    }

    private fun ordenModo(mode: ChecklistMode): Int = when (mode) {
        ChecklistMode.HARDCORE -> 0
        ChecklistMode.SURVIVAL -> 1
        ChecklistMode.CREATIVE -> 2
    }

    private fun yaReprogramo(tarea: ChecklistTaskEntity): Boolean =
        tarea.rescheduleCount >= 1

    /** Convierte 'YYYY-MM-DD' y 'HH:mm' (hora de Lima, UTC-5) a milisegundos. */
    fun aTimestampLima(fecha: String, hora: String): Long {
        val (y, m, d) = fecha.split("-").map { it.toInt() }
        val (h, mi) = hora.split(":").map { it.toInt() }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(y, m - 1, d, h + 5, mi, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /** Muestra un momento en hora de Lima, por ejemplo "19/12/2026, 3:46 p. m.". */
    fun formatoLima(ts: Long): String {
        val cal = Calendar.getInstance(LIMA_TIMEZONE).apply { timeInMillis = ts }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val isPm = hour24 >= 12
        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }
        val period = if (isPm) "p. m." else "a. m."
        return String.format(
            Locale.US,
            "%02d/%02d/%04d, %d:%02d %s",
            day,
            month,
            year,
            hour12,
            minute,
            period
        )
    }

    /** 45 -> "45 min", 1418 -> "23 h y 38 min", 10080 -> "7 días". */
    fun tiempoTexto(minutos: Double): String {
        val m = minutos.roundToLong().coerceAtLeast(0L)
        if (m < 60L) return "$m min"
        if (m < MIN_POR_DIA) {
            val h = m / 60L
            val r = m % 60L
            return if (r == 0L) "$h h" else "$h h y $r min"
        }
        val d = m / MIN_POR_DIA
        return if (d == 1L) "1 día" else "$d días"
    }

    private fun motivoDe(
        tarea: ChecklistTaskEntity,
        minutos: Double,
        esPrimera: Boolean
    ): String {
        val tiempo = tiempoTexto(abs(minutos))
        if (minutos < 0.0) {
            if (tarea.mode == ChecklistMode.CREATIVE) {
                return "Venció hace $tiempo. Aún puedes reprogramarla."
            }
            return if (yaReprogramo(tarea)) {
                "Venció hace $tiempo y ya no puedes reprogramarla. Aún puedes hacerla."
            } else {
                "Venció hace $tiempo. Solo puedes reprogramarla una vez."
            }
        }
        return when (tarea.mode) {
            ChecklistMode.HARDCORE ->
                "Es Hardcore y vence en $tiempo. Si vence, se bloquea."
            ChecklistMode.SURVIVAL -> if (yaReprogramo(tarea)) {
                "Es Supervivencia y vence en $tiempo. Ya no puedes reprogramarla."
            } else {
                "Es Supervivencia y vence en $tiempo. Solo puedes reprogramarla una vez."
            }
            ChecklistMode.CREATIVE -> if (esPrimera) {
                "Es la que vence más pronto ($tiempo). Aún puedes reprogramarla."
            } else {
                "Vence en $tiempo. Aún puedes reprogramarla."
            }
        }
    }

    fun accionesPermitidas(tarea: ChecklistTaskEntity): AssistantActions = when (tarea.mode) {
        ChecklistMode.CREATIVE -> AssistantActions(
            reprogramar = true,
            quitar = true,
            etiquetaReprogramar = "Reprogramar"
        )
        ChecklistMode.SURVIVAL -> {
            val puede = !yaReprogramo(tarea)
            AssistantActions(
                reprogramar = puede,
                quitar = false,
                etiquetaReprogramar = if (puede) "Reprogramar (1 vez)" else null
            )
        }
        ChecklistMode.HARDCORE -> AssistantActions(
            reprogramar = false,
            quitar = false,
            etiquetaReprogramar = null
        )
    }

    /** Reprograma una tarea respetando las reglas de su modo y exigiendo fecha futura. */
    fun reprogramar(
        tarea: ChecklistTaskEntity,
        nuevoVence: Long,
        ahora: Long = System.currentTimeMillis()
    ): RescheduleResult {
        if (!accionesPermitidas(tarea).reprogramar) {
            val mensaje = if (tarea.mode == ChecklistMode.HARDCORE) {
                "Las tareas Hardcore no se pueden reprogramar."
            } else {
                "Esta tarea ya se reprogramó una vez."
            }
            return RescheduleResult.Error(mensaje)
        }
        if (nuevoVence <= ahora) {
            return RescheduleResult.Error("La nueva fecha y hora debe ser futura.")
        }
        return RescheduleResult.Ok(
            tarea.copy(
                dueAtMillis = nuevoVence,
                rescheduleCount = tarea.rescheduleCount + 1
            )
        )
    }

    /**
     * Calcula el plan: qué hacer primero y en qué orden seguir.
     *
     * Reglas:
     * 1. Solo tareas sin hacer.
     * 2. Hardcore vencidas están bloqueadas: van a "perdidas".
     * 3. Primero las vencidas que aún se pueden hacer (la que venció más recientemente va antes).
     * 4. Luego las demás, por minutos restantes divididos entre el peso del modo (menor = antes).
     *    Empate (< 1 min): Hardcore, Supervivencia, Creativo.
     */
    fun planear(
        tareas: List<ChecklistTaskEntity>,
        ahora: Long = System.currentTimeMillis()
    ): AssistantPlan {
        val pendientes = tareas.filter { !it.isCompleted }
        val perdidas = pendientes.filter {
            it.mode == ChecklistMode.HARDCORE && it.dueAtMillis != null && it.dueAtMillis < ahora
        }
        val sinFecha = pendientes.filter { it.dueAtMillis == null }
        val activas = pendientes.filter {
            val due = it.dueAtMillis ?: return@filter false
            !(it.mode == ChecklistMode.HARDCORE && due < ahora)
        }

        data class BaseItem(
            val tarea: ChecklistTaskEntity,
            val minutos: Double,
            val vencida: Boolean,
            val puntaje: Double
        )

        val base = activas.map { t ->
            val minutos = (t.dueAtMillis!! - ahora) / 60_000.0
            BaseItem(
                tarea = t,
                minutos = minutos,
                vencida = minutos < 0.0,
                puntaje = minutos / peso(t.mode)
            )
        }

        val vencidas = base
            .filter { it.vencida }
            .sortedWith { a, b ->
                val minCmp = b.minutos.compareTo(a.minutos)
                if (minCmp != 0) minCmp else ordenModo(a.tarea.mode).compareTo(ordenModo(b.tarea.mode))
            }

        val conTiempo = base
            .filter { !it.vencida }
            .sortedWith { a, b ->
                if (abs(a.puntaje - b.puntaje) < TOLERANCIA_EMPATE) {
                    ordenModo(a.tarea.mode).compareTo(ordenModo(b.tarea.mode))
                } else {
                    a.puntaje.compareTo(b.puntaje)
                }
            }

        val orden = vencidas + conTiempo
        val sugerencias = orden.mapIndexed { index, item ->
            AssistantSuggestion(
                tarea = item.tarea,
                minutos = item.minutos,
                vencida = item.vencida,
                puntaje = item.puntaje,
                motivo = motivoDe(item.tarea, item.minutos, index == 0),
                acciones = accionesPermitidas(item.tarea)
            )
        }

        return AssistantPlan(
            primera = sugerencias.firstOrNull(),
            despues = if (sugerencias.size > 1) sugerencias.drop(1) else emptyList(),
            perdidas = perdidas,
            sinFecha = sinFecha,
            resumen = resumenTexto(sugerencias, perdidas.size)
        )
    }

    private fun resumenTexto(
        sugerencias: List<AssistantSuggestion>,
        perdidas: Int
    ): String {
        if (sugerencias.isEmpty()) {
            return if (perdidas == 0) {
                "Todo al día. No tienes tareas pendientes."
            } else {
                val verbo = if (perdidas == 1) "se perdió" else "se perdieron"
                "No hay tareas por hacer. $perdidas $verbo por vencer en modo Hardcore."
            }
        }
        val n = sugerencias.size
        val primera = sugerencias[0]
        val pluralTareas = if (n == 1) "tarea pendiente" else "tareas pendientes"
        var texto = "Tienes $n $pluralTareas."
        val tiempo = tiempoTexto(abs(primera.minutos))
        texto += if (primera.vencida) {
            " La más urgente es \"${primera.tarea.title}\": venció hace $tiempo."
        } else {
            " La más urgente es \"${primera.tarea.title}\", vence en $tiempo."
        }
        val reprogramables = sugerencias.count { it.vencida && it.acciones.reprogramar }
        if (reprogramables > 0) {
            texto += if (reprogramables == 1) {
                " 1 está vencida: reprográmala."
            } else {
                " $reprogramables están vencidas: reprográmalas."
            }
        }
        if (perdidas > 0) {
            val verbo = if (perdidas == 1) "se perdió" else "se perdieron"
            texto += " $perdidas $verbo (Hardcore bloqueada)."
        }
        return texto
    }

    /** Respuesta para el botón "¿Qué hago ahora?". */
    fun queHagoAhora(
        tareas: List<ChecklistTaskEntity>,
        ahora: Long = System.currentTimeMillis()
    ): String {
        val primera = planear(tareas, ahora).primera
            ?: return "No tienes tareas pendientes. ¡Buen trabajo!"
        return "Haz primero \"${primera.tarea.title}\". ${primera.motivo}"
    }
}

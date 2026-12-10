package br.com.agendapro.data.calendar

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import br.com.agendapro.data.model.EventoCalendarioExterno
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

class GoogleCalendarSync(private val context: Context) {

    fun temPermissaoLeitura(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Consulta rotinas válidas e feriados do Calendar Provider nativo do Android.
     * Descarta automaticamente eventos recorrentes infinitos antigos (> 90 dias sem UNTIL/COUNT)
     * e mantém separação estrita dos serviços financeiros armazenados no Firestore.
     */
    suspend fun consultarEventosDoMesLocal(
        mes: YearMonth
    ): List<EventoCalendarioExterno> = withContext(Dispatchers.IO) {
        if (!temPermissaoLeitura()) {
            return@withContext emptyList()
        }

        val zone = ZoneId.systemDefault()
        val inicioMesMillis = mes.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val fimMesMillis = mes.atEndOfMonth().atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()
        val limiteAntiguidadeRotinaMillis = LocalDate.now()
            .minusDays(90)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, inicioMesMillis)
        ContentUris.appendId(uriBuilder, fimMesMillis)

        val projecao = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
            CalendarContract.Instances.OWNER_ACCOUNT,
            CalendarContract.Instances.RRULE,
            CalendarContract.Instances.DTSTART
        )

        val selecao = "${CalendarContract.Instances.VISIBLE} = 1"
        val eventos = mutableListOf<EventoCalendarioExterno>()

        runCatching {
            context.contentResolver.query(
                uriBuilder.build(),
                projecao,
                selecao,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idxEventId = cursor.getColumnIndexOrThrow(CalendarContract.Instances.EVENT_ID)
                val idxTitle = cursor.getColumnIndexOrThrow(CalendarContract.Instances.TITLE)
                val idxBegin = cursor.getColumnIndexOrThrow(CalendarContract.Instances.BEGIN)
                val idxEnd = cursor.getColumnIndexOrThrow(CalendarContract.Instances.END)
                val idxAllDay = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ALL_DAY)
                val idxCalName = cursor.getColumnIndexOrThrow(CalendarContract.Instances.CALENDAR_DISPLAY_NAME)
                val idxOwner = cursor.getColumnIndexOrThrow(CalendarContract.Instances.OWNER_ACCOUNT)
                val idxRrule = cursor.getColumnIndexOrThrow(CalendarContract.Instances.RRULE)
                val idxDtStart = cursor.getColumnIndexOrThrow(CalendarContract.Instances.DTSTART)

                while (cursor.moveToNext()) {
                    val eventId = cursor.getLong(idxEventId)
                    val beginMillis = cursor.getLong(idxBegin)
                    val endMillis = cursor.getLong(idxEnd)
                    val diaInteiro = cursor.getInt(idxAllDay) == 1
                    val nomeCalendario = cursor.getString(idxCalName).orEmpty()
                    val ownerAccount = cursor.getString(idxOwner).orEmpty()
                    val rrule = cursor.getString(idxRrule).orEmpty()
                    val dtStartOriginal = cursor.getLong(idxDtStart)

                    val ehFeriado = nomeCalendario.contains("feriado", ignoreCase = true) ||
                        nomeCalendario.contains("holiday", ignoreCase = true) ||
                        ownerAccount.contains("holiday", ignoreCase = true)

                    // Regra de discernimento: ignora repetições infinitas antigas (> 90 dias sem UNTIL/COUNT)
                    val ehRepeticaoInfinita = rrule.isNotBlank() &&
                        !rrule.contains("UNTIL=", ignoreCase = true) &&
                        !rrule.contains("COUNT=", ignoreCase = true)

                    val ehRotinaAntigaAbandonada = !ehFeriado &&
                        ehRepeticaoInfinita &&
                        dtStartOriginal > 0L &&
                        dtStartOriginal < limiteAntiguidadeRotinaMillis

                    if (ehRotinaAntigaAbandonada) {
                        continue
                    }

                    val titulo = cursor.getString(idxTitle)
                        ?.takeIf { it.isNotBlank() }
                        ?: if (ehFeriado) "Feriado" else "Compromisso"

                    val (inicio, fim) = if (diaInteiro) {
                        val dataUtc = Instant.ofEpochMilli(beginMillis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        dataUtc.atStartOfDay() to dataUtc.atTime(23, 59)
                    } else {
                        Instant.ofEpochMilli(beginMillis).atZone(zone).toLocalDateTime() to
                            Instant.ofEpochMilli(endMillis).atZone(zone).toLocalDateTime()
                    }

                    eventos.add(
                        EventoCalendarioExterno(
                            id = "${eventId}_$beginMillis",
                            titulo = titulo,
                            inicio = inicio,
                            fim = fim,
                            diaInteiro = diaInteiro,
                            ehFeriado = ehFeriado
                        )
                    )
                }
            }
        }

        eventos.sortedBy { it.inicio }
    }

    suspend fun consultarEventosEFeriadosDoMes(
        @Suppress("UNUSED_PARAMETER") accessToken: String = "",
        mes: YearMonth
    ): List<EventoCalendarioExterno> = consultarEventosDoMesLocal(mes)

    fun filtrarConflitosParaHorario(
        eventosExternos: List<EventoCalendarioExterno>,
        dataHoraDesejada: LocalDateTime,
        duracaoEstimadaMinutos: Long = 60L
    ): List<EventoCalendarioExterno> {
        val fimDesejado = dataHoraDesejada.plusMinutes(duracaoEstimadaMinutos)
        val diaDesejado = dataHoraDesejada.toLocalDate()

        return eventosExternos.filter { evento ->
            if (evento.diaInteiro) {
                evento.inicio.toLocalDate() == diaDesejado
            } else {
                dataHoraDesejada.isBefore(evento.fim) && fimDesejado.isAfter(evento.inicio)
            }
        }
    }
}

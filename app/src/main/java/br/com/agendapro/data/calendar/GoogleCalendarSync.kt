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
     * Consulta eventos e feriados diretamente do Calendar Provider nativo do sistema Android.
     * Funciona 100% offline e sem dependência de OAuth/Google Cloud API.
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
            CalendarContract.Instances.ACCOUNT_NAME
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
                val idxAccount = cursor.getColumnIndexOrThrow(CalendarContract.Instances.ACCOUNT_NAME)

                while (cursor.moveToNext()) {
                    val eventId = cursor.getLong(idxEventId)
                    val beginMillis = cursor.getLong(idxBegin)
                    val endMillis = cursor.getLong(idxEnd)
                    val diaInteiro = cursor.getInt(idxAllDay) == 1
                    val nomeCalendario = cursor.getString(idxCalName).orEmpty()
                    val conta = cursor.getString(idxAccount).orEmpty()

                    val ehFeriado = nomeCalendario.contains("feriado", ignoreCase = true) ||
                        nomeCalendario.contains("holiday", ignoreCase = true) ||
                        conta.contains("holiday", ignoreCase = true)

                    val titulo = cursor.getString(idxTitle)
                        ?.takeIf { it.isNotBlank() }
                        ?: if (ehFeriado) "Feriado" else "Compromisso"

                    val (inicio, fim) = if (diaInteiro) {
                        // Eventos de dia inteiro são armazenados em UTC pelo Android CalendarProvider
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

    /**
     * Mantido por compatibilidade caso alguma chamada antiga ainda passe accessToken.
     */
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

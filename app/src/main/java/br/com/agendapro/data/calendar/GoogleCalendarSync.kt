package br.com.agendapro.data.calendar

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import br.com.agendapro.data.model.EventoCalendarioExterno
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.api.client.http.HttpRequestInitializer
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.client.util.DateTime
import com.google.api.services.calendar.Calendar
import com.google.api.services.calendar.CalendarScopes
import com.google.api.services.calendar.model.Event
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

sealed interface ResultadoAutorizacaoCalendario {
    data class Autorizado(val accessToken: String) : ResultadoAutorizacaoCalendario
    data class PrecisaConsentimento(val intentSenderRequest: IntentSenderRequest) :
        ResultadoAutorizacaoCalendario
}

class GoogleCalendarSync(private val context: Context) {

    companion object {
        // Escopo estritamente de leitura conforme especificação
        private const val ESCOPO_LEITURA = CalendarScopes.CALENDAR_READONLY
        private const val CALENDARIO_FERIADOS_BR =
            "pt.brazilian#holiday@group.v.calendar.google.com"
    }

    /**
     * Solicita autorização OAuth 2.0 com escopo estritamente calendar.readonly.
     * Executado apenas sob demanda enquanto o aplicativo está aberto.
     */
    suspend fun verificarOuSolicitarAutorizacao(): ResultadoAutorizacaoCalendario {
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(ESCOPO_LEITURA)))
            .build()

        val result = Identity.getAuthorizationClient(context)
            .authorize(request)
            .await()

        return if (result.hasResolution()) {
            val pendingIntent = result.pendingIntent
                ?: throw IllegalStateException("PendingIntent de autorização ausente.")
            ResultadoAutorizacaoCalendario.PrecisaConsentimento(
                IntentSenderRequest.Builder(pendingIntent.intentSender).build()
            )
        } else {
            val token = result.accessToken
                ?: throw IllegalStateException("Token de acesso do Google Calendar indisponível.")
            ResultadoAutorizacaoCalendario.Autorizado(token)
        }
    }

    fun extrairTokenDoResultado(resultCode: Int, data: Intent?): String? {
        if (resultCode != Activity.RESULT_OK || data == null) return null
        val authResult: AuthorizationResult = Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(data)
        return authResult.accessToken
    }

    /**
     * Consulta eventos da agenda principal e feriados nacionais no mês selecionado.
     * Nenhuma operação de escrita é realizada.
     */
    suspend fun consultarEventosEFeriadosDoMes(
        accessToken: String,
        mes: YearMonth
    ): List<EventoCalendarioExterno> = withContext(Dispatchers.IO) {
        val service = criarClienteCalendar(accessToken)
        val zone = ZoneId.systemDefault()

        val inicioMes = mes.atDay(1).atStartOfDay(zone).toInstant()
        val fimMes = mes.atEndOfMonth().atTime(23, 59, 59).atZone(zone).toInstant()

        val timeMin = DateTime(inicioMes.toEpochMilli())
        val timeMax = DateTime(fimMes.toEpochMilli())

        val eventosPrimarios = runCatching {
            service.events().list("primary")
                .setTimeMin(timeMin)
                .setTimeMax(timeMax)
                .setSingleEvents(true)
                .setOrderBy("startTime")
                .execute()
                .items
                .orEmpty()
        }.getOrDefault(emptyList())

        val feriados = runCatching {
            service.events().list(CALENDARIO_FERIADOS_BR)
                .setTimeMin(timeMin)
                .setTimeMax(timeMax)
                .setSingleEvents(true)
                .setOrderBy("startTime")
                .execute()
                .items
                .orEmpty()
        }.getOrDefault(emptyList())

        val convertidosPrimarios = eventosPrimarios.mapNotNull { converterEvento(it, ehFeriado = false) }
        val convertidosFeriados = feriados.mapNotNull { converterEvento(it, ehFeriado = true) }

        (convertidosPrimarios + convertidosFeriados).sortedBy { it.inicio }
    }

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

    private fun criarClienteCalendar(accessToken: String): Calendar {
        val initializer = HttpRequestInitializer { request ->
            request.headers.authorization = "Bearer $accessToken"
            request.connectTimeout = 15_000
            request.readTimeout = 15_000
        }

        return Calendar.Builder(
            NetHttpTransport(),
            GsonFactory.getDefaultInstance(),
            initializer
        )
            .setApplicationName("AgendaPro")
            .build()
    }

    private fun converterEvento(
        event: Event,
        ehFeriado: Boolean
    ): EventoCalendarioExterno? {
        val zone = ZoneId.systemDefault()
        val id = event.id ?: return null
        val titulo = event.summary ?: if (ehFeriado) "Feriado" else "Compromisso"

        val startDateTime = event.start?.dateTime
        val endDateTime = event.end?.dateTime
        if (startDateTime != null && endDateTime != null) {
            val inicio = Instant.ofEpochMilli(startDateTime.value)
                .atZone(zone)
                .toLocalDateTime()
            val fim = Instant.ofEpochMilli(endDateTime.value)
                .atZone(zone)
                .toLocalDateTime()

            return EventoCalendarioExterno(
                id = id,
                titulo = titulo,
                inicio = inicio,
                fim = fim,
                diaInteiro = false,
                ehFeriado = ehFeriado
            )
        }

        val startDate = event.start?.date?.toStringRfc3339() ?: return null
        val data = LocalDate.parse(startDate)
        return EventoCalendarioExterno(
            id = id,
            titulo = titulo,
            inicio = data.atStartOfDay(),
            fim = data.atTime(23, 59),
            diaInteiro = true,
            ehFeriado = ehFeriado
        )
    }
}

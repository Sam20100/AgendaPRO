package br.com.agendapro.data.ai

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import br.com.agendapro.BuildConfig
import br.com.agendapro.data.model.ConfiancaExtracao
import br.com.agendapro.data.model.ExtracaoVozResultado
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.Schema
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class GeminiAudioParser(
    private val context: Context,
    private val apiKey: String = BuildConfig.GEMINI_API_KEY
) {
    private var mediaRecorder: MediaRecorder? = null
    private var arquivoAudioAtual: File? = null

    private val schemaResposta = Schema.obj(
        name = "servico_agendado",
        description = "Dados estruturados extraídos do comando de voz do trabalhador autônomo",
        Schema.str(
            name = "titulo",
            description = "Descrição objetiva e clara do serviço a ser prestado"
        ),
        Schema.str(
            name = "dataHoraISO",
            description = "Data e hora exatas do agendamento no formato YYYY-MM-DDTHH:mm:ss"
        ),
        Schema.double(
            name = "valor",
            description = "Valor monetário do serviço em reais (0.0 se não mencionado)"
        ),
        Schema.bool(
            name = "horarioInferido",
            description = "true se o horário não foi dito explicitamente e precisou ser inferido; false se foi informado"
        ),
        Schema.enum(
            name = "confiancaExtracao",
            description = "Nível de confiança da extração com base na clareza do áudio",
            values = listOf("ALTA", "MEDIA", "BAIXA")
        )
    )

    private val modeloGemini by lazy {
        GenerativeModel(
            modelName = "gemini-2.5-flash",
            apiKey = apiKey,
            generationConfig = generationConfig {
                temperature = 0.1f
                responseMimeType = "application/json"
                responseSchema = schemaResposta
            }
        )
    }

    fun iniciarGravacao(): File {
        liberarGravadorSemSalvar()

        val arquivo = File(
            context.cacheDir,
            "agendapro_voz_${System.currentTimeMillis()}.m4a"
        )

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        recorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(96000)
            setAudioSamplingRate(44100)
            setOutputFile(arquivo.absolutePath)
            prepare()
            start()
        }

        mediaRecorder = recorder
        arquivoAudioAtual = arquivo
        return arquivo
    }

    fun pararGravacao(): File? {
        val recorder = mediaRecorder ?: return null
        val arquivo = arquivoAudioAtual
        return try {
            recorder.stop()
            arquivo
        } catch (_: RuntimeException) {
            // Ocorre se o usuário soltou o botão rápido demais (< ~300ms)
            arquivo?.delete()
            null
        } finally {
            recorder.release()
            mediaRecorder = null
            arquivoAudioAtual = null
        }
    }

    fun cancelarGravacao() {
        liberarGravadorSemSalvar()
    }

    private fun liberarGravadorSemSalvar() {
        try {
            mediaRecorder?.apply {
                runCatching { stop() }
                release()
            }
        } finally {
            mediaRecorder = null
            arquivoAudioAtual?.delete()
            arquivoAudioAtual = null
        }
    }

    suspend fun extrairServicoDoAudio(arquivoAudio: File): ExtracaoVozResultado =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                throw IllegalStateException(
                    "Chave GEMINI_API_KEY não configurada em local.properties."
                )
            }

            try {
                val bytesAudio = arquivoAudio.readBytes()
                if (bytesAudio.isEmpty()) {
                    throw IllegalArgumentException("Áudio gravado está vazio.")
                }

                val agora = ZonedDateTime.now()
                val localePtBr = Locale("pt", "BR")
                val diaSemanaAtual = agora.dayOfWeek.getDisplayName(TextStyle.FULL, localePtBr)
                val dataAtual = agora.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                val horaAtual = agora.format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                val fusoHorario = agora.zone.id

                val promptTemporal = """
                    Você é um assistente de agendamento para trabalhadores autônomos no Brasil.
                    Ouça o áudio do usuário e extraia os dados do serviço.

                    CONTEXTO TEMPORAL ATUAL DO DISPOSITIVO (OBRIGATÓRIO PARA REFERÊNCIA):
                    - Data atual: $dataAtual
                    - Hora atual: $horaAtual
                    - Dia da semana atual: $diaSemanaAtual
                    - Fuso horário: $fusoHorario

                    REGRAS DE EXTRAÇÃO:
                    1. Converta expressões relativas como "hoje", "amanhã", "depois de amanhã", "próxima sexta", "semana que vem" para a data exata no formato YYYY-MM-DDTHH:mm:ss usando o contexto temporal acima.
                    2. Se o usuário mencionar apenas o período (ex.: "de manhã", "à tarde") ou não informar horário, assuma um horário comercial padrão (09:00:00 para manhã/sem horário, 14:00:00 para tarde, 19:00:00 para noite) e marque horarioInferido = true. Caso o horário tenha sido dito explicitamente, marque horarioInferido = false.
                    3. Para o campo valor, extraia o número em reais (ex.: "cento e cinquenta reais" -> 150.0). Se nenhum valor for citado, retorne 0.0.
                    4. Classifique confiancaExtracao como ALTA, MEDIA ou BAIXA conforme a clareza da fala e completude dos dados.
                """.trimIndent()

                val inputContent = content {
                    blob("audio/mp4", bytesAudio)
                    text(promptTemporal)
                }

                val response = modeloGemini.generateContent(inputContent)
                val jsonText = response.text
                    ?: throw IllegalStateException("O modelo Gemini não retornou resposta.")

                parseRespostaJson(jsonText)
            } finally {
                arquivoAudio.delete()
            }
        }

    private fun parseRespostaJson(jsonRaw: String): ExtracaoVozResultado {
        val jsonLimpo = jsonRaw
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val obj = JSONObject(jsonLimpo)
        val titulo = obj.optString("titulo", "").trim()
        val dataHoraISO = obj.optString("dataHoraISO", "").trim()
        val valor = obj.optDouble("valor", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
        val horarioInferido = obj.optBoolean("horarioInferido", false)
        val confiancaStr = obj.optString("confiancaExtracao", "MEDIA").uppercase()
        val confianca = runCatching { ConfiancaExtracao.valueOf(confiancaStr) }
            .getOrDefault(ConfiancaExtracao.MEDIA)

        return ExtracaoVozResultado(
            titulo = titulo,
            dataHoraISO = dataHoraISO,
            valor = valor,
            horarioInferido = horarioInferido,
            confiancaExtracao = confianca
        )
    }
}

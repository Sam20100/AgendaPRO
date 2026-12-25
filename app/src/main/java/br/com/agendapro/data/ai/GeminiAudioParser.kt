package br.com.agendapro.data.ai

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Base64
import br.com.agendapro.BuildConfig
import br.com.agendapro.data.model.ConfiancaExtracao
import br.com.agendapro.data.model.ExtracaoVozResultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class GeminiAudioParser(
    private val context: Context,
    private val apiKey: String = BuildConfig.GEMINI_API_KEY
) {
    companion object {
        private const val MODEL_NAME = "gemini-3.5-flash-lite"
        private const val ENDPOINT_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"
        private const val MAX_AUDIO_DURATION_MS = 60_000
        private const val MAX_AUDIO_BYTES = 5L * 1024 * 1024 // 5 MB
    }

    private var mediaRecorder: MediaRecorder? = null
    private var arquivoAudioAtual: File? = null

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
            setMaxDuration(MAX_AUDIO_DURATION_MS)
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
            val chaveLimpa = apiKey.trim()
            if (chaveLimpa.isBlank()) {
                throw IllegalStateException("Chave GEMINI_API_KEY não configurada.")
            }

            try {
                if (!arquivoAudio.exists() || arquivoAudio.length() == 0L) {
                    throw IllegalArgumentException("Áudio gravado está vazio.")
                }
                if (arquivoAudio.length() > MAX_AUDIO_BYTES) {
                    throw IllegalArgumentException("Áudio excede o limite permitido de 5 MB.")
                }

                val bytesAudio = arquivoAudio.readBytes()
                val audioBase64 = Base64.encodeToString(bytesAudio, Base64.NO_WRAP)

                val agora = ZonedDateTime.now()
                val localePtBr = Locale.forLanguageTag("pt-BR")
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

                val payloadJson = construirPayloadRest(promptTemporal, audioBase64)
                val respostaBruta = enviarRequisicaoGemini(chaveLimpa, payloadJson)
                val textoJsonModelo = extrairTextoDaRespostaRest(respostaBruta)

                parseRespostaJson(textoJsonModelo)
            } finally {
                arquivoAudio.delete()
            }
        }

    private fun construirPayloadRest(prompt: String, audioBase64: String): String {
        val inlineData = JSONObject().apply {
            put("mime_type", "audio/mp4")
            put("data", audioBase64)
        }

        val partAudio = JSONObject().apply {
            put("inline_data", inlineData)
        }

        val partTexto = JSONObject().apply {
            put("text", prompt)
        }

        val contentObj = JSONObject().apply {
            put("parts", JSONArray().apply {
                put(partAudio)
                put(partTexto)
            })
        }

        val schemaProperties = JSONObject().apply {
            put("titulo", JSONObject().apply {
                put("type", "STRING")
                put("description", "Descrição objetiva e clara do serviço a ser prestado")
            })
            put("dataHoraISO", JSONObject().apply {
                put("type", "STRING")
                put("description", "Data e hora exatas do agendamento no formato YYYY-MM-DDTHH:mm:ss")
            })
            put("valor", JSONObject().apply {
                put("type", "NUMBER")
                put("description", "Valor monetário do serviço em reais (0.0 se não mencionado)")
            })
            put("horarioInferido", JSONObject().apply {
                put("type", "BOOLEAN")
                put("description", "true se o horário não foi dito explicitamente; false se foi informado")
            })
            put("confiancaExtracao", JSONObject().apply {
                put("type", "STRING")
                put("enum", JSONArray(listOf("ALTA", "MEDIA", "BAIXA")))
                put("description", "Nível de confiança da extração com base na clareza do áudio")
            })
        }

        val responseSchema = JSONObject().apply {
            put("type", "OBJECT")
            put("properties", schemaProperties)
            put("required", JSONArray(listOf(
                "titulo",
                "dataHoraISO",
                "valor",
                "horarioInferido",
                "confiancaExtracao"
            )))
        }

        val generationConfig = JSONObject().apply {
            put("temperature", 0.1)
            put("response_mime_type", "application/json")
            put("response_schema", responseSchema)
        }

        return JSONObject().apply {
            put("contents", JSONArray().put(contentObj))
            put("generationConfig", generationConfig)
        }.toString()
    }

    private fun enviarRequisicaoGemini(apiKey: String, jsonBody: String): String {
        val url = URL(ENDPOINT_URL)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("x-goog-api-key", apiKey)
            connectTimeout = 25_000
            readTimeout = 45_000
            doOutput = true
        }

        return try {
            connection.outputStream.use { os ->
                os.write(jsonBody.toByteArray(Charsets.UTF_8))
            }

            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""

            if (statusCode !in 200..299) {
                val mensagemErro = runCatching {
                    JSONObject(responseText)
                        .optJSONObject("error")
                        ?.optString("message")
                        ?.takeIf { it.isNotBlank() }
                }.getOrNull() ?: responseText.ifBlank { "Erro HTTP $statusCode" }

                throw IllegalStateException("Erro Gemini ($statusCode):$mensagemErro")
            }

            responseText
        } finally {
            connection.disconnect()
        }
    }

    private fun extrairTextoDaRespostaRest(respostaBruta: String): String {
        val root = JSONObject(respostaBruta)
        val candidates = root.optJSONArray("candidates")
            ?: throw IllegalStateException("Resposta da API sem candidatos.")

        if (candidates.length() == 0) {
            throw IllegalStateException("Nenhum resultado retornado pelo modelo.")
        }

        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts")
            ?: throw IllegalStateException("Conteúdo vazio na resposta do modelo.")

        for (i in 0 until parts.length()) {
            val texto = parts.getJSONObject(i).optString("text", "")
            if (texto.isNotBlank()) {
                return texto
            }
        }

        throw IllegalStateException("O modelo Gemini não retornou texto estruturado.")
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
        val valor = obj.optDouble("valor", 0.0).let {
            if (it.isNaN() || it.isInfinite() || it < 0.0) 0.0 else it
        }
        val horarioInferido = obj.optBoolean("horarioInferido", false)
        val confiancaStr = obj.optString("confiancaExtracao", "MEDIA").uppercase(Locale.ROOT)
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

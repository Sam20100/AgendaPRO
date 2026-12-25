package br.com.agendapro.data.update

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import br.com.agendapro.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface ResultadoConsultaUpdate {
    data class Disponivel(
        val versaoRemota: String,
        val notasRelease: String,
        val urlDownloadApk: String
    ) : ResultadoConsultaUpdate

    data class Atualizado(val versaoAtual: String) : ResultadoConsultaUpdate
    data class Erro(val mensagem: String) : ResultadoConsultaUpdate
}

sealed interface EstadoDownloadApk {
    data class Baixando(val progressoPercentual: Int) : EstadoDownloadApk
    data class Concluido(val arquivoApk: File) : EstadoDownloadApk
    data class Falha(val mensagem: String) : EstadoDownloadApk
}

class AppUpdateManager(private val context: Context) {

    companion object {
        const val GITHUB_REPO = "Sam20100/AgendaPRO"
        private const val DIRETORIO_UPDATES = "updates"
    }

    private fun obterDiretorioUpdates(): File {
        val dir = File(context.cacheDir, DIRETORIO_UPDATES)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    /**
     * Limpa silenciosamente arquivos temporários e APKs cuja versão seja menor ou igual
     * à versão atualmente instalada no dispositivo.
     */
    suspend fun limparApksObsoletos() = withContext(Dispatchers.IO) {
        runCatching {
            val dir = obterDiretorioUpdates()
            val arquivos = dir.listFiles() ?: return@withContext
            val versionCodeInstalado = BuildConfig.VERSION_CODE.toLong()
            val packageManager = context.packageManager

            for (arquivo in arquivos) {
                if (!arquivo.isFile) continue

                if (arquivo.name.endsWith(".tmp", ignoreCase = true)) {
                    arquivo.delete()
                    continue
                }

                if (arquivo.name.endsWith(".apk", ignoreCase = true)) {
                    val info = obterPackageArchiveInfoCompat(packageManager, arquivo.absolutePath)
                    if (info == null) {
                        arquivo.delete()
                        continue
                    }

                    val mesmoApp = info.packageName == BuildConfig.APPLICATION_ID
                    val versaoArquivo = PackageInfoCompat.getLongVersionCode(info)

                    if (!mesmoApp || versaoArquivo <= versionCodeInstalado) {
                        arquivo.delete()
                    }
                }
            }
        }
    }

    suspend fun consultarUltimaRelease(): ResultadoConsultaUpdate = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("https://api.github.com/repos/$GITHUB_REPO/releases/latest")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "AgendaPRO-Android")
            }

            val statusCode = conn.responseCode
            if (statusCode == 404) {
                conn.disconnect()
                return@withContext ResultadoConsultaUpdate.Atualizado(BuildConfig.VERSION_NAME)
            }
            if (statusCode !in 200..299) {
                conn.disconnect()
                return@withContext ResultadoConsultaUpdate.Erro("Erro HTTP $statusCode ao consultar atualizações.")
            }

            val resposta = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(resposta)
            val tagName = json.optString("tag_name", "").removePrefix("v").removePrefix("V").trim()
            val bodyNotas = json.optString("body", "").trim()

            var urlApk: String? = null
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val nomeAsset = asset.optString("name", "")
                    if (nomeAsset.endsWith(".apk", ignoreCase = true)) {
                        urlApk = asset.optString("browser_download_url", "")
                        break
                    }
                }
            }

            if (tagName.isNotEmpty() && ehVersaoMaisNova(remota = tagName, local = BuildConfig.VERSION_NAME)) {
                if (urlApk.isNullOrBlank()) {
                    ResultadoConsultaUpdate.Erro("A release v$tagName foi publicada, mas ainda não possui arquivo .apk anexado.")
                } else {
                    ResultadoConsultaUpdate.Disponivel(
                        versaoRemota = tagName,
                        notasRelease = bodyNotas,
                        urlDownloadApk = urlApk
                    )
                }
            } else {
                ResultadoConsultaUpdate.Atualizado(BuildConfig.VERSION_NAME)
            }
        }.getOrElse { erro ->
            ResultadoConsultaUpdate.Erro(
                "Falha ao consultar GitHub: ${erro.localizedMessage ?: "sem conexão"}"
            )
        }
    }

    fun baixarEValidarApk(urlDownload: String, versaoRemota: String): Flow<EstadoDownloadApk> = flow {
        emit(EstadoDownloadApk.Baixando(0))

        val dir = obterDiretorioUpdates()
        val nomeSanitizado = versaoRemota.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val arquivoDestino = File(dir, "agendapro_v$nomeSanitizado.apk")
        val arquivoTemporario = File(dir, "agendapro_v$nomeSanitizado.apk.tmp")

        if (arquivoTemporario.exists()) arquivoTemporario.delete()

        val conn = (URL(urlDownload).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "AgendaPRO-Android")
        }

        try {
            val statusCode = conn.responseCode
            if (statusCode !in 200..299) {
                emit(EstadoDownloadApk.Falha("Falha no download (HTTP $statusCode)."))
                return@flow
            }

            val tamanhoTotal = conn.contentLengthLong
            var bytesBaixados = 0L
            var ultimoProgressoEmitido = -1

            conn.inputStream.use { input ->
                FileOutputStream(arquivoTemporario).use { output ->
                    val buffer = ByteArray(8 * 1024)
                    var lidos: Int
                    while (input.read(buffer).also { lidos = it } != -1) {
                        output.write(buffer, 0, lidos)
                        bytesBaixados += lidos

                        if (tamanhoTotal > 0L) {
                            val percentual = ((bytesBaixados * 100L) / tamanhoTotal)
                                .toInt()
                                .coerceIn(0, 99)
                            if (percentual != ultimoProgressoEmitido) {
                                ultimoProgressoEmitido = percentual
                                emit(EstadoDownloadApk.Baixando(percentual))
                            }
                        }
                    }
                    output.flush()
                }
            }

            if (arquivoDestino.exists()) arquivoDestino.delete()
            if (!arquivoTemporario.renameTo(arquivoDestino)) {
                emit(EstadoDownloadApk.Falha("Não foi possível preparar o arquivo de instalação."))
                return@flow
            }

            // Validação de segurança: garante que o pacote pertence ao AgendaPRO e é mais recente
            val info = obterPackageArchiveInfoCompat(context.packageManager, arquivoDestino.absolutePath)
            if (info == null || info.packageName != BuildConfig.APPLICATION_ID) {
                arquivoDestino.delete()
                emit(EstadoDownloadApk.Falha("O arquivo baixado não corresponde ao pacote oficial do AgendaPRO."))
                return@flow
            }

            val versionCodeBaixado = PackageInfoCompat.getLongVersionCode(info)
            if (versionCodeBaixado <= BuildConfig.VERSION_CODE.toLong()) {
                arquivoDestino.delete()
                emit(EstadoDownloadApk.Falha("O APK baixado possui versão igual ou inferior à instalada."))
                return@flow
            }

            emit(EstadoDownloadApk.Baixando(100))
            emit(EstadoDownloadApk.Concluido(arquivoDestino))
        } catch (e: Exception) {
            if (arquivoTemporario.exists()) arquivoTemporario.delete()
            emit(EstadoDownloadApk.Falha("Erro durante o download: ${e.localizedMessage ?: "desconhecido"}"))
        } finally {
            conn.disconnect()
        }
    }.flowOn(Dispatchers.IO)

    fun podeInstalarPacotesDesconhecidos(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun abrirConfiguracaoPermissaoInstalacao() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun iniciarInstalacaoApk(arquivoApk: File): Result<Unit> = runCatching {
        if (!arquivoApk.exists() || arquivoApk.length() == 0L) {
            error("Arquivo de instalação ausente ou vazio.")
        }

        val uriSegura: Uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            arquivoApk
        )

        val intentInstalacao = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uriSegura, "application/vnd.android.package-archive")
            clipData = ClipData.newRawUri("AgendaPRO Update", uriSegura)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intentInstalacao)
    }

    @Suppress("DEPRECATION")
    private fun obterPackageArchiveInfoCompat(pm: PackageManager, caminhoApk: String) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(caminhoApk, PackageManager.PackageInfoFlags.of(0))
        } else {
            pm.getPackageArchiveInfo(caminhoApk, 0)
        }

    private fun ehVersaoMaisNova(remota: String, local: String): Boolean {
        val partesRemota = remota.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val partesLocal = local.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val tamanhoMax = maxOf(partesRemota.size, partesLocal.size)

        for (i in 0 until tamanhoMax) {
            val r = partesRemota.getOrElse(i) { 0 }
            val l = partesLocal.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}

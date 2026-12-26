package br.com.agendapro.data.repository

import android.content.Context
import br.com.agendapro.data.model.MetasFinanceirasConfig
import br.com.agendapro.data.model.ResumoTrimestral
import br.com.agendapro.data.model.Servico
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ResultadoConsolidacao(
    val ultimoResumo: ResumoTrimestral?,
    val idsParaExpurgar: List<String>
)

class FechamentoTrimestralRepository(
    context: Context,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_FINANCEIRO,
        Context.MODE_PRIVATE
    )

    private companion object {
        const val PREFS_FINANCEIRO = "agendapro_financeiro_prefs"
        const val KEY_META_3M = "meta_3_meses"
        const val KEY_META_6M = "meta_6_meses"
        const val KEY_META_1A = "meta_1_ano"
        const val KEY_ULTIMO_RESUMO_NOTIFICADO = "ultimo_resumo_notificado"
        const val COLLECTION_USUARIOS = "usuarios"
        const val COLLECTION_RESUMOS = "resumos_trimestrais"
    }

    private fun colecaoResumos(uid: String) = firestore
        .collection(COLLECTION_USUARIOS)
        .document(uid)
        .collection(COLLECTION_RESUMOS)

    // --- Metas Locais (persistidas em String para preservar precisão Double) ---

    private fun lerMetaDouble(chave: String): Double {
        return runCatching {
            prefs.getString(chave, null)?.toDoubleOrNull() ?: 0.0
        }.getOrElse {
            runCatching { prefs.getFloat(chave, 0f).toDouble() }.getOrDefault(0.0)
        }.takeIf { it >= 0.0 && it.isFinite() } ?: 0.0
    }

    fun carregarMetas(): MetasFinanceirasConfig {
        return MetasFinanceirasConfig(
            meta3Meses = lerMetaDouble(KEY_META_3M),
            meta6Meses = lerMetaDouble(KEY_META_6M),
            meta1Ano = lerMetaDouble(KEY_META_1A)
        )
    }

    fun salvarMetas(config: MetasFinanceirasConfig) {
        prefs.edit()
            .putString(KEY_META_3M, config.meta3Meses.coerceAtLeast(0.0).toString())
            .putString(KEY_META_6M, config.meta6Meses.coerceAtLeast(0.0).toString())
            .putString(KEY_META_1A, config.meta1Ano.coerceAtLeast(0.0).toString())
            .apply()
    }

    fun marcarResumoComoExibido(resumoId: String) {
        prefs.edit().putString(KEY_ULTIMO_RESUMO_NOTIFICADO, resumoId).apply()
    }

    fun obterUltimoResumoExibido(): String? {
        return prefs.getString(KEY_ULTIMO_RESUMO_NOTIFICADO, null)
    }

    // --- Leitura e Consolidação Idempotente na Nuvem ---

    suspend fun carregarUltimosResumos(uid: String, limite: Long = 4): List<ResumoTrimestral> {
        return runCatching {
            val snapshot = colecaoResumos(uid)
                .orderBy("id", Query.Direction.DESCENDING)
                .limit(limite)
                .get()
                .await()
            snapshot.documents.mapNotNull { it.toObject(ResumoTrimestral::class.java) }
        }.getOrDefault(emptyList())
    }

    /**
     * Identifica registros anteriores a 90 dias, consolida apenas os lançamentos
     * confirmados ainda não contabilizados (via idsConsolidados), grava na nuvem
     * e retorna o resumo mais recente junto aos IDs seguros para expurgo.
     */
    suspend fun consolidarEExportarTrimestresAntigos(
        uid: String,
        todosServicos: List<Servico>,
        hoje: LocalDate = LocalDate.now()
    ): Result<ResultadoConsolidacao> = runCatching {
        val dataLimite = hoje.minusDays(90)
        val antigosTodos = todosServicos.filter {
            it.toLocalDateTime().toLocalDate().isBefore(dataLimite)
        }

        if (antigosTodos.isEmpty()) {
            return@runCatching ResultadoConsolidacao(
                ultimoResumo = null,
                idsParaExpurgar = emptyList()
            )
        }

        val antigosValidos = antigosTodos.filter { !it.estaCancelado }
        val canceladosAntigosIds = antigosTodos
            .filter { it.estaCancelado && it.id.isNotBlank() }
            .map { it.id }

        val porTrimestre = antigosValidos.groupBy { servico ->
            val data = servico.toLocalDateTime().toLocalDate()
            val trimestre = ((data.monthValue - 1) / 3) + 1
            "${data.year}-Q$trimestre"
        }

        val chavesOrdenadas = porTrimestre.keys.sorted()
        val formatoIso = DateTimeFormatter.ISO_LOCAL_DATE
        val idsParaExpurgar = mutableListOf<String>()
        var ultimoExportado: ResumoTrimestral? = null

        for (chave in chavesOrdenadas) {
            val lista = porTrimestre[chave].orEmpty()
            if (lista.isEmpty()) continue

            val docRef = colecaoResumos(uid).document(chave)
            val existente = docRef.get().await().toObject(ResumoTrimestral::class.java)
            val idsJaConsolidados = existente?.idsConsolidados?.toSet().orEmpty()

            val novosDaLista = lista.filter { it.id.isNotBlank() && it.id !in idsJaConsolidados }

            if (novosDaLista.isEmpty()) {
                // Todos os registros já foram contabilizados em execução anterior;
                // apenas sinaliza os IDs para conclusão do expurgo pendente.
                idsParaExpurgar.addAll(lista.map { it.id }.filter { it.isNotBlank() })
                continue
            }

            // Apenas lançamentos confirmados (estaRealizado) compõem o saldo consolidado;
            // os demais registros antigos entram na lista de expurgo após o commit.
            val entradasNovas = novosDaLista
                .filter { !it.ehSaida && it.estaRealizado }
                .sumOf { it.valor }
            val saidasNovas = novosDaLista
                .filter { it.ehSaida && it.estaRealizado }
                .sumOf { it.valor }

            val totalEntradas = (existente?.totalEntradas ?: 0.0) + entradasNovas
            val totalSaidas = (existente?.totalSaidas ?: 0.0) + saidasNovas
            val primeiraData = novosDaLista.minOf { it.toLocalDateTime().toLocalDate() }
            val ultimaData = novosDaLista.maxOf { it.toLocalDateTime().toLocalDate() }
            val ano = primeiraData.year
            val trimestre = ((primeiraData.monthValue - 1) / 3) + 1

            val dataInicioExistente = existente?.dataInicioIso
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it, formatoIso) }.getOrNull() }
            val dataFimExistente = existente?.dataFimIso
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { LocalDate.parse(it, formatoIso) }.getOrNull() }

            val dataInicioFinal = listOfNotNull(dataInicioExistente, primeiraData).minOrNull() ?: primeiraData
            val dataFimFinal = listOfNotNull(dataFimExistente, ultimaData).maxOrNull() ?: ultimaData

            val idsNovos = novosDaLista.map { it.id }
            val resumoAtualizado = ResumoTrimestral(
                id = chave,
                rotulo = "${trimestre}º Trimestre de $ano",
                ano = ano,
                trimestre = trimestre,
                totalEntradas = totalEntradas,
                totalSaidas = totalSaidas,
                saldoLiquido = totalEntradas - totalSaidas,
                quantidadeLancamentos = (existente?.quantidadeLancamentos ?: 0) + novosDaLista.size,
                dataInicioIso = dataInicioFinal.format(formatoIso),
                dataFimIso = dataFimFinal.format(formatoIso),
                exportadoEmEpochMs = System.currentTimeMillis(),
                idsConsolidados = (idsJaConsolidados + idsNovos).toList()
            )

            docRef.set(resumoAtualizado).await()

            ultimoExportado = resumoAtualizado
            idsParaExpurgar.addAll(lista.map { it.id }.filter { it.isNotBlank() })
        }

        // Os cancelados antigos só são liberados para expurgo após o sucesso de todos os commits.
        idsParaExpurgar.addAll(canceladosAntigosIds)

        ResultadoConsolidacao(
            ultimoResumo = ultimoExportado,
            idsParaExpurgar = idsParaExpurgar.distinct()
        )
    }
}

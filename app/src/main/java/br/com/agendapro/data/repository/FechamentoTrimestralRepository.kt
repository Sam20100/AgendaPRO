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

    // --- Metas Locais ---

    fun carregarMetas(): MetasFinanceirasConfig {
        return MetasFinanceirasConfig(
            meta3Meses = prefs.getFloat(KEY_META_3M, 0f).toDouble(),
            meta6Meses = prefs.getFloat(KEY_META_6M, 0f).toDouble(),
            meta1Ano = prefs.getFloat(KEY_META_1A, 0f).toDouble()
        )
    }

    fun salvarMetas(config: MetasFinanceirasConfig) {
        prefs.edit()
            .putFloat(KEY_META_3M, config.meta3Meses.coerceAtLeast(0.0).toFloat())
            .putFloat(KEY_META_6M, config.meta6Meses.coerceAtLeast(0.0).toFloat())
            .putFloat(KEY_META_1A, config.meta1Ano.coerceAtLeast(0.0).toFloat())
            .apply()
    }

    fun marcarResumoComoExibido(resumoId: String) {
        prefs.edit().putString(KEY_ULTIMO_RESUMO_NOTIFICADO, resumoId).apply()
    }

    fun obterUltimoResumoExibido(): String? {
        return prefs.getString(KEY_ULTIMO_RESUMO_NOTIFICADO, null)
    }

    // --- Consolidação e Envio para a Nuvem ---

    suspend fun carregarUltimosResumos(uid: String, limite: Long = 4): List<ResumoTrimestral> {
        return runCatching {
            val snapshot = colecaoResumos(uid)
                .orderBy("exportadoEmEpochMs", Query.Direction.DESCENDING)
                .limit(limite)
                .get()
                .await()
            snapshot.documents.mapNotNull { it.toObject(ResumoTrimestral::class.java) }
        }.getOrDefault(emptyList())
    }

    /**
     * Identifica registros com mais de 90 dias, agrupa por trimestre,
     * exporta o resumo consolidado para a nuvem e retorna o último resumo gerado.
     */
    suspend fun consolidarEExportarTrimestresAntigos(
        uid: String,
        todosServicos: List<Servico>,
        hoje: LocalDate = LocalDate.now()
    ): Result<ResumoTrimestral?> = runCatching {
        val dataLimite = hoje.minusDays(90)
        val antigos = todosServicos.filter {
            !it.estaCancelado && it.toLocalDateTime().toLocalDate().isBefore(dataLimite)
        }

        if (antigos.isEmpty()) return@runCatching null

        val porTrimestre = antigos.groupBy { servico ->
            val data = servico.toLocalDateTime().toLocalDate()
            val trimestre = ((data.monthValue - 1) / 3) + 1
            "${data.year}-Q$trimestre"
        }

        var ultimoExportado: ResumoTrimestral? = null
        val formatoIso = DateTimeFormatter.ISO_LOCAL_DATE

        for ((chave, lista) in porTrimestre) {
            val primeiraData = lista.minOf { it.toLocalDateTime().toLocalDate() }
            val ultimaData = lista.maxOf { it.toLocalDateTime().toLocalDate() }
            val trimestre = ((primeiraData.monthValue - 1) / 3) + 1

            val totalEntradas = lista.filter { !it.ehSaida && it.estaRealizado }.sumOf { it.valor }
            val totalSaidas = lista.filter { it.ehSaida && it.estaRealizado }.sumOf { it.valor }

            val resumo = ResumoTrimestral(
                id = chave,
                rotulo = "${trimestre}º Trimestre de ${primeiraData.year}",
                ano = primeiraData.year,
                trimestre = trimestre,
                totalEntradas = totalEntradas,
                totalSaidas = totalSaidas,
                saldoLiquido = totalEntradas - totalSaidas,
                quantidadeLancamentos = lista.size,
                dataInicioIso = primeiraData.format(formatoIso),
                dataFimIso = ultimaData.format(formatoIso),
                exportadoEmEpochMs = System.currentTimeMillis()
            )

            colecaoResumos(uid)
                .document(chave)
                .set(resumo)
                .await()

            ultimoExportado = resumo
        }

        ultimoExportado
    }
}

package br.com.agendapro.data.repository

import br.com.agendapro.data.model.OrigemCadastro
import br.com.agendapro.data.model.ResumoFinanceiro
import br.com.agendapro.data.model.Servico
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.util.Date

class ServicoRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    companion object {
        private const val DIAS_RETENCAO = 90L
        private const val TAMANHO_MAX_LOTE_FIRESTORE = 500
    }

    /**
     * Garante sessão autenticada (anônima se ainda não houver usuário logado)
     * para isolar os documentos por UID no Firestore mantendo suporte offline.
     */
    suspend fun garantirUsuarioAutenticado(): String {
        val atual = auth.currentUser
        if (atual != null) return atual.uid
        val result = auth.signInAnonymously().await()
        return result.user?.uid
            ?: throw IllegalStateException("Não foi possível autenticar o usuário no Firebase.")
    }

    private fun colecaoServicos(uid: String): CollectionReference {
        return firestore.collection("usuarios")
            .document(uid)
            .collection("servicos")
    }

    /**
     * Fluxo em tempo real dos serviços.
     * Deve ser coletado apenas enquanto a UI estiver em primeiro plano.
     */
    fun observarServicos(uid: String): Flow<List<Servico>> = callbackFlow {
        val listener = colecaoServicos(uid)
            .orderBy("dataExecucao", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Servico::class.java)?.copy(id = doc.id)
                }.orEmpty()
                trySend(lista)
            }

        awaitClose { listener.remove() }
    }

    /**
     * Política de Expurgo (90 dias):
     * Executada silenciosamente no evento ON_RESUME.
     * Apaga em lotes todos os documentos cuja dataExecucao < (agora - 90 dias).
     */
    suspend fun executarExpurgo90Dias(uid: String): Int {
        val limiteDate = Date.from(
            LocalDateTime.now()
                .minusDays(DIAS_RETENCAO)
                .atZone(ZoneId.systemDefault())
                .toInstant()
        )
        val limiteTimestamp = Timestamp(limiteDate)

        val expirados = colecaoServicos(uid)
            .whereLessThan("dataExecucao", limiteTimestamp)
            .get()
            .await()

        if (expirados.isEmpty) return 0

        var totalRemovido = 0
        expirados.documents.chunked(TAMANHO_MAX_LOTE_FIRESTORE).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { doc -> batch.delete(doc.reference) }
            batch.commit().await()
            totalRemovido += chunk.size
        }
        return totalRemovido
    }

    suspend fun salvarServico(
        uid: String,
        idExistente: String?,
        titulo: String,
        dataHora: LocalDateTime,
        valor: Double,
        concluido: Boolean,
        origem: OrigemCadastro
    ) {
        val zone = ZoneId.systemDefault()
        val execucaoInstant = dataHora.atZone(zone).toInstant()
        val expiraInstant = dataHora.plusDays(DIAS_RETENCAO).atZone(zone).toInstant()

        val dataExecucaoTs = Timestamp(Date.from(execucaoInstant))
        val expiraEmTs = Timestamp(Date.from(expiraInstant))

        val dados = hashMapOf<String, Any>(
            "titulo" to titulo.trim(),
            "dataExecucao" to dataExecucaoTs,
            "valor" to valor,
            "concluido" to concluido,
            "origemCadastro" to origem.name,
            "expiraEm" to expiraEmTs
        )

        val col = colecaoServicos(uid)
        if (idExistente.isNullOrBlank()) {
            col.add(dados).await()
        } else {
            col.document(idExistente).set(dados).await()
        }
    }

    suspend fun alternarConclusao(uid: String, servicoId: String, concluido: Boolean) {
        colecaoServicos(uid)
            .document(servicoId)
            .update("concluido", concluido)
            .await()
    }

    suspend fun excluirServico(uid: String, servicoId: String) {
        colecaoServicos(uid)
            .document(servicoId)
            .delete()
            .await()
    }

    /**
     * Calcula a receita da semana corrente (Domingo a Sábado)
     * e a receita total do mês selecionado no calendário.
     */
    fun calcularResumoFinanceiro(
        servicos: List<Servico>,
        mesSelecionado: YearMonth,
        hoje: LocalDate = LocalDate.now()
    ): ResumoFinanceiro {
        val inicioSemana = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val fimSemana = hoje.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))

        var somaSemana = 0.0
        var qtdSemana = 0
        var somaMes = 0.0
        var qtdMes = 0

        servicos.forEach { servico ->
            val dataServico = servico.toLocalDateTime().toLocalDate()

            if (!dataServico.isBefore(inicioSemana) && !dataServico.isAfter(fimSemana)) {
                somaSemana += servico.valor
                qtdSemana++
            }

            if (YearMonth.from(dataServico) == mesSelecionado) {
                somaMes += servico.valor
                qtdMes++
            }
        }

        return ResumoFinanceiro(
            receitaSemanaAtual = somaSemana,
            receitaMesSelecionado = somaMes,
            totalServicosSemana = qtdSemana,
            totalServicosMes = qtdMes
        )
    }
}

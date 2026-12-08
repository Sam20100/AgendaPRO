package br.com.agendapro.data.repository

import br.com.agendapro.AgendaProApp
import br.com.agendapro.data.model.OrigemCadastro
import br.com.agendapro.data.model.ResumoFinanceiro
import br.com.agendapro.data.model.Servico
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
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
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(AgendaProApp.FIRESTORE_DATABASE_ID),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun getServicosCollection(uid: String) =
        firestore.collection("users").document(uid).collection("servicos")

    suspend fun garantirUsuarioAutenticado(): String {
        val atual = auth.currentUser
        if (atual != null) return atual.uid
        val resultado = auth.signInAnonymously().await()
        return resultado.user?.uid ?: throw IllegalStateException("Falha ao autenticar anonimamente no Firebase.")
    }

    suspend fun executarExpurgo90Dias(uid: String) {
        try {
            val limite = Timestamp(Date(System.currentTimeMillis() - 90L * 24 * 60 * 60 * 1000))
            val antigos = getServicosCollection(uid)
                .whereLessThan("dataExecucao", limite)
                .get()
                .await()

            if (!antigos.isEmpty) {
                val batch = firestore.batch()
                antigos.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        } catch (_: Exception) {
            // Falha silenciosa durante rotina de limpeza offline-first
        }
    }

    fun observarServicos(uid: String): Flow<List<Servico>> = callbackFlow {
        val listener = getServicosCollection(uid)
            .orderBy("dataExecucao", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Servico::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(lista)
            }

        awaitClose { listener.remove() }
    }

    fun calcularResumoFinanceiro(
        servicos: List<Servico>,
        mesSelecionado: YearMonth = YearMonth.now(),
        hoje: LocalDate = LocalDate.now()
    ): ResumoFinanceiro {
        val zone = ZoneId.systemDefault()
        val inicioSemana = hoje.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val fimSemana = hoje.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))

        var receitaSemanaAtual = 0.0
        var receitaMesSelecionado = 0.0
        var totalServicosSemana = 0
        var totalServicosMes = 0

        for (servico in servicos) {
            val dataServico = servico.dataExecucao.toDate()
                .toInstant()
                .atZone(zone)
                .toLocalDate()

            val noMesSelecionado = dataServico.year == mesSelecionado.year &&
                dataServico.month == mesSelecionado.month

            val naSemanaAtual = !dataServico.isBefore(inicioSemana) && !dataServico.isAfter(fimSemana)

            if (noMesSelecionado) {
                totalServicosMes += 1
                receitaMesSelecionado += servico.valor
            }

            if (naSemanaAtual) {
                totalServicosSemana += 1
                receitaSemanaAtual += servico.valor
            }
        }

        return ResumoFinanceiro(
            receitaSemanaAtual = receitaSemanaAtual,
            receitaMesSelecionado = receitaMesSelecionado,
            totalServicosSemana = totalServicosSemana,
            totalServicosMes = totalServicosMes
        )
    }

    suspend fun salvarServico(
        uid: String,
        idExistente: String?,
        titulo: String,
        dataHora: LocalDateTime,
        valor: Double,
        concluido: Boolean,
        origem: OrigemCadastro = OrigemCadastro.TEXTO
    ): Result<String> = runCatching {
        val zone = ZoneId.systemDefault()
        val instantExecucao = dataHora.atZone(zone).toInstant()
        val timestampExecucao = Timestamp(Date.from(instantExecucao))
        val timestampExpira = Timestamp(Date.from(instantExecucao.plusSeconds(90L * 24 * 60 * 60)))
        val agora = Timestamp.now()

        val docRef = if (idExistente.isNullOrBlank()) {
            getServicosCollection(uid).document()
        } else {
            getServicosCollection(uid).document(idExistente)
        }

        if (idExistente.isNullOrBlank()) {
            val dados = hashMapOf(
                "userId" to uid,
                "titulo" to titulo.trim(),
                "dataExecucao" to timestampExecucao,
                "valor" to valor,
                "concluido" to concluido,
                "origemCadastro" to origem.name,
                "expiraEm" to timestampExpira,
                "createdAt" to agora,
                "updatedAt" to agora
            )
            docRef.set(dados).await()
        } else {
            val atualizacao = mapOf(
                "titulo" to titulo.trim(),
                "dataExecucao" to timestampExecucao,
                "valor" to valor,
                "concluido" to concluido,
                "origemCadastro" to origem.name,
                "expiraEm" to timestampExpira,
                "updatedAt" to agora
            )
            docRef.update(atualizacao).await()
        }

        docRef.id
    }

    suspend fun alternarConclusao(uid: String, servicoId: String, concluido: Boolean): Result<Unit> = runCatching {
        getServicosCollection(uid).document(servicoId)
            .update(
                mapOf(
                    "concluido" to concluido,
                    "updatedAt" to Timestamp.now()
                )
            )
            .await()
    }

    suspend fun excluirServico(uid: String, servicoId: String): Result<Unit> = runCatching {
        getServicosCollection(uid).document(servicoId).delete().await()
    }
}

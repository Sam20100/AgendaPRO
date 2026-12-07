package br.com.agendapro.data.repository

import br.com.agendapro.AgendaProApp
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
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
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
            // Ignora falhas de rede durante rotina silenciosa de limpeza offline-first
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

    fun calcularResumoFinanceiro(servicos: List<Servico>): ResumoFinanceiro {
        val zone = ZoneId.systemDefault()
        val hoje = LocalDate.now(zone)

        var recebidoHoje = 0.0
        var previstoHoje = 0.0
        var recebidoMes = 0.0
        var previstoMes = 0.0

        for (servico in servicos) {
            val dataServico = servico.dataExecucao?.toDate()?.toInstant()?.atZone(zone)?.toLocalDate() ?: continue
            val mesmoMes = dataServico.year == hoje.year && dataServico.month == hoje.month
            val mesmoDia = dataServico == hoje

            if (mesmoMes) {
                if (servico.concluido) recebidoMes += servico.valor else previstoMes += servico.valor
            }
            if (mesmoDia) {
                if (servico.concluido) recebidoHoje += servico.valor else previstoHoje += servico.valor
            }
        }

        return ResumoFinanceiro(
            recebidoHoje = recebidoHoje,
            previstoHoje = previstoHoje,
            recebidoMes = recebidoMes,
            previstoMes = previstoMes
        )
    }

    suspend fun salvarServico(
        uid: String,
        idExistente: String?,
        titulo: String,
        dataHora: LocalDateTime,
        valor: Double,
        concluido: Boolean,
        origem: String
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

        val origemNormalizada = if (origem.uppercase() == "VOZ") "VOZ" else "TEXTO"

        if (idExistente.isNullOrBlank()) {
            val dados = hashMapOf(
                "userId" to uid,
                "titulo" to titulo.trim(),
                "dataExecucao" to timestampExecucao,
                "valor" to valor,
                "concluido" to concluido,
                "origemCadastro" to origemNormalizada,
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
                "origemCadastro" to origemNormalizada,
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

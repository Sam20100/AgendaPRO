package br.com.agendapro.data.repository

import br.com.agendapro.AgendaProApp
import br.com.agendapro.data.model.Servico
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

class ServicoRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(AgendaProApp.FIRESTORE_DATABASE_ID),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun getUserId(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("Usuário não autenticado no Firebase.")
    }

    private fun getServicosCollection(userId: String) =
        firestore.collection("users").document(userId).collection("servicos")

    fun observarServicos(): Flow<List<Servico>> = callbackFlow {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = getServicosCollection(userId)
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

    suspend fun salvarServico(servico: Servico): Result<String> = runCatching {
        val userId = getUserId()
        val agora = Timestamp.now()
        val dataExecucao = servico.dataExecucao ?: agora
        // Expira 30 dias após a data de execução para manter conformidade com isValidServico
        val expiraEm = servico.expiraEm ?: Timestamp(Date(dataExecucao.toDate().time + 30L * 24 * 60 * 60 * 1000))

        val docRef = if (servico.id.isBlank()) {
            getServicosCollection(userId).document()
        } else {
            getServicosCollection(userId).document(servico.id)
        }

        val dados = hashMapOf(
            "userId" to userId,
            "titulo" to servico.titulo.trim(),
            "dataExecucao" to dataExecucao,
            "valor" to servico.valor,
            "concluido" to servico.concluido,
            "origemCadastro" to (servico.origemCadastro.ifBlank { "TEXTO" }),
            "expiraEm" to expiraEm,
            "createdAt" to (servico.createdAt ?: agora),
            "updatedAt" to agora
        )

        docRef.set(dados).await()
        docRef.id
    }

    suspend fun alternarConclusao(servicoId: String, concluido: Boolean): Result<Unit> = runCatching {
        val userId = getUserId()
        getServicosCollection(userId).document(servicoId)
            .update(
                mapOf(
                    "concluido" to concluido,
                    "updatedAt" to Timestamp.now()
                )
            )
            .await()
    }

    suspend fun excluirServico(servicoId: String): Result<Unit> = runCatching {
        val userId = getUserId()
        getServicosCollection(userId).document(servicoId).delete().await()
    }
}

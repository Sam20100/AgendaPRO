package br.com.agendapro.data.repository

import br.com.agendapro.AgendaProApp
import br.com.agendapro.data.model.NotaRapida
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class NotaRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(AgendaProApp.FIRESTORE_DATABASE_ID),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private fun getUserId(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("Usuário não autenticado no Firebase.")
    }

    private fun getNotasCollection(userId: String) =
        firestore.collection("users").document(userId).collection("notas")

    fun observarNotas(): Flow<List<NotaRapida>> = callbackFlow {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = getNotasCollection(userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val lista = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(NotaRapida::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(lista)
            }

        awaitClose { listener.remove() }
    }

    suspend fun salvarNota(nota: NotaRapida): Result<String> = runCatching {
        val userId = getUserId()
        val agora = Timestamp.now()
        val docRef = if (nota.id.isBlank()) {
            getNotasCollection(userId).document()
        } else {
            getNotasCollection(userId).document(nota.id)
        }

        val dados = hashMapOf(
            "userId" to userId,
            "titulo" to nota.titulo.trim(),
            "conteudo" to nota.conteudo.trim(),
            "corDestaque" to nota.corDestaque,
            "createdAt" to (nota.createdAt ?: agora),
            "updatedAt" to agora
        )

        docRef.set(dados).await()
        docRef.id
    }

    suspend fun excluirNota(notaId: String): Result<Unit> = runCatching {
        val userId = getUserId()
        getNotasCollection(userId).document(notaId).delete().await()
    }
}

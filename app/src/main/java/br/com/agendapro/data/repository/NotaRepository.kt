package br.com.agendapro.data.repository

import br.com.agendapro.AgendaProApp
import br.com.agendapro.data.model.NotaRapida
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class NotaRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(AgendaProApp.FIRESTORE_DATABASE_ID)
) {
    private fun getNotasCollection(uid: String) =
        firestore.collection("users").document(uid).collection("notas")

    fun observarNotas(uid: String): Flow<List<NotaRapida>> = callbackFlow {
        val listener = getNotasCollection(uid)
            .orderBy("criadoEm", Query.Direction.DESCENDING)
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

    suspend fun adicionarNota(uid: String, conteudo: String): Result<String> = runCatching {
        val docRef = getNotasCollection(uid).document()
        val agora = Timestamp.now()
        val dados = hashMapOf(
            "userId" to uid,
            "conteudo" to conteudo.trim(),
            "criadoEm" to agora
        )
        docRef.set(dados).await()
        docRef.id
    }

    suspend fun excluirNota(uid: String, notaId: String): Result<Unit> = runCatching {
        getNotasCollection(uid).document(notaId).delete().await()
    }
}

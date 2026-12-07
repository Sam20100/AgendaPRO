package br.com.agendapro.data.repository

import br.com.agendapro.data.model.NotaRapida
import com.google.firebase.Timestamp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class NotaRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun colecaoNotas(uid: String): CollectionReference {
        return firestore.collection("usuarios")
            .document(uid)
            .collection("notas")
    }

    /**
     * Fluxo em tempo real das notas rápidas.
     * Deve ser coletado apenas enquanto o aplicativo estiver em primeiro plano.
     */
    fun observarNotas(uid: String): Flow<List<NotaRapida>> = callbackFlow {
        val listener = colecaoNotas(uid)
            .orderBy("criadaEm", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val notas = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(NotaRapida::class.java)?.copy(id = doc.id)
                }.orEmpty()
                trySend(notas)
            }

        awaitClose { listener.remove() }
    }

    suspend fun adicionarNota(uid: String, conteudo: String) {
        val textoLimpo = conteudo.trim()
        if (textoLimpo.isEmpty()) return

        val dados = hashMapOf<String, Any>(
            "conteudo" to textoLimpo,
            "criadaEm" to Timestamp.now()
        )
        colecaoNotas(uid).add(dados).await()
    }

    suspend fun excluirNota(uid: String, notaId: String) {
        if (notaId.isBlank()) return
        colecaoNotas(uid)
            .document(notaId)
            .delete()
            .await()
    }
}

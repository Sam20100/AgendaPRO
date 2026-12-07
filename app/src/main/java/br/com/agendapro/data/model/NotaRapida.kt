package br.com.agendapro.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

data class NotaRapida(
    @DocumentId
    val id: String = "",
    val conteudo: String = "",
    val criadaEm: Timestamp = Timestamp.now()
) {
    fun toLocalDateTime(): LocalDateTime {
        return Instant.ofEpochSecond(criadaEm.seconds, criadaEm.nanoseconds.toLong())
            .atZone(ZoneId.systemDefault())
            .toLocalDateTime()
    }
}

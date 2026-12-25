package br.com.agendapro.data.repository

import br.com.agendapro.AgendaProApp
import br.com.agendapro.data.model.OrigemCadastro
import br.com.agendapro.data.model.ResumoFinanceiro
import br.com.agendapro.data.model.Servico
import br.com.agendapro.data.model.StatusServico
import br.com.agendapro.data.model.TipoLancamento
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

        var receitaConfirmadaSemana = 0.0
        var receitaAConfirmarSemana = 0.0
        var receitaConfirmadaMes = 0.0
        var receitaAConfirmarMes = 0.0
        var saidasConfirmadasSemana = 0.0
        var saidasAConfirmarSemana = 0.0
        var saidasConfirmadasMes = 0.0
        var saidasAConfirmarMes = 0.0
        var totalServicosSemana = 0
        var totalServicosMes = 0

        for (servico in servicos) {
            val status = servico.statusEnum()
            if (status == StatusServico.CANCELADO) continue

            val ehSaida = servico.ehSaida
            val dataServico = servico.dataExecucao.toDate()
                .toInstant()
                .atZone(zone)
                .toLocalDate()

            val noMesSelecionado = dataServico.year == mesSelecionado.year &&
                dataServico.month == mesSelecionado.month

            val naSemanaAtual = !dataServico.isBefore(inicioSemana) && !dataServico.isAfter(fimSemana)

            if (noMesSelecionado) {
                totalServicosMes += 1
                if (ehSaida) {
                    if (status == StatusServico.REALIZADO) {
                        saidasConfirmadasMes += servico.valor
                    } else {
                        saidasAConfirmarMes += servico.valor
                    }
                } else {
                    if (status == StatusServico.REALIZADO) {
                        receitaConfirmadaMes += servico.valor
                    } else {
                        receitaAConfirmarMes += servico.valor
                    }
                }
            }

            if (naSemanaAtual) {
                totalServicosSemana += 1
                if (ehSaida) {
                    if (status == StatusServico.REALIZADO) {
                        saidasConfirmadasSemana += servico.valor
                    } else {
                        saidasAConfirmarSemana += servico.valor
                    }
                } else {
                    if (status == StatusServico.REALIZADO) {
                        receitaConfirmadaSemana += servico.valor
                    } else {
                        receitaAConfirmarSemana += servico.valor
                    }
                }
            }
        }

        return ResumoFinanceiro(
            receitaConfirmadaSemana = receitaConfirmadaSemana,
            receitaAConfirmarSemana = receitaAConfirmarSemana,
            receitaConfirmadaMes = receitaConfirmadaMes,
            receitaAConfirmarMes = receitaAConfirmarMes,
            saidasConfirmadasSemana = saidasConfirmadasSemana,
            saidasAConfirmarSemana = saidasAConfirmarSemana,
            saidasConfirmadasMes = saidasConfirmadasMes,
            saidasAConfirmarMes = saidasAConfirmarMes,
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
        origem: OrigemCadastro = OrigemCadastro.TEXTO,
        statusExplicito: StatusServico? = null,
        tipo: TipoLancamento = TipoLancamento.ENTRADA
    ): Result<String> = runCatching {
        val zone = ZoneId.systemDefault()
        val instantExecucao = dataHora.atZone(zone).toInstant()
        val timestampExecucao = Timestamp(Date.from(instantExecucao))
        val timestampExpira = Timestamp(Date.from(instantExecucao.plusSeconds(90L * 24 * 60 * 60)))
        val agora = Timestamp.now()

        val statusFinal = statusExplicito
            ?: if (concluido) StatusServico.REALIZADO else StatusServico.PENDENTE
        val concluidoFinal = statusFinal == StatusServico.REALIZADO

        val docRef = if (idExistente.isNullOrBlank()) {
            getServicosCollection(uid).document()
        } else {
            getServicosCollection(uid).document(idExistente)
        }

        if (idExistente.isNullOrBlank()) {
            val dados = hashMapOf<String, Any>(
                "userId" to uid,
                "titulo" to titulo.trim(),
                "dataExecucao" to timestampExecucao,
                "valor" to valor,
                "concluido" to concluidoFinal,
                "status" to statusFinal.name,
                "tipo" to tipo.name,
                "origemCadastro" to origem.name,
                "expiraEm" to timestampExpira,
                "createdAt" to agora,
                "updatedAt" to agora
            )
            try {
                docRef.set(dados).await()
            } catch (e: Exception) {
                val dadosCompat = hashMapOf<String, Any>(
                    "userId" to uid,
                    "titulo" to titulo.trim(),
                    "dataExecucao" to timestampExecucao,
                    "valor" to valor,
                    "concluido" to concluidoFinal,
                    "status" to statusFinal.name,
                    "origemCadastro" to origem.name,
                    "expiraEm" to timestampExpira,
                    "createdAt" to agora,
                    "updatedAt" to agora
                )
                docRef.set(dadosCompat).await()
            }
        } else {
            val atualizacao = mapOf<String, Any>(
                "titulo" to titulo.trim(),
                "dataExecucao" to timestampExecucao,
                "valor" to valor,
                "concluido" to concluidoFinal,
                "status" to statusFinal.name,
                "tipo" to tipo.name,
                "origemCadastro" to origem.name,
                "expiraEm" to timestampExpira,
                "updatedAt" to agora
            )
            try {
                docRef.update(atualizacao).await()
            } catch (e: Exception) {
                val atualizacaoCompat = mapOf<String, Any>(
                    "titulo" to titulo.trim(),
                    "dataExecucao" to timestampExecucao,
                    "valor" to valor,
                    "concluido" to concluidoFinal,
                    "status" to statusFinal.name,
                    "origemCadastro" to origem.name,
                    "expiraEm" to timestampExpira,
                    "updatedAt" to agora
                )
                docRef.update(atualizacaoCompat).await()
            }
        }

        docRef.id
    }

    suspend fun atualizarStatusServico(
        uid: String,
        servicoId: String,
        novoStatus: StatusServico,
        novoTitulo: String? = null,
        novoValor: Double? = null
    ): Result<Unit> = runCatching {
        val campos = mutableMapOf<String, Any>(
            "status" to novoStatus.name,
            "concluido" to (novoStatus == StatusServico.REALIZADO),
            "updatedAt" to Timestamp.now()
        )
        if (novoTitulo != null && novoTitulo.isNotBlank()) {
            campos["titulo"] = novoTitulo.trim()
        }
        if (novoValor != null) {
            campos["valor"] = novoValor
        }
        getServicosCollection(uid).document(servicoId).update(campos).await()
    }

    suspend fun alternarConclusao(uid: String, servicoId: String, concluido: Boolean): Result<Unit> =
        atualizarStatusServico(
            uid = uid,
            servicoId = servicoId,
            novoStatus = if (concluido) StatusServico.REALIZADO else StatusServico.PENDENTE
        )

    suspend fun excluirServico(uid: String, servicoId: String): Result<Unit> = runCatching {
        getServicosCollection(uid).document(servicoId).delete().await()
    }
}


package com.reencontro.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.reencontro.data.repository.ObjetoRepository
import com.reencontro.model.ObjetoPerdido
import kotlinx.coroutines.tasks.await

class CorrespondenciaWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val repository = ObjetoRepository()

    override suspend fun doWork(): Result {
        return try {

            val usuario = auth.currentUser
                ?: return Result.retry()

            val usuarioId = usuario.uid
            val context = applicationContext

            val encontradosSnapshot = db.collection("objetos")
                .get()
                .await()

            val objetosEncontrados = encontradosSnapshot.documents.mapNotNull { documento ->
                documento.toObject(ObjetoPerdido::class.java)
                    ?.copy(id = documento.id)
            }

            val perdidosSnapshot = db.collection("objetos_perdidos")
                .whereEqualTo("usuarioId", usuarioId)
                .get()
                .await()

            val objetosPerdidos = perdidosSnapshot.documents.mapNotNull { documento ->
                documento.toObject(ObjetoPerdido::class.java)
                    ?.copy(id = documento.id)
            }

            val correspondencias = repository.identificarCorrespondencias(
                objetosEncontrados = objetosEncontrados,
                objetosPerdidos = objetosPerdidos
            )

            // Primeira execução: registra as correspondências antigas
            // sem enviar notificações.
            if (
                !CorrespondenciaPreferences.verificacaoInicialRealizada(
                    context,
                    usuarioId
                )
            ) {

                correspondencias.forEach { correspondencia ->

                    val chave =
                        "${correspondencia.objetoPerdido.id}_${correspondencia.objetoEncontrado.id}"

                    CorrespondenciaPreferences.marcarComoNotificada(
                        context,
                        usuarioId,
                        chave
                    )
                }

                CorrespondenciaPreferences.marcarVerificacaoInicial(
                    context,
                    usuarioId
                )

                // Agenda as verificações periódicas somente após
                // concluir a verificação inicial.
                CorrespondenciaWorkScheduler.agendarPeriodico(
                    context,
                    usuarioId
                )

                return Result.success()
            }

            // Próximas execuções: notifica apenas novas correspondências.
            correspondencias.forEach { correspondencia ->

                val chave =
                    "${correspondencia.objetoPerdido.id}_${correspondencia.objetoEncontrado.id}"

                val jaNotificada =
                    CorrespondenciaPreferences.jaFoiNotificada(
                        context,
                        usuarioId,
                        chave
                    )

                if (!jaNotificada) {

                    val notificacaoId = chave.hashCode() and 0x7FFFFFFF

                    val enviada = NotificationHelper.enviarNotificacao(
                        context = context,
                        notificacaoId = notificacaoId,
                        nomeObjeto = correspondencia.objetoEncontrado.nome
                    )

                    if (enviada) {
                        CorrespondenciaPreferences.marcarComoNotificada(
                            context,
                            usuarioId,
                            chave
                        )
                    }
                }
            }

            Result.success()

        } catch (erro: Exception) {

            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }
}

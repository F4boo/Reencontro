
package com.reencontro.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object CorrespondenciaWorkScheduler {

    private fun nomeTarefa(usuarioId: String): String {
        return "verificar_correspondencias_$usuarioId"
    }

    private fun nomeVerificacaoInicial(usuarioId: String): String {
        return "verificacao_inicial_correspondencias_$usuarioId"
    }

    fun agendar(context: Context, usuarioId: String) {

        val inicialRealizada =
            CorrespondenciaPreferences.verificacaoInicialRealizada(
                context,
                usuarioId
            )

        if (inicialRealizada) {
            agendarPeriodico(context, usuarioId)
        } else {

            val restricoes = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val requisicaoInicial =
                OneTimeWorkRequestBuilder<CorrespondenciaWorker>()
                    .setConstraints(restricoes)
                    .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                nomeVerificacaoInicial(usuarioId),
                ExistingWorkPolicy.KEEP,
                requisicaoInicial
            )
        }
    }

    fun agendarPeriodico(context: Context, usuarioId: String) {

        val restricoes = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val requisicao = PeriodicWorkRequestBuilder<CorrespondenciaWorker>(
            15, TimeUnit.MINUTES
        )
            .setConstraints(restricoes)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            nomeTarefa(usuarioId),
            ExistingPeriodicWorkPolicy.KEEP,
            requisicao
        )
    }

    fun cancelar(context: Context, usuarioId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(nomeTarefa(usuarioId))
        WorkManager.getInstance(context)
            .cancelUniqueWork(nomeVerificacaoInicial(usuarioId))
    }
}


package com.reencontro.worker

import android.content.Context

object CorrespondenciaPreferences {

    private const val PREFS_NAME = "correspondencia_preferences"

    private fun preferencias(context: Context, usuarioId: String) =
        context.getSharedPreferences(
            "${PREFS_NAME}_$usuarioId",
            Context.MODE_PRIVATE
        )

    fun verificacaoInicialRealizada(
        context: Context,
        usuarioId: String
    ): Boolean {
        return preferencias(context, usuarioId)
            .getBoolean("verificacao_inicial_realizada", false)
    }

    fun marcarVerificacaoInicial(
        context: Context,
        usuarioId: String
    ) {
        preferencias(context, usuarioId)
            .edit()
            .putBoolean("verificacao_inicial_realizada", true)
            .apply()
    }

    fun jaFoiNotificada(
        context: Context,
        usuarioId: String,
        chave: String
    ): Boolean {
        return preferencias(context, usuarioId)
            .getStringSet("correspondencias_notificadas", emptySet())
            ?.contains(chave) == true
    }

    fun marcarComoNotificada(
        context: Context,
        usuarioId: String,
        chave: String
    ) {
        val prefs = preferencias(context, usuarioId)

        val notificadas = prefs
            .getStringSet("correspondencias_notificadas", emptySet())
            ?.toMutableSet() ?: mutableSetOf()

        notificadas.add(chave)

        prefs.edit()
            .putStringSet("correspondencias_notificadas", notificadas)
            .apply()
    }
}

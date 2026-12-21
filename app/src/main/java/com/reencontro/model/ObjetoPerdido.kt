
package com.reencontro.model

data class ObjetoPerdido(
    val id: String = "",
    val nome: String = "",
    val categoria: String = "",
    val lugar: String = "",
    val data: String = "",
    val usuarioId: String = "",
    val imagemUrl: String = "",
    val contato: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
)

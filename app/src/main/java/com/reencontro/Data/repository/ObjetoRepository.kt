
package com.reencontro.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.reencontro.model.ObjetoPerdido
import java.text.Normalizer
import java.util.Locale

// Representa uma possível correspondência entre dois objetos.
data class CorrespondenciaObjetos(
    val objetoPerdido: ObjetoPerdido,
    val objetoEncontrado: ObjetoPerdido,
    val localCompativel: Boolean
)

class ObjetoRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // Busca o telefone salvo no perfil do usuário.
    fun buscarTelefoneUsuario(
        aoConcluir: (String?, String?) -> Unit
    ) {
        val usuarioId = auth.currentUser?.uid

        if (usuarioId == null) {
            aoConcluir(null, "Usuário não está autenticado.")
            return
        }

        db.collection("usuarios")
            .document(usuarioId)
            .get()
            .addOnSuccessListener { documento ->
                val telefone = documento.getString("telefone") ?: ""
                aoConcluir(telefone, null)
            }
            .addOnFailureListener { erro ->
                aoConcluir(null, erro.message)
            }
    }

    // Salva ou atualiza o telefone do usuário.
    fun salvarTelefoneUsuario(
        telefone: String,
        aoConcluir: (Boolean, String?) -> Unit
    ) {
        val usuarioId = auth.currentUser?.uid

        if (usuarioId == null) {
            aoConcluir(false, "Usuário não está autenticado.")
            return
        }

        db.collection("usuarios")
            .document(usuarioId)
            .set(
                mapOf("telefone" to telefone),
                SetOptions.merge()
            )
            .addOnSuccessListener {
                aoConcluir(true, null)
            }
            .addOnFailureListener { erro ->
                aoConcluir(false, erro.message)
            }
    }

    // Salva um objeto encontrado junto com o telefone do criador.
    fun salvarObjeto(
        objeto: ObjetoPerdido,
        aoConcluir: (Boolean, String?) -> Unit
    ) {
        val usuarioId = auth.currentUser?.uid

        if (usuarioId == null) {
            aoConcluir(false, "Usuário não está autenticado.")
            return
        }

        db.collection("usuarios")
            .document(usuarioId)
            .get()
            .addOnSuccessListener { documentoUsuario ->

                val telefone = documentoUsuario.getString("telefone") ?: ""

                val dadosObjeto = hashMapOf(
                    "nome" to objeto.nome,
                    "categoria" to objeto.categoria,
                    "lugar" to objeto.lugar,
                    "data" to objeto.data,
                    "usuarioId" to usuarioId,
                    "imagemUrl" to objeto.imagemUrl,
                    "contato" to telefone,
                    "latitude" to objeto.latitude,
                    "longitude" to objeto.longitude,
                    "criadoEm" to FieldValue.serverTimestamp()
                )

                db.collection("objetos")
                    .add(dadosObjeto)
                    .addOnSuccessListener {
                        aoConcluir(true, null)
                    }
                    .addOnFailureListener { erro ->
                        aoConcluir(false, erro.message)
                    }
            }
            .addOnFailureListener { erro ->
                aoConcluir(false, erro.message)
            }
    }

    // Salva um objeto que o usuário perdeu.
    fun salvarObjetoPerdido(
        objeto: ObjetoPerdido,
        aoConcluir: (Boolean, String?) -> Unit
    ) {
        val usuarioId = auth.currentUser?.uid

        if (usuarioId == null) {
            aoConcluir(false, "Usuário não está autenticado.")
            return
        }

        val dadosObjeto = hashMapOf(
            "nome" to objeto.nome,
            "categoria" to objeto.categoria,
            "lugar" to objeto.lugar,
            "data" to objeto.data,
            "usuarioId" to usuarioId,
            "imagemUrl" to objeto.imagemUrl,
            "contato" to "",
            "criadoEm" to FieldValue.serverTimestamp()
        )

        db.collection("objetos_perdidos")
            .add(dadosObjeto)
            .addOnSuccessListener {
                aoConcluir(true, null)
            }
            .addOnFailureListener { erro ->
                aoConcluir(false, erro.message)
            }
    }

    // Observa todos os objetos encontrados cadastrados no Firestore.
    fun observarObjetos(
        aoAtualizar: (List<ObjetoPerdido>) -> Unit,
        aoFalhar: (String?) -> Unit
    ): ListenerRegistration {

        return db.collection("objetos")
            .addSnapshotListener { snapshot, erro ->

                if (erro != null) {
                    aoFalhar(erro.message)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val objetos = snapshot.documents.mapNotNull { documento ->
                        documento.toObject(ObjetoPerdido::class.java)
                            ?.copy(id = documento.id)
                    }

                    aoAtualizar(objetos)
                }
            }
    }

    // Observa somente os objetos perdidos pelo usuário autenticado.
    fun observarObjetosPerdidos(
        aoAtualizar: (List<ObjetoPerdido>) -> Unit,
        aoFalhar: (String?) -> Unit
    ): ListenerRegistration {

        val usuarioId = auth.currentUser?.uid

        if (usuarioId == null) {
            aoAtualizar(emptyList())
            aoFalhar("Usuário não está autenticado.")

            return db.collection("objetos_perdidos")
                .whereEqualTo("usuarioId", "__usuario_nao_autenticado__")
                .addSnapshotListener { _, _ -> }
        }

        return db.collection("objetos_perdidos")
            .whereEqualTo("usuarioId", usuarioId)
            .addSnapshotListener { snapshot, erro ->

                if (erro != null) {
                    aoFalhar(erro.message)
                    return@addSnapshotListener
                }

                if (snapshot != null) {
                    val objetosPerdidos = snapshot.documents.mapNotNull { documento ->
                        documento.toObject(ObjetoPerdido::class.java)
                            ?.copy(id = documento.id)
                    }

                    aoAtualizar(objetosPerdidos)
                }
            }
    }

    // Identifica possíveis correspondências entre objetos perdidos e encontrados.
    fun identificarCorrespondencias(
        objetosEncontrados: List<ObjetoPerdido>,
        objetosPerdidos: List<ObjetoPerdido>
    ): List<CorrespondenciaObjetos> {

        val correspondencias = mutableListOf<CorrespondenciaObjetos>()

        objetosPerdidos.forEach { perdido ->

            objetosEncontrados.forEach { encontrado ->

                val nomePerdido = normalizarTexto(perdido.nome)
                val nomeEncontrado = normalizarTexto(encontrado.nome)

                val categoriaPerdida = normalizarTexto(perdido.categoria)
                val categoriaEncontrada = normalizarTexto(encontrado.categoria)

                val nomesCompativeis = nomesSemelhantes(
                    nomePerdido,
                    nomeEncontrado
                )

                val categoriasCompativeis =
                    categoriaPerdida.isNotBlank() &&
                            categoriaEncontrada.isNotBlank() &&
                            (
                                    categoriaPerdida == categoriaEncontrada ||
                                            categoriaPerdida.contains(categoriaEncontrada) ||
                                            categoriaEncontrada.contains(categoriaPerdida)
                                    )

                if (nomesCompativeis && categoriasCompativeis) {

                    val localPerdido = normalizarTexto(perdido.lugar)
                    val localEncontrado = normalizarTexto(encontrado.lugar)

                    val localCompativel =
                        localPerdido.isNotBlank() &&
                                localEncontrado.isNotBlank() &&
                                (
                                        localPerdido == localEncontrado ||
                                                localPerdido.contains(localEncontrado) ||
                                                localEncontrado.contains(localPerdido)
                                        )

                    correspondencias.add(
                        CorrespondenciaObjetos(
                            objetoPerdido = perdido,
                            objetoEncontrado = encontrado,
                            localCompativel = localCompativel
                        )
                    )
                }
            }
        }

        return correspondencias
    }

    // Remove diferenças de acentuação, maiúsculas e caracteres especiais.
    private fun normalizarTexto(texto: String): String {

        return Normalizer.normalize(
            texto,
            Normalizer.Form.NFD
        )
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    // Verifica se os nomes são iguais ou possuem palavras em comum suficientes.
    private fun nomesSemelhantes(
        nome1: String,
        nome2: String
    ): Boolean {

        if (nome1.isBlank() || nome2.isBlank()) {
            return false
        }

        if (
            nome1 == nome2 ||
            nome1.contains(nome2) ||
            nome2.contains(nome1)
        ) {
            return true
        }

        val palavras1 = nome1.split(" ").filter { it.isNotBlank() }.toSet()
        val palavras2 = nome2.split(" ").filter { it.isNotBlank() }.toSet()

        val palavrasEmComum = palavras1.intersect(palavras2).size

        val maiorQuantidade = maxOf(
            palavras1.size,
            palavras2.size
        )

        return maiorQuantidade > 0 &&
                palavrasEmComum.toFloat() / maiorQuantidade >= 0.5f
    }

    // Exclui um anúncio encontrado do usuário autenticado.
    fun excluirObjeto(
        objetoId: String,
        aoConcluir: (Boolean, String?) -> Unit
    ) {
        val usuarioId = auth.currentUser?.uid

        if (usuarioId == null) {
            aoConcluir(false, "Usuário não está autenticado.")
            return
        }

        db.collection("objetos")
            .document(objetoId)
            .delete()
            .addOnSuccessListener {
                aoConcluir(true, null)
            }
            .addOnFailureListener { erro ->
                aoConcluir(false, erro.message)
            }
    }

    // Exclui um objeto perdido do usuário autenticado.
    fun excluirObjetoPerdido(
        objetoId: String,
        aoConcluir: (Boolean, String?) -> Unit
    ) {
        val usuarioId = auth.currentUser?.uid

        if (usuarioId == null) {
            aoConcluir(false, "Usuário não está autenticado.")
            return
        }

        db.collection("objetos_perdidos")
            .document(objetoId)
            .delete()
            .addOnSuccessListener {
                aoConcluir(true, null)
            }
            .addOnFailureListener { erro ->
                aoConcluir(false, erro.message)
            }
    }
}



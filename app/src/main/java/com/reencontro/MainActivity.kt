
package com.reencontro

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.reencontro.data.repository.ObjetoRepository
import com.reencontro.model.ObjetoPerdido
import com.reencontro.ui.screens.CadastroScreen
import com.reencontro.ui.screens.HomeScreen
import com.reencontro.ui.screens.LoginScreen
import com.reencontro.worker.CorrespondenciaWorkScheduler
import com.reencontro.worker.NotificationHelper

class MainActivity : ComponentActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var objetoRepository: ObjetoRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        objetoRepository = ObjetoRepository()

        setContent {
            MaterialTheme {

                var telaAtual by remember {
                    mutableStateOf(
                        if (auth.currentUser != null) "home" else "login"
                    )
                }

                var objetos by remember {
                    mutableStateOf<List<ObjetoPerdido>>(emptyList())
                }

                var objetosPerdidos by remember {
                    mutableStateOf<List<ObjetoPerdido>>(emptyList())
                }

                // Solicita a permissão de notificações no Android 13 ou superior.
                val permissaoNotificacao = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { concedida ->
                    if (concedida) {
                        Toast.makeText(
                            this@MainActivity,
                            "Notificações ativadas!",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            "As notificações estão desativadas. Você pode ativá-las nas configurações do aplicativo.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                // Agenda as verificações quando existe um usuário autenticado.
                LaunchedEffect(telaAtual) {
                    if (telaAtual == "home") {

                        val usuarioId = auth.currentUser?.uid

                        if (usuarioId != null) {

                            NotificationHelper.criarCanal(
                                this@MainActivity
                            )

                            CorrespondenciaWorkScheduler.agendar(
                                context = this@MainActivity,
                                usuarioId = usuarioId
                            )

                            if (
                                Build.VERSION.SDK_INT >=
                                Build.VERSION_CODES.TIRAMISU
                            ) {
                                val permissaoConcedida =
                                    ContextCompat.checkSelfPermission(
                                        this@MainActivity,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED

                                if (!permissaoConcedida) {
                                    permissaoNotificacao.launch(
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                }
                            }
                        }
                    }
                }

                val correspondencias = remember(objetos, objetosPerdidos) {
                    objetoRepository.identificarCorrespondencias(
                        objetosEncontrados = objetos,
                        objetosPerdidos = objetosPerdidos
                    )
                }

                DisposableEffect(telaAtual) {

                    val listenerObjetos = if (telaAtual == "home") {
                        objetoRepository.observarObjetos(
                            aoAtualizar = { lista ->
                                objetos = lista
                            },
                            aoFalhar = { mensagem ->
                                Toast.makeText(
                                    this@MainActivity,
                                    mensagem ?: "Erro ao carregar objetos encontrados.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    } else {
                        null
                    }

                    val listenerObjetosPerdidos = if (telaAtual == "home") {
                        objetoRepository.observarObjetosPerdidos(
                            aoAtualizar = { lista ->
                                objetosPerdidos = lista
                            },
                            aoFalhar = { mensagem ->
                                Toast.makeText(
                                    this@MainActivity,
                                    mensagem ?: "Erro ao carregar objetos perdidos.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    } else {
                        null
                    }

                    onDispose {
                        listenerObjetos?.remove()
                        listenerObjetosPerdidos?.remove()
                    }
                }

                BackHandler(enabled = telaAtual != "login") {
                    telaAtual = when (telaAtual) {
                        "cadastro" -> "login"
                        else -> "home"
                    }
                }

                when (telaAtual) {

                    "login" -> LoginScreen(
                        aoCadastrar = {
                            telaAtual = "cadastro"
                        },
                        aoEntrar = { email, senha ->

                            if (email.isBlank() || senha.isBlank()) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Preencha o e-mail e a senha",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                auth.signInWithEmailAndPassword(
                                    email.trim(),
                                    senha
                                ).addOnCompleteListener { tarefa ->

                                    if (tarefa.isSuccessful) {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Login realizado com sucesso!",
                                            Toast.LENGTH_SHORT
                                        ).show()

                                        telaAtual = "home"

                                    } else {
                                        Toast.makeText(
                                            this@MainActivity,
                                            tarefa.exception?.localizedMessage
                                                ?: "Erro ao realizar login",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        }
                    )

                    "cadastro" -> CadastroScreen(
                        aoCadastrar = { nome, email, senha ->

                            if (
                                nome.isBlank() ||
                                email.isBlank() ||
                                senha.isBlank()
                            ) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Preencha todos os campos",
                                    Toast.LENGTH_SHORT
                                ).show()

                            } else if (senha.length < 6) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "A senha deve ter pelo menos 6 caracteres",
                                    Toast.LENGTH_SHORT
                                ).show()

                            } else {
                                val emailFormatado = email.trim()
                                val nomeFormatado = nome.trim()
                                val usuarioAtual = auth.currentUser

                                if (usuarioAtual?.email == emailFormatado) {

                                    salvarUsuario(
                                        uid = usuarioAtual.uid,
                                        nome = nomeFormatado,
                                        email = emailFormatado,
                                        aoConcluir = {
                                            telaAtual = "home"
                                        }
                                    )

                                } else {

                                    auth.createUserWithEmailAndPassword(
                                        emailFormatado,
                                        senha
                                    ).addOnCompleteListener { tarefa ->

                                        if (tarefa.isSuccessful) {

                                            val uid = auth.currentUser?.uid

                                            if (uid != null) {
                                                salvarUsuario(
                                                    uid = uid,
                                                    nome = nomeFormatado,
                                                    email = emailFormatado,
                                                    aoConcluir = {
                                                        telaAtual = "home"
                                                    }
                                                )
                                            } else {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "Conta criada, mas não foi possível identificar o usuário.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }

                                        } else {
                                            Toast.makeText(
                                                this@MainActivity,
                                                tarefa.exception?.localizedMessage
                                                    ?: "Erro ao realizar cadastro",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            }
                        }
                    )

                    "home" -> HomeScreen(
                        objetos = objetos,
                        objetosPerdidos = objetosPerdidos,
                        correspondencias = correspondencias,

                        onCadastrarObjeto = { novoObjeto, aoConcluir ->
                            objetoRepository.salvarObjeto(
                                objeto = novoObjeto,
                                aoConcluir = aoConcluir
                            )
                        },

                        onRegistrarObjetoPerdido = { objetoPerdido, aoConcluir ->
                            objetoRepository.salvarObjetoPerdido(
                                objeto = objetoPerdido,
                                aoConcluir = aoConcluir
                            )
                        },

                        emailUsuario = auth.currentUser?.email ?: "",
                        usuarioId = auth.currentUser?.uid ?: "",

                        buscarTelefone = { aoConcluir ->
                            objetoRepository.buscarTelefoneUsuario(aoConcluir)
                        },

                        salvarTelefone = { telefone, aoConcluir ->
                            objetoRepository.salvarTelefoneUsuario(
                                telefone = telefone,
                                aoConcluir = aoConcluir
                            )
                        },

                        // Exclusão de objetos encontrados na tela Perfil.
                        excluirObjeto = { objetoId, aoConcluir ->
                            objetoRepository.excluirObjeto(
                                objetoId = objetoId,
                                aoConcluir = aoConcluir
                            )
                        },

                        // Exclusão de objetos perdidos na tela Buscar.
                        excluirObjetoPerdido = { objetoId, aoConcluir ->
                            objetoRepository.excluirObjetoPerdido(
                                objetoId = objetoId
                            ) { sucesso, mensagem ->

                                if (sucesso) {
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Objeto removido da sua lista!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    Toast.makeText(
                                        this@MainActivity,
                                        mensagem ?: "Erro ao excluir objeto.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }

                                aoConcluir(sucesso, mensagem)
                            }
                        },

                        aoSair = {
                            val usuarioId = auth.currentUser?.uid

                            if (usuarioId != null) {
                                CorrespondenciaWorkScheduler.cancelar(
                                    context = this@MainActivity,
                                    usuarioId = usuarioId
                                )
                            }

                            auth.signOut()

                            objetos = emptyList()
                            objetosPerdidos = emptyList()

                            telaAtual = "login"

                            Toast.makeText(
                                this@MainActivity,
                                "Você saiu da sua conta.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    )
                }
            }
        }
    }

    private fun salvarUsuario(
        uid: String,
        nome: String,
        email: String,
        aoConcluir: () -> Unit
    ) {
        val dadosUsuario = hashMapOf(
            "nome" to nome,
            "email" to email,
            "uid" to uid,
            "criadoEm" to FieldValue.serverTimestamp()
        )

        db.collection("usuarios")
            .document(uid)
            .set(dadosUsuario)
            .addOnSuccessListener {

                Toast.makeText(
                    this@MainActivity,
                    "Cadastro realizado com sucesso!",
                    Toast.LENGTH_SHORT
                ).show()

                aoConcluir()
            }
            .addOnFailureListener { erro ->

                Toast.makeText(
                    this@MainActivity,
                    "Conta criada, mas houve um erro ao salvar os dados: ${erro.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}



package com.reencontro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reencontro.data.repository.CorrespondenciaObjetos
import com.reencontro.model.ObjetoPerdido
import com.reencontro.ui.theme.*

@Composable
fun BuscaScreen(
    objetos: List<ObjetoPerdido>,
    objetosPerdidos: List<ObjetoPerdido>,
    correspondencias: List<CorrespondenciaObjetos>,
    onObjetoSelecionado: (ObjetoPerdido) -> Unit,
    onCadastrarObjetoPerdido: (
        ObjetoPerdido,
        (Boolean, String?) -> Unit
    ) -> Unit,
    onExcluirObjetoPerdido: (
        String,
        (Boolean, String?) -> Unit
    ) -> Unit,
    modifier: Modifier = Modifier
) {

    var pesquisa by remember {
        mutableStateOf("")
    }

    var abaSelecionada by remember {
        mutableStateOf("encontrados")
    }

    val objetosFiltrados = objetos.filter { objeto ->
        objeto.categoria.contains(
            pesquisa.trim(),
            ignoreCase = true
        )
    }

    val perdidosFiltrados = objetosPerdidos.filter { objeto ->
        objeto.categoria.contains(
            pesquisa.trim(),
            ignoreCase = true
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FundoReencontro)
            .padding(horizontal = 16.dp, vertical = 20.dp)
    ) {

        if (abaSelecionada != "registrar") {

            OutlinedTextField(
                value = pesquisa,
                onValueChange = { pesquisa = it },
                placeholder = {
                    Text(
                        "Buscar por categoria",
                        color = VerdeTexto,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = VerdeEscuro
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(30.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VerdeCampo,
                    unfocusedContainerColor = VerdeCampo,
                    focusedBorderColor = VerdeCampo,
                    unfocusedBorderColor = VerdeCampo,
                    focusedTextColor = VerdeEscuro,
                    unfocusedTextColor = VerdeEscuro,
                    cursorColor = VerdeEscuro
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
            )

        } else {
            Spacer(modifier = Modifier.height(58.dp))
        }

        Spacer(modifier = Modifier.height(28.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            BotaoAbaBusca(
                texto = "Objetos encontrados recentemente",
                selecionado = abaSelecionada == "encontrados",
                modifier = Modifier.weight(1f),
                aoClicar = {
                    abaSelecionada = "encontrados"
                }
            )

            BotaoAbaBusca(
                texto = "Objetos que estou procurando",
                selecionado = abaSelecionada == "perdidos",
                modifier = Modifier.weight(1f),
                aoClicar = {
                    abaSelecionada = "perdidos"
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        BotaoAbaBusca(
            texto = "Registre seu objeto perdido",
            selecionado = abaSelecionada == "registrar",
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            aoClicar = {
                abaSelecionada = "registrar"
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(
                    color = VerdeCampo,
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(8.dp)
        ) {

            when (abaSelecionada) {

                "encontrados" -> {

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    ) {

                        Text(
                            text = "Objetos encontrados recentemente",
                            color = VerdeEscuro,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            textAlign = TextAlign.Center
                        )

                        if (objetosFiltrados.isEmpty()) {

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (pesquisa.isBlank()) {
                                        "Nenhum objeto cadastrado ainda."
                                    } else {
                                        "Nenhum objeto encontrado nessa categoria."
                                    },
                                    color = VerdeEscuro,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }

                        } else {

                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {

                                items(objetosFiltrados) { objeto ->

                                    CartaoObjetoBusca(
                                        objeto = objeto,
                                        aoClicar = {
                                            onObjetoSelecionado(objeto)
                                        },
                                        textoData = "Data de encontro"
                                    )
                                }
                            }
                        }
                    }
                }

                "perdidos" -> {

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    ) {

                        Text(
                            text = "Objetos que estou procurando",
                            color = VerdeEscuro,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            textAlign = TextAlign.Center
                        )

                        val idsPerdidosFiltrados =
                            perdidosFiltrados.map { it.id }

                        val correspondenciasFiltradas =
                            correspondencias.filter {
                                it.objetoPerdido.id in idsPerdidosFiltrados
                            }

                        if (perdidosFiltrados.isEmpty()) {

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (pesquisa.isBlank()) {
                                        "Nenhum objeto perdido cadastrado ainda."
                                    } else {
                                        "Nenhum objeto encontrado nessa categoria."
                                    },
                                    color = VerdeEscuro,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }

                        } else {

                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {

                                if (correspondenciasFiltradas.isNotEmpty()) {

                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    FundoCard,
                                                    RoundedCornerShape(16.dp)
                                                )
                                                .padding(16.dp)
                                        ) {

                                            Text(
                                                text = "Possíveis correspondências!",
                                                color = VerdeEscuro,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )

                                            Spacer(
                                                modifier = Modifier.height(6.dp)
                                            )

                                            Text(
                                                text = "Encontramos ${correspondenciasFiltradas.size} possível(is) objeto(s) encontrado(s) semelhante(s) ao que você procura.",
                                                color = VerdeEscuro,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }

                                    items(correspondenciasFiltradas) { correspondencia ->

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    FundoCard,
                                                    RoundedCornerShape(16.dp)
                                                )
                                                .padding(16.dp)
                                        ) {

                                            Text(
                                                text = "Possível objeto correspondente",
                                                color = VerdeEscuro,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )

                                            Spacer(
                                                modifier = Modifier.height(8.dp)
                                            )

                                            Text(
                                                text = "Você perdeu: ${correspondencia.objetoPerdido.nome}",
                                                color = VerdeEscuro,
                                                fontSize = 13.sp
                                            )

                                            Text(
                                                text = "Objeto encontrado: ${correspondencia.objetoEncontrado.nome}",
                                                color = VerdeEscuro,
                                                fontSize = 13.sp
                                            )

                                            Spacer(
                                                modifier = Modifier.height(6.dp)
                                            )

                                            Text(
                                                text = if (correspondencia.localCompativel) {
                                                    "O local informado também é semelhante."
                                                } else {
                                                    "Os locais informados são diferentes ou não coincidem."
                                                },
                                                color = VerdeEscuro,
                                                fontSize = 12.sp
                                            )

                                            Spacer(
                                                modifier = Modifier.height(8.dp)
                                            )

                                            Text(
                                                text = "Ver objeto encontrado",
                                                color = VerdeEscuro,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                modifier = Modifier.clickable {
                                                    onObjetoSelecionado(
                                                        correspondencia.objetoEncontrado
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }

                                items(perdidosFiltrados) { objeto ->

                                    CartaoObjetoBusca(
                                        objeto = objeto,
                                        aoClicar = {
                                            onObjetoSelecionado(objeto)
                                        },
                                        textoData = "Data em que perdeu",
                                        aoExcluir = {
                                            onExcluirObjetoPerdido(
                                                objeto.id
                                            ) { _, _ -> }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                "registrar" -> {

                    RegistrarPerdidoScreen(
                        onCadastrarObjetoPerdido = onCadastrarObjetoPerdido
                    )
                }
            }
        }
    }
}

@Composable
private fun BotaoAbaBusca(
    texto: String,
    selecionado: Boolean,
    modifier: Modifier = Modifier,
    aoClicar: () -> Unit
) {

    Column(
        modifier = modifier
            .height(88.dp)
            .background(
                color = if (selecionado) VerdeEscuro else VerdeCampo,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable {
                aoClicar()
            }
            .padding(10.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = texto,
            color = if (selecionado) FundoCard else VerdeEscuro,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CartaoObjetoBusca(
    objeto: ObjetoPerdido,
    aoClicar: () -> Unit,
    textoData: String,
    aoExcluir: (() -> Unit)? = null
) {

    var confirmarExclusao by remember(objeto.id) {
        mutableStateOf(false)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                FundoCard,
                RoundedCornerShape(16.dp)
            )
            .clickable {
                aoClicar()
            }
            .padding(16.dp)
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = objeto.nome,
                color = VerdeEscuro,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            if (aoExcluir != null) {
                IconButton(
                    onClick = {
                        confirmarExclusao = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Excluir objeto perdido",
                        tint = VerdeEscuro
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Categoria: ${objeto.categoria}",
            color = VerdeEscuro,
            fontSize = 13.sp
        )

        Text(
            text = "$textoData: ${objeto.data}",
            color = VerdeEscuro,
            fontSize = 13.sp
        )

        Text(
            text = "Local: ${objeto.lugar}",
            color = VerdeEscuro,
            fontSize = 13.sp
        )
    }

    if (confirmarExclusao && aoExcluir != null) {

        AlertDialog(
            onDismissRequest = {
                confirmarExclusao = false
            },
            title = {
                Text("Excluir objeto?")
            },
            text = {
                Text(
                    "Deseja realmente apagar \"${objeto.nome}\" da lista de objetos que está procurando?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarExclusao = false
                        aoExcluir()
                    }
                ) {
                    Text(
                        "Excluir",
                        color = VerdeEscuro
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        confirmarExclusao = false
                    }
                ) {
                    Text("Cancelar")
                }
            },
            containerColor = FundoCard,
            titleContentColor = VerdeEscuro,
            textContentColor = VerdeEscuro
        )
    }
}


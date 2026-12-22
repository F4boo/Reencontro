
package com.reencontro.ui.screens

import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reencontro.model.ObjetoPerdido
import com.reencontro.ui.components.MiniMapaLocalizacao
import com.reencontro.ui.theme.FundoCard
import com.reencontro.ui.theme.FundoReencontro
import com.reencontro.ui.theme.VerdeCampo
import com.reencontro.ui.theme.VerdeEscuro
import com.reencontro.ui.theme.VerdeTexto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import androidx.compose.ui.graphics.Color

private val categorias = listOf(
    "Eletrônicos",
    "Documentos",
    "Objetos pessoais",
    "Bijuterias e acessórios",
    "Roupas e calçados",
    "Bolsas e mochilas",
    "Chaves",
    "Material escolar",
    "Artigos esportivos",
    "Outros"
)

@Composable
fun PublicarScreen(
    onCadastrarObjeto: (
        ObjetoPerdido,
        (Boolean, String?) -> Unit
    ) -> Unit
) {

    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    // Dados do formulário

    var nomeObjeto by remember {
        mutableStateOf("")
    }

    var categoriaSelecionada by remember {
        mutableStateOf("")
    }

    var lugarEncontrado by remember {
        mutableStateOf("")
    }

    var dataEncontro by remember {
        mutableStateOf("")
    }

    var categoriaAberta by remember {
        mutableStateOf(false)
    }

    var opcoesImagemAbertas by remember {
        mutableStateOf(false)
    }

    var imagemSelecionada by remember {
        mutableStateOf<Bitmap?>(null)
    }

    var salvando by remember {
        mutableStateOf(false)
    }

    // Localização selecionada no mapa

    var latitudeSelecionada by remember {
        mutableStateOf<Double?>(null)
    }

    var longitudeSelecionada by remember {
        mutableStateOf<Double?>(null)
    }

    // Estado da identificação do endereço

    var buscandoEndereco by remember {
        mutableStateOf(false)
    }

    var geocodificacaoJob by remember {
        mutableStateOf<Job?>(null)
    }

    // Identifica consultas antigas para evitar
    // que um endereço anterior substitua o atual.

    var solicitacaoEndereco by remember {
        mutableIntStateOf(0)
    }

    val calendario = Calendar.getInstance()

    // Função para identificar o endereço pelas coordenadas

    fun identificarEndereco(
        latitude: Double,
        longitude: Double
    ) {

        // Cancela a consulta anterior

        geocodificacaoJob?.cancel()

        solicitacaoEndereco++

        val solicitacaoAtual = solicitacaoEndereco

        // Atualiza as coordenadas

        latitudeSelecionada = latitude
        longitudeSelecionada = longitude

        // Limpa o endereço anterior

        lugarEncontrado = ""

        buscandoEndereco = true

        geocodificacaoJob = scope.launch {

            val endereco = withContext(Dispatchers.IO) {

                try {

                    val geocoder = Geocoder(
                        contexto,
                        Locale("pt", "BR")
                    )

                    @Suppress("DEPRECATION")
                    val resultados = geocoder.getFromLocation(
                        latitude,
                        longitude,
                        1
                    )

                    val enderecoEncontrado =
                        resultados?.firstOrNull()

                    enderecoEncontrado?.let { endereco ->

                        // Primeiro tenta obter o endereço completo.

                        val enderecoCompleto =
                            endereco.getAddressLine(0)

                        if (!enderecoCompleto.isNullOrBlank()) {

                            enderecoCompleto

                        } else {

                            // Alternativa caso não exista endereço completo.

                            listOfNotNull(
                                endereco.featureName
                                    ?.takeIf { it.isNotBlank() },
                                endereco.thoroughfare
                                    ?.takeIf { it.isNotBlank() },
                                endereco.subLocality
                                    ?.takeIf { it.isNotBlank() },
                                endereco.locality
                                    ?.takeIf { it.isNotBlank() },
                                endereco.adminArea
                                    ?.takeIf { it.isNotBlank() }
                            )
                                .distinct()
                                .joinToString(", ")
                                .takeIf { it.isNotBlank() }
                        }
                    }

                } catch (e: Exception) {

                    null

                }
            }

            // Somente a consulta mais recente pode atualizar a tela.

            if (solicitacaoAtual == solicitacaoEndereco) {

                lugarEncontrado = endereco.orEmpty()

                buscandoEndereco = false

                if (endereco.isNullOrBlank()) {

                    Toast.makeText(
                        contexto,
                        "Não foi possível identificar esse endereço. Selecione outro ponto no mapa.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Limpar localização

    fun limparLocalizacao() {

        geocodificacaoJob?.cancel()

        solicitacaoEndereco++

        latitudeSelecionada = null
        longitudeSelecionada = null

        lugarEncontrado = ""

        buscandoEndereco = false
    }

    // Seleção de imagem da galeria

    val galeriaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->

        if (uri != null) {

            try {

                contexto.contentResolver
                    .openInputStream(uri)
                    ?.use { entrada ->

                        imagemSelecionada =
                            BitmapFactory.decodeStream(entrada)
                    }

            } catch (_: Exception) {

                Toast.makeText(
                    contexto,
                    "Não foi possível abrir a imagem",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // Captura de imagem pela câmera

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->

        if (bitmap != null) {

            imagemSelecionada = bitmap
        }
    }

    // Tela

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FundoReencontro)
            .padding(
                horizontal = 20.dp,
                vertical = 16.dp
            )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    FundoCard,
                    RoundedCornerShape(20.dp)
                )
                .padding(
                    horizontal = 24.dp,
                    vertical = 24.dp
                )
                .verticalScroll(
                    rememberScrollState()
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            // Nome do objeto

            OutlinedTextField(
                value = nomeObjeto,
                onValueChange = {
                    nomeObjeto = it
                },
                placeholder = {
                    Text(
                        "Nome do objeto",
                        color = VerdeTexto,
                        fontSize = 12.sp
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(30.dp),
                colors = campoCores(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(
                Modifier.height(14.dp)
            )

            // Categoria

            Box(
                modifier = Modifier.fillMaxWidth()
            ) {

                OutlinedTextField(
                    value = categoriaSelecionada,
                    onValueChange = {},
                    readOnly = true,
                    placeholder = {
                        Text(
                            "Categoria do objeto",
                            color = VerdeTexto,
                            fontSize = 12.sp
                        )
                    },
                    trailingIcon = {

                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = "Selecionar categoria",
                            tint = VerdeEscuro,
                            modifier = Modifier.clickable {
                                categoriaAberta = true
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(30.dp),
                    colors = campoCores(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            categoriaAberta = true
                        }
                )

                DropdownMenu(
                    expanded = categoriaAberta,
                    onDismissRequest = {
                        categoriaAberta = false
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .background(FundoCard)
                ) {

                    categorias.forEach { categoria ->

                        DropdownMenuItem(
                            text = {
                                Text(
                                    categoria,
                                    color = VerdeEscuro
                                )
                            },
                            onClick = {

                                categoriaSelecionada = categoria

                                categoriaAberta = false
                            }
                        )
                    }
                }
            }

            Spacer(
                Modifier.height(14.dp)
            )

            // Localização pelo mapa

            Text(
                text = "Local onde o objeto foi encontrado",
                color = VerdeEscuro,
                fontSize = 14.sp
            )

            Spacer(
                Modifier.height(8.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .background(
                        VerdeCampo,
                        RoundedCornerShape(14.dp)
                    )
            ) {

                MiniMapaLocalizacao(
                    onLocalSelecionado = { latitude, longitude ->

                        identificarEndereco(
                            latitude,
                            longitude
                        )
                    }
                )
            }

            Spacer(
                Modifier.height(10.dp)
            )

            // Resultado da localização

            when {

                buscandoEndereco -> {

                    CircularProgressIndicator(
                        color = VerdeEscuro,
                        modifier = Modifier.size(24.dp)
                    )

                    Spacer(
                        Modifier.height(6.dp)
                    )

                    Text(
                        text = "Identificando endereço...",
                        color = VerdeTexto,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                lugarEncontrado.isNotBlank() -> {

                    Text(
                        text = "Local selecionado:",
                        color = VerdeEscuro,
                        fontSize = 12.sp
                    )

                    Spacer(
                        Modifier.height(4.dp)
                    )

                    Text(
                        text = lugarEncontrado,
                        color = VerdeEscuro,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }

                else -> {

                    Text(
                        text = "Toque no mapa para marcar o local onde encontrou o objeto.",
                        color = VerdeTexto,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(
                Modifier.height(14.dp)
            )

            // Data de encontro

            Box(
                modifier = Modifier.fillMaxWidth()
            ) {

                OutlinedTextField(
                    value = dataEncontro,
                    onValueChange = {},
                    readOnly = true,
                    placeholder = {
                        Text(
                            "Data de encontro",
                            color = VerdeTexto,
                            fontSize = 12.sp
                        )
                    },
                    trailingIcon = {

                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = "Selecionar data",
                            tint = VerdeEscuro
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(30.dp),
                    colors = campoCores(),
                    modifier = Modifier.fillMaxWidth()
                )

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable {

                            DatePickerDialog(
                                contexto,
                                { _, ano, mes, dia ->

                                    dataEncontro =
                                        "%02d/%02d/%04d".format(
                                            dia,
                                            mes + 1,
                                            ano
                                        )
                                },
                                calendario.get(Calendar.YEAR),
                                calendario.get(Calendar.MONTH),
                                calendario.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                )
            }

            Spacer(
                Modifier.height(14.dp)
            )

            // Adicionar imagem

            OutlinedButton(
                onClick = {
                    opcoesImagemAbertas = true
                },
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = VerdeCampo,
                    contentColor = VerdeEscuro
                ),
                border = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {

                Icon(
                    Icons.Default.Image,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )

                Spacer(
                    Modifier.width(8.dp)
                )

                Text(
                    if (imagemSelecionada == null) {
                        "Adicionar imagem"
                    } else {
                        "Trocar imagem"
                    },
                    fontSize = 12.sp
                )
            }

            // Opções de imagem

            DropdownMenu(
                expanded = opcoesImagemAbertas,
                onDismissRequest = {
                    opcoesImagemAbertas = false
                },
                modifier = Modifier.background(FundoCard)
            ) {

                DropdownMenuItem(
                    text = {
                        Text("Escolher da galeria")
                    },
                    leadingIcon = {

                        Icon(
                            Icons.Default.Image,
                            contentDescription = null
                        )
                    },
                    onClick = {

                        opcoesImagemAbertas = false

                        galeriaLauncher.launch("image/*")
                    }
                )

                DropdownMenuItem(
                    text = {
                        Text("Tirar uma foto")
                    },
                    leadingIcon = {

                        Icon(
                            Icons.Default.CameraAlt,
                            contentDescription = null
                        )
                    },
                    onClick = {

                        opcoesImagemAbertas = false

                        cameraLauncher.launch(null)
                    }
                )
            }

            // Pré-visualização da imagem

            imagemSelecionada?.let { bitmap ->

                Spacer(
                    Modifier.height(12.dp)
                )

                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Imagem do objeto",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )

                TextButton(
                    onClick = {
                        imagemSelecionada = null
                    }
                ) {

                    Text(
                        "Remover imagem",
                        color = VerdeEscuro
                    )
                }
            }

            Spacer(
                Modifier.height(24.dp)
            )

            // Botões Limpar e Cadastrar

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                // Botão Limpar

                Button(
                    onClick = {

                        limparLocalizacao()

                        nomeObjeto = ""
                        categoriaSelecionada = ""
                        dataEncontro = ""
                        imagemSelecionada = null
                    },
                    enabled = !salvando,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VerdeCampo,
                        contentColor = VerdeEscuro
                    ),
                    shape = RoundedCornerShape(30.dp),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp
                    ),
                    modifier = Modifier.weight(1f)
                ) {

                    Text(
                        "Limpar",
                        fontSize = 12.sp
                    )
                }

                // Botão Cadastrar

                Button(
                    onClick = {

                        if (
                            nomeObjeto.isBlank() ||
                            categoriaSelecionada.isBlank() ||
                            lugarEncontrado.isBlank() ||
                            dataEncontro.isBlank() ||
                            latitudeSelecionada == null ||
                            longitudeSelecionada == null ||
                            buscandoEndereco
                        ) {

                            Toast.makeText(
                                contexto,
                                "Preencha todos os campos e selecione uma localização válida no mapa.",
                                Toast.LENGTH_LONG
                            ).show()

                        } else {

                            val novoObjeto = ObjetoPerdido(
                                nome = nomeObjeto.trim(),
                                categoria = categoriaSelecionada,
                                lugar = lugarEncontrado,
                                data = dataEncontro,
                                latitude = latitudeSelecionada,
                                longitude = longitudeSelecionada
                            )

                            salvando = true

                            onCadastrarObjeto(novoObjeto) { sucesso, mensagem ->

                                salvando = false

                                if (sucesso) {

                                    Toast.makeText(
                                        contexto,
                                        "Objeto cadastrado com sucesso!",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    limparLocalizacao()

                                    nomeObjeto = ""
                                    categoriaSelecionada = ""
                                    dataEncontro = ""
                                    imagemSelecionada = null

                                } else {

                                    Toast.makeText(
                                        contexto,
                                        mensagem ?: "Erro ao cadastrar objeto.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    },
                    enabled = !salvando,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VerdeCampo,
                        contentColor = VerdeEscuro
                    ),
                    shape = RoundedCornerShape(30.dp),
                    contentPadding = PaddingValues(
                        horizontal = 12.dp
                    ),
                    modifier = Modifier.weight(1.3f)
                ) {

                    Text(
                        if (salvando) {
                            "Salvando..."
                        } else {
                            "Cadastrar objeto perdido"
                        },
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

// Cores dos campos


@Composable
private fun campoCores() = OutlinedTextFieldDefaults.colors(

    focusedContainerColor = Color.White,

    unfocusedContainerColor = Color.White,

    focusedBorderColor = VerdeTexto,

    unfocusedBorderColor = VerdeTexto,

    focusedTextColor = VerdeEscuro,

    unfocusedTextColor = VerdeEscuro,

    cursorColor = VerdeEscuro,

    focusedPlaceholderColor = VerdeTexto,

    unfocusedPlaceholderColor = VerdeTexto
)


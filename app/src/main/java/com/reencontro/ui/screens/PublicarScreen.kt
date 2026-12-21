
package com.reencontro.ui.screens

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.reencontro.model.ObjetoPerdido
import com.reencontro.ui.theme.FundoCard
import com.reencontro.ui.theme.FundoReencontro
import com.reencontro.ui.theme.VerdeCampo
import com.reencontro.ui.theme.VerdeEscuro
import com.reencontro.ui.theme.VerdeTexto
import java.util.Calendar
import androidx.compose.runtime.rememberUpdatedState
import android.graphics.Color
import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import com.reencontro.ui.components.MiniMapaLocalizacao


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



@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun MiniMapaLocalizacao(
    onLocalSelecionado: (Double, Double) -> Unit
) {
    val handler = remember {
        Handler(Looper.getMainLooper())
    }

    val callbackAtualizado by rememberUpdatedState(onLocalSelecionado)

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport"
                content="width=device-width, initial-scale=1.0">

            <link rel="stylesheet"
                href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">

            <style>
                html, body {
                    width: 100%;
                    height: 100%;
                    margin: 0;
                    padding: 0;
                    overflow: hidden;
                }

                #status {
                    height: 32px;
                    box-sizing: border-box;
                    padding: 8px;
                    background: #e8f2e8;
                    color: #245c42;
                    font-family: Arial;
                    font-size: 12px;
                }

                #map {
                    width: 100%;
                    height: 318px;
                    min-height: 318px;
                    background: #eeeeee;
                }
            </style>
        </head>

        <body>
            <div id="status">Carregando mapa...</div>
            <div id="map"></div>

            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>

            <script>
                window.onerror = function(message) {
                    document.getElementById('status').innerText =
                        'Erro JavaScript: ' + message;
                };

                if (typeof L === 'undefined') {

                    document.getElementById('status').innerText =
                        'Erro ao carregar Leaflet.';

                } else {

                    window.mapa = L.map('map').setView(
                        [-8.0476, -34.8770], 13
                    );

                    var marcador = null;

                    var tiles = L.tileLayer(
                        'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                        {
                            maxZoom: 19,
                            attribution: '&copy; OpenStreetMap'
                        }
                    ).addTo(window.mapa);

                    tiles.on('load', function() {
                        document.getElementById('status').innerText =
                            'Toque no mapa para escolher o local';
                    });

                    tiles.on('tileerror', function() {
                        document.getElementById('status').innerText =
                            'Erro ao carregar imagens do mapa.';
                    });

                    window.mapa.on('click', function(e) {

                        var latitude = e.latlng.lat;
                        var longitude = e.latlng.lng;

                        if (marcador !== null) {
                            window.mapa.removeLayer(marcador);
                        }

                        marcador = L.marker([
                            latitude,
                            longitude
                        ]).addTo(window.mapa);

                        marcador.bindPopup(
                            'Local selecionado'
                        ).openPopup();

                        document.getElementById('status').innerText =
                            'Localização selecionada!';

                        Reencontro.selecionarLocal(
                            latitude,
                            longitude
                        );
                    });

                    setTimeout(function() {
                        window.mapa.invalidateSize();
                    }, 500);
                }
            </script>
        </body>
        </html>
    """.trimIndent()

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp),

        factory = { context ->

            WebView(context).apply {

                setBackgroundColor(Color.WHITE)

                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true

                webChromeClient = object : WebChromeClient() {

                    override fun onConsoleMessage(
                        consoleMessage: android.webkit.ConsoleMessage
                    ): Boolean {

                        Log.e(
                            "MiniMapa",
                            consoleMessage.message()
                        )

                        return true
                    }
                }

                addJavascriptInterface(
                    object {

                        @JavascriptInterface
                        fun selecionarLocal(
                            latitude: Double,
                            longitude: Double
                        ) {
                            handler.post {
                                callbackAtualizado(
                                    latitude,
                                    longitude
                                )
                            }
                        }
                    },
                    "Reencontro"
                )

                webViewClient = object : WebViewClient() {

                    override fun onPageFinished(
                        view: WebView?,
                        url: String?
                    ) {
                        super.onPageFinished(view, url)

                        view?.postDelayed({

                            view.evaluateJavascript(
                                """
                                if (window.mapa) {
                                    window.mapa.invalidateSize();
                                }
                                """.trimIndent(),
                                null
                            )

                        }, 500)
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: android.webkit.WebResourceRequest?,
                        error: android.webkit.WebResourceError?
                    ) {
                        super.onReceivedError(view, request, error)

                        if (request?.isForMainFrame == true) {
                            Log.e(
                                "MiniMapa",
                                "Erro ao carregar página: ${error?.description}"
                            )
                        }
                    }
                }

                loadDataWithBaseURL(
                    "https://appassets.androidplatform.net/",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        }
    )
}

@Composable
fun PublicarScreen(
    onCadastrarObjeto: (
        ObjetoPerdido,
        (Boolean, String?) -> Unit
    ) -> Unit
) {
    val contexto = LocalContext.current

    var nomeObjeto by remember { mutableStateOf("") }
    var categoriaSelecionada by remember { mutableStateOf("") }
    var lugarEncontrado by remember { mutableStateOf("") }
    var dataEncontro by remember { mutableStateOf("") }

    var categoriaAberta by remember { mutableStateOf(false) }
    var opcoesImagemAbertas by remember { mutableStateOf(false) }

    var imagemSelecionada by remember { mutableStateOf<Bitmap?>(null) }
    var salvando by remember { mutableStateOf(false) }

    var latitudeSelecionada by remember {
        mutableStateOf<Double?>(null)
    }

    var longitudeSelecionada by remember {
        mutableStateOf<Double?>(null)
    }

    val calendario = Calendar.getInstance()

    val galeriaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                contexto.contentResolver.openInputStream(uri)?.use { entrada ->
                    imagemSelecionada = BitmapFactory.decodeStream(entrada)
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

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            imagemSelecionada = bitmap
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FundoReencontro)
            .padding(horizontal = 20.dp, vertical = 16.dp)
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
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(16.dp))

            // Nome do objeto
            OutlinedTextField(
                value = nomeObjeto,
                onValueChange = { nomeObjeto = it },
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

            Spacer(Modifier.height(14.dp))

            // Categoria
            Box(modifier = Modifier.fillMaxWidth()) {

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

            Spacer(Modifier.height(14.dp))

            // Lugar onde o objeto foi encontrado
            OutlinedTextField(
                value = lugarEncontrado,
                onValueChange = { lugarEncontrado = it },
                placeholder = {
                    Text(
                        "Lugar onde foi encontrado",
                        color = VerdeTexto,
                        fontSize = 12.sp
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(30.dp),
                colors = campoCores(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))

            // Mini mapa
            Text(
                text = "Selecione a localização no mapa",
                color = VerdeEscuro,
                fontSize = 14.sp
            )

            Spacer(Modifier.height(8.dp))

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
                        latitudeSelecionada = latitude
                        longitudeSelecionada = longitude
                    }
                )
            }

            Spacer(Modifier.height(8.dp))

            if (
                latitudeSelecionada != null &&
                longitudeSelecionada != null
            ) {
                Text(
                    text = "Localização selecionada!",
                    color = VerdeEscuro,
                    fontSize = 12.sp
                )

                Text(
                    text = "Latitude: $latitudeSelecionada\nLongitude: $longitudeSelecionada",
                    color = VerdeTexto,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                Text(
                    text = "Toque no mapa para marcar o local onde encontrou o objeto.",
                    color = VerdeTexto,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(14.dp))

            // Data de encontro
            Box(modifier = Modifier.fillMaxWidth()) {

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
                                    dataEncontro = "%02d/%02d/%04d".format(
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

            Spacer(Modifier.height(14.dp))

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

                Spacer(Modifier.width(8.dp))

                Text(
                    if (imagemSelecionada == null) {
                        "Adicionar imagem"
                    } else {
                        "Trocar imagem"
                    },
                    fontSize = 12.sp
                )
            }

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

                Spacer(Modifier.height(12.dp))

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

            Spacer(Modifier.height(24.dp))

            // Botões Limpar e Cadastrar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Button(
                    onClick = {
                        nomeObjeto = ""
                        categoriaSelecionada = ""
                        lugarEncontrado = ""
                        dataEncontro = ""
                        imagemSelecionada = null
                        latitudeSelecionada = null
                        longitudeSelecionada = null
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

                Button(
                    onClick = {

                        if (
                            nomeObjeto.isBlank() ||
                            categoriaSelecionada.isBlank() ||
                            lugarEncontrado.isBlank() ||
                            dataEncontro.isBlank() ||
                            latitudeSelecionada == null ||
                            longitudeSelecionada == null
                        ) {

                            Toast.makeText(
                                contexto,
                                "Preencha todos os campos e selecione a localização no mapa",
                                Toast.LENGTH_LONG
                            ).show()

                        } else {

                            val novoObjeto = ObjetoPerdido(
                                nome = nomeObjeto.trim(),
                                categoria = categoriaSelecionada,
                                lugar = lugarEncontrado.trim(),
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

                                    nomeObjeto = ""
                                    categoriaSelecionada = ""
                                    lugarEncontrado = ""
                                    dataEncontro = ""
                                    imagemSelecionada = null
                                    latitudeSelecionada = null
                                    longitudeSelecionada = null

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

@Composable
private fun campoCores() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = VerdeCampo,
    unfocusedContainerColor = VerdeCampo,
    focusedBorderColor = VerdeCampo,
    unfocusedBorderColor = VerdeCampo,
    focusedTextColor = VerdeEscuro,
    unfocusedTextColor = VerdeEscuro,
    cursorColor = VerdeEscuro
)

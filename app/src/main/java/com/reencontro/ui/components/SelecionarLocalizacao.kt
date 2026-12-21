
package com.reencontro.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SelecionarLocalizacao(
    onLocalSelecionado: (Double, Double) -> Unit,
    onCancelar: () -> Unit
) {
    var latitude by remember { mutableStateOf<Double?>(null) }
    var longitude by remember { mutableStateOf<Double?>(null) }

    var statusMapa by remember {
        mutableStateOf("Carregando mapa...")
    }

    val html = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport"
                content="width=device-width, initial-scale=1.0">

            <link rel="icon" href="data:,">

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

                body {
                    display: flex;
                    flex-direction: column;
                }

                #status {
                    padding: 10px;
                    background: #e8f2e8;
                    color: #245c42;
                    font-family: Arial;
                    font-size: 13px;
                }

                #map {
                    flex: 1;
                    width: 100%;
                    min-height: 300px;
                    background: #eeeeee;
                }
            </style>
        </head>

        <body>

            <div id="status">Carregando biblioteca Leaflet...</div>
            <div id="map"></div>

            <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>

            <script>

                window.onerror = function(message, source, line) {
                    document.getElementById('status').innerText =
                        'Erro JavaScript: ' + message + ' (linha ' + line + ')';
                };

                if (typeof L === 'undefined') {

                    document.getElementById('status').innerText =
                        'ERRO: Leaflet não foi carregado.';

                } else {

                    document.getElementById('status').innerText =
                        'Leaflet carregado! Toque no local desejado.';

                    var map = L.map('map').setView(
                        [-8.0476, -34.8770], 13
                    );

                    var tiles = L.tileLayer(
                        'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                        {
                            maxZoom: 19,
                            attribution: '&copy; OpenStreetMap'
                        }
                    ).addTo(map);

                    var marcador = null;

                    tiles.on('load', function() {
                        if (!marcador) {
                            document.getElementById('status').innerText =
                                'Mapa carregado! Toque no local desejado.';
                        }
                    });

                    tiles.on('tileerror', function(event) {
                        document.getElementById('status').innerText =
                            'Erro ao carregar imagens do mapa.';
                        console.error('Erro no mapa:', event.tile.src);
                    });

                    map.on('click', function(e) {

                        var lat = e.latlng.lat;
                        var lng = e.latlng.lng;

                        if (marcador) {
                            map.removeLayer(marcador);
                        }

                        marcador = L.marker([lat, lng]).addTo(map);

                        marcador.bindPopup('Local selecionado').openPopup();

                        document.getElementById('status').innerText =
                            'Local selecionado com sucesso!';

                        console.log('Coordenadas:', lat, lng);

                        Reencontro.selecionarLocal(lat, lng);
                    });

                    setTimeout(function() {
                        map.invalidateSize();
                    }, 500);
                }

            </script>

        </body>
        </html>
    """.trimIndent()

    val handler = remember {
        Handler(Looper.getMainLooper())
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {

        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),

            factory = { context ->

                WebView(context).apply {

                    setBackgroundColor(Color.WHITE)

                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true

                    addJavascriptInterface(
                        object {

                            @JavascriptInterface
                            fun selecionarLocal(
                                lat: Double,
                                lng: Double
                            ) {
                                Log.d(
                                    "REENCONTRO_MAPA",
                                    "Coordenadas recebidas: $lat, $lng"
                                )

                                handler.post {
                                    latitude = lat
                                    longitude = lng
                                    statusMapa = "Localização selecionada!"
                                }
                            }

                        },
                        "Reencontro"
                    )

                    webViewClient = object : WebViewClient() {

                        override fun onPageFinished(
                            view: WebView,
                            url: String
                        ) {
                            view.evaluateJavascript(
                                "setTimeout(function() { map.invalidateSize(); }, 500);",
                                null
                            )
                        }
                    }

                    webChromeClient = object : WebChromeClient() {

                        override fun onConsoleMessage(
                            consoleMessage: ConsoleMessage
                        ): Boolean {

                            Log.e(
                                "SelecionarLocalizacao",
                                consoleMessage.message()
                            )

                            return true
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

        Text(
            text = statusMapa,
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 6.dp
            ),
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = if (
                latitude != null && longitude != null
            ) {
                "Latitude: $latitude\nLongitude: $longitude"
            } else {
                "Toque no mapa para selecionar o local."
            },
            modifier = Modifier.padding(12.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            OutlinedButton(
                onClick = onCancelar,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancelar")
            }

            Button(
                onClick = {
                    val lat = latitude
                    val lng = longitude

                    if (lat != null && lng != null) {
                        onLocalSelecionado(lat, lng)
                    }
                },
                enabled = latitude != null && longitude != null,
                modifier = Modifier.weight(1f)
            ) {
                Text("Confirmar local")
            }
        }
    }
}


package com.reencontro.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.reencontro.model.ObjetoPerdido
import org.json.JSONArray
import org.json.JSONObject

private class MapaBridge(
    private val aoSelecionar: (String) -> Unit
) {
    @JavascriptInterface
    fun selecionarObjeto(id: String) {
        aoSelecionar(id)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapaReencontro(
    objetos: List<ObjetoPerdido>,
    modifier: Modifier = Modifier,
    onObjetoSelecionado: (ObjetoPerdido) -> Unit
) {
    val objetosAtuais by rememberUpdatedState(objetos)
    val callbackAtualizado by rememberUpdatedState(onObjetoSelecionado)

    val jsonObjetos = JSONArray().apply {
        objetos.forEach { objeto ->
            val latitude = objeto.latitude
            val longitude = objeto.longitude

            if (latitude != null && longitude != null) {
                put(
                    JSONObject().apply {
                        put("id", objeto.id)
                        put("nome", objeto.nome)
                        put("lugar", objeto.lugar)
                        put("latitude", latitude)
                        put("longitude", longitude)
                    }
                )
            }
        }
    }.toString()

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
                }

                #status {
                    padding: 12px;
                    background: #e8f2e8;
                    color: #245c42;
                    font-family: Arial;
                }

                #map {
                    width: 100%;
                    height: 85vh;
                    min-height: 300px;
                    background: #eeeeee;
                }
            </style>
        </head>

        <body>
            <div id="status">Carregando mapa...</div>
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
                        'Mapa carregado!';

                    var map = L.map('map').setView(
                        [-8.0476, -34.8770], 13
                    );

                    L.tileLayer(
                        'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                        {
                            maxZoom: 19,
                            attribution: '&copy; OpenStreetMap'
                        }
                    ).addTo(map);

                    var marcadores = [];

                    function atualizarMarcadores(objetos) {

                        marcadores.forEach(function(marcador) {
                            map.removeLayer(marcador);
                        });

                        marcadores = [];

                        objetos.forEach(function(objeto) {

                            var latitude = Number(objeto.latitude);
                            var longitude = Number(objeto.longitude);

                            if (!isFinite(latitude) || !isFinite(longitude)) {
                                return;
                            }

                            var marcador = L.marker([
                                latitude,
                                longitude
                            ]).addTo(map);

                            var nome = String(objeto.nome || 'Objeto encontrado');
                            var lugar = String(objeto.lugar || 'Local não informado');

                            var popup = '<b>' + nome + '</b><br>' + lugar +
                                '<br><small>Toque no marcador para ver os detalhes</small>';

                            marcador.bindPopup(popup);

                            marcador.on('click', function() {
                                if (window.Reencontro) {
                                    window.Reencontro.selecionarObjeto(
                                        String(objeto.id)
                                    );
                                }
                            });

                            marcadores.push(marcador);
                        });

                        if (marcadores.length > 0) {
                            var grupo = L.featureGroup(marcadores);
                            map.fitBounds(grupo.getBounds(), {
                                padding: [30, 30],
                                maxZoom: 15
                            });

                            document.getElementById('status').innerText =
                                marcadores.length + ' objeto(s) encontrado(s) no mapa!';
                        } else {
                            document.getElementById('status').innerText =
                                'Nenhum objeto com localização cadastrada.';
                        }
                    }

                    window.atualizarMarcadores = atualizarMarcadores;

                    setTimeout(function() {
                        map.invalidateSize();
                    }, 500);
                }
            </script>
        </body>
        </html>
    """.trimIndent()

    AndroidView(
        modifier = modifier,
        factory = { context ->

            WebView(context).apply {

                setBackgroundColor(Color.WHITE)

                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true

                addJavascriptInterface(
                    MapaBridge { id ->
                        post {
                            val objeto = objetosAtuais.firstOrNull {
                                it.id == id
                            }

                            if (objeto != null) {
                                callbackAtualizado(objeto)
                            }
                        }
                    },
                    "Reencontro"
                )

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(
                        consoleMessage: android.webkit.ConsoleMessage
                    ): Boolean {
                        Log.e(
                            "MapaReencontro",
                            consoleMessage.message()
                        )
                        return true
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(
                        view: WebView?,
                        url: String?
                    ) {
                        super.onPageFinished(view, url)

                        val dados = tag as? String ?: "[]"

                        evaluateJavascript(
                            "window.atualizarMarcadores && " +
                                    "window.atualizarMarcadores($dados);",
                            null
                        )
                    }
                }

                tag = jsonObjetos

                loadDataWithBaseURL(
                    "https://appassets.androidplatform.net/",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        update = { webView ->

            webView.tag = jsonObjetos

            webView.evaluateJavascript(
                "window.atualizarMarcadores && " +
                        "window.atualizarMarcadores($jsonObjetos);",
                null
            )
        }
    )
}

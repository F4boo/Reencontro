
package com.reencontro.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MiniMapaLocalizacao(
    onLocalSelecionado: (Double, Double) -> Unit
) {
    val handler = remember {
        Handler(Looper.getMainLooper())
    }

    val callbackAtualizado by rememberUpdatedState(onLocalSelecionado)

    // TESTE 1: verifica se a função está sendo executada
    SideEffect {
        Log.e(
            "MiniMapa",
            "A função MiniMapaLocalizacao foi executada"
        )
    }

    val html = """
    <!DOCTYPE html>
    <html>
    <head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0">

        <link
            rel="stylesheet"
            href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"
        />

        <style>
            html, body {
                width: 100%;
                height: 230px;
                margin: 0;
                padding: 0;
                overflow: hidden;
            }

            #map {
                width: 100%;
                height: 230px;
                min-height: 230px;
                background-color: #eeeeee;
            }
        </style>
    </head>

    <body>

        <div id="map"></div>

        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>

        <script>
            window.onload = function() {

                if (typeof L === 'undefined') {
                    document.body.innerHTML =
                        '<h3>Erro ao carregar o Leaflet</h3>';
                    return;
                }

                window.mapa = L.map('map').setView(
                    [-8.0476, -34.8770],
                    13
                );

                L.tileLayer(
                    'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
                    {
                        maxZoom: 19,
                        attribution: '© OpenStreetMap'
                    }
                ).addTo(window.mapa);

                // Um único marcador, inicialmente em Recife.
                var marcadorSelecionado = L.marker(
                    [-8.0476, -34.8770]
                ).addTo(window.mapa);

                marcadorSelecionado.bindPopup(
                    'Local selecionado'
                );

                window.mapa.on('click', function(e) {

                    // Move o marcador para o local clicado.
                    marcadorSelecionado.setLatLng(e.latlng);

                    marcadorSelecionado.openPopup();

                    // Envia as coordenadas para o Kotlin.
                    Reencontro.selecionarLocal(
                        e.latlng.lat,
                        e.latlng.lng
                    );
                });

                setTimeout(function() {
                    window.mapa.invalidateSize();
                }, 1000);
            };
        </script>

    </body>
    </html>
""".trimIndent()

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(230.dp),

        factory = { context ->

            // TESTE 2: verifica se o AndroidView está criando o WebView
            Log.e(
                "MiniMapa",
                "O AndroidView está criando o WebView"
            )

            WebView(context).apply {

                setBackgroundColor(Color.WHITE)

                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true

                webViewClient = object : WebViewClient() {

                    override fun onPageStarted(
                        view: WebView?,
                        url: String?,
                        favicon: android.graphics.Bitmap?
                    ) {
                        super.onPageStarted(view, url, favicon)

                        Log.e(
                            "MiniMapa",
                            "Iniciou carregamento: $url"
                        )
                    }

                    override fun onPageFinished(
                        view: WebView?,
                        url: String?
                    ) {
                        super.onPageFinished(view, url)

                        Log.e(
                            "MiniMapa",
                            "Página carregada: $url"
                        )

                        view?.postDelayed({

                            view.evaluateJavascript(
                                """
                                if (window.mapa) {
                                    window.mapa.invalidateSize();
                                    'Mapa inicializado';
                                } else {
                                    'Mapa não inicializado';
                                }
                                """.trimIndent()
                            ) { resultado ->

                                Log.e(
                                    "MiniMapa",
                                    "Resultado JavaScript: $resultado"
                                )
                            }

                        }, 1000)
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: android.webkit.WebResourceRequest?,
                        error: android.webkit.WebResourceError?
                    ) {
                        super.onReceivedError(
                            view,
                            request,
                            error
                        )

                        Log.e(
                            "MiniMapa",
                            "Erro: ${error?.description} | URL: ${request?.url}"
                        )
                    }

                    override fun onReceivedHttpError(
                        view: WebView?,
                        request: android.webkit.WebResourceRequest?,
                        errorResponse: android.webkit.WebResourceResponse?
                    ) {
                        super.onReceivedHttpError(
                            view,
                            request,
                            errorResponse
                        )

                        Log.e(
                            "MiniMapa",
                            "Erro HTTP: ${errorResponse?.statusCode} | URL: ${request?.url}"
                        )
                    }
                }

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

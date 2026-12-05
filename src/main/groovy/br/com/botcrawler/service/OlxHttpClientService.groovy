package br.com.botcrawler.service

import br.com.botcrawler.model.ParametrosBusca
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import groovyx.net.http.ApacheHttpBuilder
import groovyx.net.http.FromServer
import groovyx.net.http.HttpBuilder
import org.apache.http.client.config.CookieSpecs
import org.apache.http.client.config.RequestConfig
import org.apache.http.impl.client.BasicCookieStore

import java.nio.charset.StandardCharsets

class OlxHttpClientService {

    static final String BASE_URL = 'https://www.olx.com.br'

    private static final String USER_AGENT =
            'Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36'

    private final String baseUrl
    private final String cookieSessao
    private final String flareSolverrUrl
    private HttpBuilder httpClient

    OlxHttpClientService(
            String baseUrl = BASE_URL,
            String cookieSessao = System.getenv('OLX_COOKIE'),
            String flareSolverrUrl = System.getenv('FLARESOLVERR_URL')
    ) {
        this.baseUrl = baseUrl
        this.cookieSessao = cookieSessao?.trim()
        this.flareSolverrUrl = flareSolverrUrl?.trim()
    }

    String buscarPaginaHtml(ParametrosBusca params, int numeroPagina) {
        validarEntradas(params, numeroPagina)

        if (flareSolverrUrl) {
            return buscarViaFlareSolverr(params, numeroPagina)
        }
        return buscarDireto(params, numeroPagina)
    }

    Map<String, Object> montarQueryParams(ParametrosBusca params, int numeroPagina) {
        validarEntradas(params, numeroPagina)
        return [
                q : params.produto.trim(),
                sp: params.ordenacao,
                o : numeroPagina
        ]
    }

    private String buscarDireto(ParametrosBusca params, int numeroPagina) {
        HttpBuilder http = obterClienteHttp()
        Map<String, Object> queryParams = montarQueryParams(params, numeroPagina)

        return http.get(String) {
            request.uri.path = params.caminhoRelativo
            request.uri.query = queryParams
            request.headers['Referer'] = numeroPagina > 1
                    ? "${baseUrl}${params.caminhoRelativo}?q=${URLEncoder.encode(params.produto, 'UTF-8')}&sp=${params.ordenacao}&o=${numeroPagina - 1}"
                    : "${baseUrl}/"
            response.failure { FromServer fs ->
                throw new RuntimeException(
                        "Falha HTTP ${fs.statusCode} ao acessar '${params.caminhoRelativo}' (página ${numeroPagina}). " +
                                (fs.statusCode == 403
                                        ? 'Bloqueio do Cloudflare detectado. Configure FLARESOLVERR_URL no .env para contornar o TLS/Cloudflare.'
                                        : '')
                )
            }
        }
    }

    private String buscarViaFlareSolverr(ParametrosBusca params, int numeroPagina) {
        String queryString = montarQueryParams(params, numeroPagina)
                .collect { k, v -> "${k}=${URLEncoder.encode(v.toString(), 'UTF-8')}" }
                .join('&')
        String urlAlvo = "${baseUrl}${params.caminhoRelativo}?${queryString}"

        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(15_000)
                .setSocketTimeout(65_000)
                .build()

        HttpBuilder flareHttp = ApacheHttpBuilder.configure {
            client.clientCustomizer { builder ->
                builder.setDefaultRequestConfig(requestConfig)
            }
            request.uri = flareSolverrUrl
            request.contentType = 'application/json'
            response.parser('application/json') { config, FromServer fromServer ->
                new JsonSlurper().parseText(fromServer.inputStream.getText(StandardCharsets.UTF_8.name()))
            }
        }

        String payload = JsonOutput.toJson([
                cmd       : 'request.get',
                url       : urlAlvo,
                maxTimeout: 60000
        ])

        def resposta = flareHttp.post {
            request.body = payload
            response.failure { FromServer fs ->
                throw new RuntimeException("Falha HTTP ${fs.statusCode} ao consultar FlareSolverr em '${flareSolverrUrl}'.")
            }
        }

        if (resposta?.status != 'ok' || !resposta?.solution?.response) {
            throw new RuntimeException("FlareSolverr não retornou HTML válido: ${resposta?.message ?: 'erro desconhecido'}")
        }

        return resposta.solution.response.toString()
    }

    protected HttpBuilder obterClienteHttp() {
        if (httpClient == null) {
            httpClient = criarClienteHttp()
        }
        return httpClient
    }

    protected HttpBuilder criarClienteHttp() {
        BasicCookieStore cookieStore = new BasicCookieStore()
        RequestConfig requestConfig = RequestConfig.custom()
                .setCookieSpec(CookieSpecs.STANDARD)
                .setConnectTimeout(15_000)
                .setSocketTimeout(15_000)
                .build()

        return ApacheHttpBuilder.configure {
            client.clientCustomizer { builder ->
                builder.setDefaultCookieStore(cookieStore)
                builder.setDefaultRequestConfig(requestConfig)
            }

            request.uri = baseUrl
            request.headers['User-Agent'] = USER_AGENT
            request.headers['Accept'] = 'text/html,application/xhtml+xml,application/xml;q=0.9,image/jxl,image/avif,image/webp,image/apng,*/*;q=0.8,application/signed-exchange;v=b3;q=0.7'
            request.headers['Accept-Language'] = 'pt-BR,pt;q=0.9,en-US;q=0.8,en;q=0.7'
            request.headers['Sec-Ch-Ua'] = '"Chromium";v="158", "Not.A/Brand";v="24", "Google Chrome";v="158"'
            request.headers['Sec-Ch-Ua-Mobile'] = '?0'
            request.headers['Sec-Ch-Ua-Platform'] = '"Linux"'
            request.headers['Sec-Fetch-Dest'] = 'document'
            request.headers['Sec-Fetch-Mode'] = 'navigate'
            request.headers['Sec-Fetch-Site'] = 'none'
            request.headers['Sec-Fetch-User'] = '?1'
            request.headers['Upgrade-Insecure-Requests'] = '1'

            if (cookieSessao) {
                request.headers['Cookie'] = cookieSessao
            }

            response.parser('text/html') { config, FromServer fromServer ->
                fromServer.inputStream.getText(StandardCharsets.UTF_8.name())
            }
            response.parser('application/xhtml+xml') { config, FromServer fromServer ->
                fromServer.inputStream.getText(StandardCharsets.UTF_8.name())
            }
        }
    }

    private static void validarEntradas(ParametrosBusca params, int numeroPagina) {
        if (params == null) {
            throw new IllegalArgumentException('Os parâmetros de busca não podem ser nulos.')
        }
        params.validar()
        if (numeroPagina < 1) {
            throw new IllegalArgumentException('O número da página deve ser maior ou igual a 1.')
        }
    }
}
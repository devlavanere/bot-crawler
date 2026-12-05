// src/main/groovy/br/com/botcrawler/service/parser/NextDataJsonParser.groovy
package br.com.botcrawler.service.parser

import br.com.botcrawler.model.Anuncio
import groovy.json.JsonException
import groovy.json.JsonSlurper
import org.jsoup.Jsoup

class NextDataJsonParser implements AnuncioParserStrategy {

    @Override
    List<Anuncio> extrair(String html) {
        if (!html?.trim()) {
            return []
        }

        String scriptJson = Jsoup.parse(html).selectFirst('script#__NEXT_DATA__')?.data()
        if (!scriptJson?.trim()) {
            return []
        }

        def json
        try {
            json = new JsonSlurper().parseText(scriptJson)
        } catch (JsonException ignored) {
            return []
        }

        def ads = json?.props?.pageProps?.ads
        if (!(ads instanceof Collection)) {
            return []
        }

        return ads.collect { ad ->
            BigDecimal preco = AnuncioNormalizer.normalizarPreco(ad?.price?.toString())
            new Anuncio(
                    titulo: (ad?.subject ?: ad?.title ?: '').toString().trim(),
                    valor: preco,
                    endereco: (ad?.location ?: 'Não informado').toString().trim(),
                    url: AnuncioNormalizer.normalizarUrl(ad?.url?.toString())
            )
        }.findAll { Anuncio anuncio -> anuncio.isValido() }
    }
}
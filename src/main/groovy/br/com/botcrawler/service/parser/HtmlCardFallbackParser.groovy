package br.com.botcrawler.service.parser

import br.com.botcrawler.model.Anuncio
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.select.Elements

class HtmlCardFallbackParser implements AnuncioParserStrategy {

    private static final String SELETOR_CARDS =
            'section[data-ds-component="DS-NewAdCard"], section.olx-adcard, li[data-ds-component="DS-AdCard"]'

    @Override
    List<Anuncio> extrair(String html) {
        if (!html?.trim()) {
            return []
        }

        Document doc = Jsoup.parse(html)
        Elements cards = doc.select(SELETOR_CARDS)
        if (cards.isEmpty()) {
            return []
        }

        return cards.collect { Element card -> extrairCard(card) }
                .findAll { Anuncio anuncio -> anuncio != null && anuncio.isValido() }
    }

    private static Anuncio extrairCard(Element card) {
        Element linkEl = card.selectFirst('a[data-ds-component="DS-NewAdCard-Link"], a[href]')
        String url = AnuncioNormalizer.normalizarUrl(linkEl?.attr('href'))

        String titulo = card.selectFirst('h2, h3, [data-testid="adcard-title"]')?.text()?.trim()
                ?: linkEl?.attr('title')?.trim()
                ?: ''

        String precoTexto = card.selectFirst('h3[aria-label*="Preço"], [data-testid="adcard-price"], .olx-adcard__price')?.text()
                ?: card.select('span, p, h3').find { it.text()?.contains('R$') }?.text()
        BigDecimal valor = AnuncioNormalizer.normalizarPreco(precoTexto)

        String endereco = card.selectFirst('[data-testid="adcard-location"], .olx-adcard__location, p[aria-label*="Localização"]')?.text()?.trim()
                ?: 'Não informado'

        return new Anuncio(
                titulo: titulo,
                valor: valor,
                endereco: endereco,
                url: url
        )
    }
}
package br.com.botcrawler.service.parser

import br.com.botcrawler.model.Anuncio
import spock.lang.Specification

class HtmlCardFallbackParserSpec extends Specification {

    HtmlCardFallbackParser parser = new HtmlCardFallbackParser()

    private String carregarFixture() {
        return this.class.getResource('/fixtures/olx_pagina_mock.html').getText('UTF-8')
    }

    def "deve extrair anúncios dos cards HTML descartando anúncios sem preço"() {
        when:
        List<Anuncio> anuncios = parser.extrair(carregarFixture())

        then:
        anuncios.size() == 2

        anuncios[0].titulo == 'iPhone 11 64GB Preto'
        anuncios[0].valor == 1450
        anuncios[0].endereco == 'Goiânia, Setor Bueno'
        anuncios[0].url == 'https://go.olx.com.br/grande-goiania-e-anapolis/celulares/iphone-11-64gb-preto-1001'

        anuncios[1].titulo == 'iPhone 11 128GB Branco'
        anuncios[1].valor == 1790.50
        anuncios[1].endereco == 'Anápolis, Centro'
        anuncios[1].url == 'https://www.olx.com.br/grande-goiania-e-anapolis/celulares/iphone-11-128gb-branco-1002'
    }

    def "deve retornar lista vazia para HTML sem cards ou nulo"() {
        expect:
        parser.extrair('<html><body><p>Nenhum anúncio</p></body></html>').isEmpty()
        parser.extrair('').isEmpty()
        parser.extrair(null).isEmpty()
    }
}
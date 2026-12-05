package br.com.botcrawler.service.parser

import br.com.botcrawler.model.Anuncio
import spock.lang.Specification
import spock.lang.Unroll

class NextDataJsonParserSpec extends Specification {

    NextDataJsonParser parser = new NextDataJsonParser()

    private String carregarFixture() {
        return this.class.getResource('/fixtures/olx_pagina_mock.html').getText('UTF-8')
    }

    @Unroll
    def "deve normalizar preço '#entrada' para #esperado"() {
        expect:
        AnuncioNormalizer.normalizarPreco(entrada) == esperado

        where:
        entrada         | esperado
        'R$ 1.450'      | 1450
        'R$ 1.790,50'   | 1790.50
        'R$ 999,99'     | 999.99
        'A combinar'    | null
        ''              | null
        null            | null
    }

    def "deve extrair apenas anúncios válidos do __NEXT_DATA__ e normalizar URL relativa"() {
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

    def "deve retornar lista vazia quando o JSON __NEXT_DATA__ estiver ausente ou corrompido"() {
        expect:
        parser.extrair('<html><body>Sem script</body></html>').isEmpty()
        parser.extrair('<script id="__NEXT_DATA__">{json-invalido</script>').isEmpty()
        parser.extrair(null).isEmpty()
    }
}
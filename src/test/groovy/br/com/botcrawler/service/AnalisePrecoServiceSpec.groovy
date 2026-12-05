package br.com.botcrawler.service

import br.com.botcrawler.model.Anuncio
import spock.lang.Specification

class AnalisePrecoServiceSpec extends Specification {

    AnalisePrecoService analiseService = new AnalisePrecoService()

    def "deve calcular média, remover itens acima da média e identificar menor e maior valor"() {
        given:
        def anuncios = [
                new Anuncio(titulo: 'iPhone 11 D', valor: 2500.00, endereco: 'Goiânia', url: 'u4'),
                new Anuncio(titulo: 'iPhone 11 B', valor: 1500.00, endereco: 'Goiânia', url: 'u2'),
                new Anuncio(titulo: 'iPhone 11 C', valor: 2000.00, endereco: 'Anápolis', url: 'u3'),
                new Anuncio(titulo: 'iPhone 11 A', valor: 1000.00, endereco: 'Goiânia', url: 'u1')
        ]
        // Média = (2500 + 1500 + 2000 + 1000) / 4 = 1750.00

        when:
        BigDecimal media = analiseService.calcularMedia(anuncios)
        List<Anuncio> filtrados = analiseService.removerAcimaDaMedia(anuncios, media)
        Anuncio menor = analiseService.encontrarMenorValor(filtrados)
        Anuncio maior = analiseService.encontrarMaiorValor(filtrados)

        then:
        media == 1750.00
        filtrados*.valor == [1000.00, 1500.00]
        menor.titulo == 'iPhone 11 A'
        maior.titulo == 'iPhone 11 B'
        // Garante que a lista original não foi reordenada
        anuncios[0].titulo == 'iPhone 11 D'
    }

    def "deve manter anúncios com valor exatamente igual à média e arredondar média com HALF_UP"() {
        given:
        def anuncios = [
                new Anuncio(titulo: 'A', valor: 1000.00, endereco: 'Goiânia', url: 'u1'),
                new Anuncio(titulo: 'B', valor: 1000.00, endereco: 'Goiânia', url: 'u2'),
                new Anuncio(titulo: 'C', valor: 1001.00, endereco: 'Goiânia', url: 'u3')
        ]
        // Média = 3001 / 3 = 1000.333... -> 1000.33

        when:
        BigDecimal media = analiseService.calcularMedia(anuncios)
        List<Anuncio> filtrados = analiseService.removerAcimaDaMedia(anuncios, media)

        then:
        media == 1000.33
        filtrados*.titulo == ['A', 'B']
    }

    def "deve lidar com listas vazias ou nulas sem lançar exceção"() {
        expect:
        analiseService.calcularMedia([]) == 0.00
        analiseService.calcularMedia(null) == 0.00
        analiseService.removerAcimaDaMedia([], 1500.00).isEmpty()
        analiseService.encontrarMenorValor([]) == null
        analiseService.encontrarMaiorValor([]) == null
    }
}
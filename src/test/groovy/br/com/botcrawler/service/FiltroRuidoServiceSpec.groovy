package br.com.botcrawler.service

import br.com.botcrawler.model.Anuncio
import spock.lang.Specification
import spock.lang.Unroll

class FiltroRuidoServiceSpec extends Specification {

    FiltroRuidoService filtroService = new FiltroRuidoService()

    @Unroll
    def "anúncio '#titulo' com valor #valor deve ser aceito: #deveAceitar"() {
        given:
        def lista = [
                new Anuncio(titulo: titulo, valor: valor, endereco: 'Goiânia', url: 'https://go.olx.com.br/1')
        ]

        when:
        List<Anuncio> resultado = filtroService.filtrar(lista, 'iPhone 11')

        then:
        (resultado.size() == 1) == deveAceitar

        where:
        titulo                                     | valor   | deveAceitar
        'iPhone 11 64GB Preto impecável'           | 1500.00 | true
        'IPHONE 11 128gb saúde 89%'                | 1750.00 | true
        'Vendo iPhone 11 Pro Max 256GB'            | 2200.00 | true
        'Capa silicone original iPhone 11'         | 45.00   | false
        'Capinha magsafe para iPhone 11'           | 35.00   | false
        'Película 3D privacidade iPhone 11'        | 20.00   | false
        'Carregador turbo 20W iPhone 11'           | 80.00   | false
        'Caixa vazia iPhone 11 128GB'              | 50.00   | false
        'Compro iPhone 11 pago à vista no pix'     | 1200.00 | false
        'Procuro iPhone 11 até 1300'               | 1300.00 | false
        'iPhone 11 sucata retirada de peças'       | 400.00  | false
        'iPhone 11 com tela quebrada barato'       | 650.00  | false
        'iPhone 11 iCloud bloqueado'               | 500.00  | false
        'Samsung Galaxy S21 128GB'                 | 1400.00 | false
        'iPhone 12 64GB Branco'                    | 2100.00 | false
        'iPhone 11 128GB'                          | 0.00    | false
        'Caixa de iphone 11, preto 64G'            | 50.00   | false
        'Xiaomi Mi 11 Lite 5G e Iphone 6'          | 100.00  | false
        'Troco iPhone 11 em Samsung a15 pra cima e volta de 400'  | 400.00  | false
        'Vendo ou troco iPhone 11'                 | 1200.00 | true
    }

    def "deve retornar lista vazia quando a entrada for nula ou vazia"() {
        expect:
        filtroService.filtrar([], 'iPhone 11').isEmpty()
        filtroService.filtrar(null, 'iPhone 11').isEmpty()
    }

    def "deve lançar exceção quando o produto buscado estiver vazio"() {
        given:
        def lista = [new Anuncio('iPhone 11', 1500.00, 'Goiânia', 'https://go.olx.com.br/1')]

        when:
        filtroService.filtrar(lista, '   ')

        then:
        thrown(IllegalArgumentException)
    }

    def "deve descartar anúncios de outras regiões/DDDs quando regiaoSlug for informado"() {
        given:
        def lista = [
                new Anuncio('iPhone 11 64GB', 1200.00, 'Goiânia', 'https://go.olx.com.br/grande-goiania-e-anapolis/celulares/1'),
                new Anuncio('iPhone 11 64GB', 8.00, 'Luziânia', 'https://df.olx.com.br/distrito-federal-e-regiao/celulares/2'),
                new Anuncio('iPhone 11 64GB', 450.00, 'Quirinópolis', 'https://go.olx.com.br/regiao-de-rio-verde-e-caldas-novas/celulares/3')
        ]

        when:
        List<Anuncio> resultado = filtroService.filtrar(lista, 'iPhone 11', 'grande-goiania-e-anapolis')

        then:
        resultado.size() == 1
        resultado[0].endereco == 'Goiânia'
    }
}
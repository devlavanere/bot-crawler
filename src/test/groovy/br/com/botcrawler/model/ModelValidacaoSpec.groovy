package br.com.botcrawler.model

import spock.lang.Specification
import spock.lang.Unroll

class ModelValidacaoSpec extends Specification {

    def "deve inicializar ParametrosBusca com os valores padrão do desafio"() {
        given:
        def params = new ParametrosBusca()

        expect:
        params.produto == 'iPhone 11'
        params.caminhoRelativo == '/estado-go/grande-goiania-e-anapolis'
        params.totalPaginas == 3
        params.ordenacao == '1'
        params.nomeArquivoCsv == 'olx_iphone_11.csv'
    }

    @Unroll
    def "deve falhar ao validar ParametrosBusca inválido: produto='#produto', estado='#estado', paginas=#paginas"() {
        given:
        def params = new ParametrosBusca(produto: produto, estadoSlug: estado, totalPaginas: paginas)

        when:
        params.validar()

        then:
        thrown(IllegalArgumentException)

        where:
        produto     | estado      | paginas
        ''          | 'estado-go' | 3
        'iPhone 11' | ''          | 3
        'iPhone 11' | 'estado-go' | 0
    }

    @Unroll
    def "deve validar formato de e-mail '#email' como #esperado"() {
        given:
        def destinatario = new Destinatario(id: '1', nome: 'Teste', email: email)

        expect:
        destinatario.isEmailValido() == esperado

        where:
        email                   | esperado
        'usuario@dominio.com'   | true
        'dev.teste@ifpb.edu.br' | true
        'email-sem-arroba.com'  | false
        'usuario@'              | false
        ''                      | false
        null                    | false
    }

    @Unroll
    def "deve validar Anuncio com titulo='#titulo', valor=#valor, url='#url' como #esperado"() {
        given:
        def anuncio = new Anuncio(titulo: titulo, valor: valor, endereco: 'Goiânia', url: url)

        expect:
        anuncio.isValido() == esperado

        where:
        titulo      | valor   | url                    | esperado
        'iPhone 11' | 1500.00 | 'https://olx.com.br/1' | true
        ''          | 1500.00 | 'https://olx.com.br/1' | false
        'iPhone 11' | 0.00    | 'https://olx.com.br/1' | false
        'iPhone 11' | -100.00 | 'https://olx.com.br/1' | false
        'iPhone 11' | 1500.00 | ''                     | false
    }
}
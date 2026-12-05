package br.com.botcrawler.service

import br.com.botcrawler.model.ParametrosBusca
import spock.lang.Specification

class OlxHttpClientServiceSpec extends Specification {

    OlxHttpClientService httpService = new OlxHttpClientService()

    def "deve montar query params corretamente para o desafio padrão na página 2"() {
        given:
        ParametrosBusca params = new ParametrosBusca()

        when:
        Map<String, Object> query = httpService.montarQueryParams(params, 2)

        then:
        query == [q: 'iPhone 11', sp: '1', o: 2]
        params.caminhoRelativo == '/estado-go/grande-goiania-e-anapolis'
    }

    def "deve lançar IllegalArgumentException quando parâmetros forem nulos ou página menor que 1"() {
        given:
        ParametrosBusca params = new ParametrosBusca()

        when:
        httpService.montarQueryParams(null, 1)

        then:
        thrown(IllegalArgumentException)

        when:
        httpService.montarQueryParams(params, 0)

        then:
        thrown(IllegalArgumentException)
    }
}
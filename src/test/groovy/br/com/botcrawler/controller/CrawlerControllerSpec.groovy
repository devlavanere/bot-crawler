package br.com.botcrawler.controller

import br.com.botcrawler.model.Anuncio
import br.com.botcrawler.model.Destinatario
import br.com.botcrawler.model.ParametrosBusca
import br.com.botcrawler.model.RelatorioResultado
import br.com.botcrawler.service.AnalisePrecoService
import br.com.botcrawler.service.CsvExportService
import br.com.botcrawler.service.EmailService
import br.com.botcrawler.service.FiltroRuidoService
import br.com.botcrawler.service.OlxHttpClientService
import br.com.botcrawler.service.parser.AnuncioParserStrategy
import spock.lang.Specification
import spock.lang.TempDir
import java.nio.file.Path

class CrawlerControllerSpec extends Specification {

    @TempDir
    Path tempDir

    OlxHttpClientService httpMock = Mock()
    AnuncioParserStrategy parserPrimarioMock = Mock()
    AnuncioParserStrategy parserFallbackMock = Mock()
    CsvExportService csvMock = Mock()
    EmailService emailMock = Mock()

    CrawlerController controller

    def setup() {
        controller = new CrawlerController(
                httpMock,
                [parserPrimarioMock, parserFallbackMock],
                new FiltroRuidoService(),
                new AnalisePrecoService(),
                csvMock,
                emailMock,
                tempDir.toString(),
                0L
        )
    }

    def "deve coletar 3 páginas, filtrar ruído, calcular média, exportar CSV e não acionar fallback quando primário funcionar"() {
        given:
        ParametrosBusca params = new ParametrosBusca(produto: 'iPhone 11', totalPaginas: 3)
        File arquivoFake = tempDir.resolve('olx_iphone_11.csv').toFile()

        when:
        RelatorioResultado relatorio = controller.executar(params)

        then:
        1 * httpMock.buscarPaginaHtml(params, 1) >> 'html-p1'
        1 * httpMock.buscarPaginaHtml(params, 2) >> 'html-p2'
        1 * httpMock.buscarPaginaHtml(params, 3) >> 'html-p3'

        1 * parserPrimarioMock.extrair('html-p1') >> [
                new Anuncio('iPhone 11 64GB', 1200.00, 'Goiânia', 'https://go.olx.com.br/grande-goiania-e-anapolis/celulares/1'),
                new Anuncio('Capinha silicone iPhone 11', 35.00, 'Goiânia', 'https://go.olx.com.br/grande-goiania-e-anapolis/celulares/2')
        ]
        1 * parserPrimarioMock.extrair('html-p2') >> [
                new Anuncio('iPhone 11 128GB', 1600.00, 'Anápolis', 'https://go.olx.com.br/grande-goiania-e-anapolis/celulares/3')
        ]
        1 * parserPrimarioMock.extrair('html-p3') >> [
                new Anuncio('iPhone 11 256GB', 2000.00, 'Goiânia', 'https://go.olx.com.br/grande-goiania-e-anapolis/celulares/4')
        ]

        0 * parserFallbackMock.extrair(_)

        1 * csvMock.exportar({ List<Anuncio> lista -> lista*.valor == [1200.00, 1600.00] }, "${tempDir}/olx_iphone_11.csv") >> arquivoFake

        relatorio.totalColetadoBruto == 4
        relatorio.totalAposFiltroRuido == 3
        relatorio.mediaPrecos == 1600.00
        relatorio.anunciosAbaixoOuIgualMedia.size() == 2
        relatorio.menorPreco.valor == 1200.00
        relatorio.maiorPreco.valor == 1600.00
        relatorio.arquivoCsv == arquivoFake
    }

    def "deve acionar o parser fallback automaticamente quando o parser primário retornar lista vazia"() {
        given:
        ParametrosBusca params = new ParametrosBusca(produto: 'iPhone 11', totalPaginas: 1)
        File arquivoFake = tempDir.resolve('olx_iphone_11.csv').toFile()

        when:
        RelatorioResultado relatorio = controller.executar(params)

        then:
        1 * httpMock.buscarPaginaHtml(params, 1) >> 'html-sem-next-data'
        1 * parserPrimarioMock.extrair('html-sem-next-data') >> []
        1 * parserFallbackMock.extrair('html-sem-next-data') >> [
                new Anuncio('iPhone 11 128GB Branco', 1500.00, 'Goiânia', 'https://go.olx.com.br/grande-goiania-e-anapolis/celulares/10')
        ]
        1 * csvMock.exportar(_, _) >> arquivoFake

        relatorio.totalColetadoBruto == 1
        relatorio.totalAposFiltroRuido == 1
        relatorio.mediaPrecos == 1500.00
        relatorio.menorPreco.titulo == 'iPhone 11 128GB Branco'
        relatorio.maiorPreco.titulo == 'iPhone 11 128GB Branco'
    }

    def "deve lançar IllegalArgumentException ao executar com parâmetros nulos ou lista de parsers vazia"() {
        when:
        controller.executar(null)

        then:
        thrown(IllegalArgumentException)
        0 * httpMock.buscarPaginaHtml(_, _)

        when:
        new CrawlerController(httpMock, [], new FiltroRuidoService(), new AnalisePrecoService(), csvMock, emailMock)

        then:
        thrown(IllegalArgumentException)
    }

    def "deve delegar envio de relatório e verificação de configuração para o EmailService"() {
        given:
        RelatorioResultado relatorio = new RelatorioResultado(parametros: new ParametrosBusca())
        List<Destinatario> destinatarios = [new Destinatario('1', 'Maria', 'maria@exemplo.com')]

        when:
        boolean configurado = controller.isEmailConfigurado()
        int enviados = controller.enviarRelatorio(relatorio, destinatarios)

        then:
        1 * emailMock.isConfigurado() >> true
        1 * emailMock.enviarRelatorio(relatorio, destinatarios) >> 1
        configurado
        enviados == 1
    }
}
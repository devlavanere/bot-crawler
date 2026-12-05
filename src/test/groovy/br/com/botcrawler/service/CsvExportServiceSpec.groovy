package br.com.botcrawler.service

import br.com.botcrawler.model.Anuncio
import spock.lang.Specification
import spock.lang.TempDir
import java.nio.file.Path

class CsvExportServiceSpec extends Specification {

    @TempDir
    Path tempDir

    CsvExportService csvService = new CsvExportService()

    def "deve gerar CSV com cabeçalho, escape de aspas/vírgulas e remoção de quebras de linha"() {
        given:
        def anuncios = [
                new Anuncio(
                        titulo: 'iPhone 11 "Novo",\n128GB',
                        valor: 1450.5,
                        endereco: 'Goiânia, Setor Oeste',
                        url: 'https://go.olx.com.br/anuncio-123'
                )
        ]
        File destino = tempDir.resolve('subpasta/olx_iphone_11.csv').toFile()

        when:
        File gerado = csvService.exportar(anuncios, destino)
        List<String> linhas = gerado.readLines('UTF-8')

        then:
        gerado.exists()
        linhas.size() == 2
        linhas[0] == 'titulo_anuncio,valor,endereco,url_anuncio'
        linhas[1] == '"iPhone 11 ""Novo"", 128GB",1450.50,"Goiânia, Setor Oeste","https://go.olx.com.br/anuncio-123"'
    }

    def "deve gerar CSV contendo apenas cabeçalho quando a lista estiver vazia"() {
        given:
        String caminho = tempDir.resolve('vazio.csv').toString()

        when:
        File gerado = csvService.exportar([], caminho)
        List<String> linhas = gerado.readLines('UTF-8')

        then:
        gerado.exists()
        linhas == ['titulo_anuncio,valor,endereco,url_anuncio']
    }

    def "deve lançar exceção quando o caminho do arquivo for vazio"() {
        when:
        csvService.exportar([], '  ')

        then:
        thrown(IllegalArgumentException)
    }
}
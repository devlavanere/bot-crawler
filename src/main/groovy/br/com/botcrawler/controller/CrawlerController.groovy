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

class CrawlerController {

    private final OlxHttpClientService httpService
    private final List<AnuncioParserStrategy> parsers
    private final FiltroRuidoService filtroService
    private final AnalisePrecoService analiseService
    private final CsvExportService csvService
    private final EmailService emailService
    private final String diretorioSaida
    private final long pausaEntrePaginasMs

    CrawlerController(
            OlxHttpClientService httpService,
            List<AnuncioParserStrategy> parsers,
            FiltroRuidoService filtroService,
            AnalisePrecoService analiseService,
            CsvExportService csvService,
            EmailService emailService,
            String diretorioSaida = 'output',
            long pausaEntrePaginasMs = 1500L
    ) {
        if (!parsers) {
            throw new IllegalArgumentException('É necessário informar ao menos uma estratégia de parser.')
        }
        this.httpService = httpService
        this.parsers = parsers
        this.filtroService = filtroService
        this.analiseService = analiseService
        this.csvService = csvService
        this.emailService = emailService
        this.diretorioSaida = diretorioSaida
        this.pausaEntrePaginasMs = pausaEntrePaginasMs
    }

    RelatorioResultado executar(ParametrosBusca params) {
        if (params == null) {
            throw new IllegalArgumentException('Os parâmetros de busca não podem ser nulos.')
        }
        params.validar()

        List<Anuncio> coletadosBrutos = coletarPaginas(params)
        List<Anuncio> semRuido = filtroService.filtrar(coletadosBrutos, params)
        BigDecimal media = analiseService.calcularMedia(semRuido)
        List<Anuncio> abaixoOuIgualMedia = analiseService.removerAcimaDaMedia(semRuido, media)

        String caminhoCsv = "${diretorioSaida}/${params.nomeArquivoCsv}"
        File arquivoCsv = csvService.exportar(abaixoOuIgualMedia, caminhoCsv)

        return new RelatorioResultado(
                parametros: params,
                totalColetadoBruto: coletadosBrutos.size(),
                totalAposFiltroRuido: semRuido.size(),
                mediaPrecos: media,
                anunciosAbaixoOuIgualMedia: abaixoOuIgualMedia,
                menorPreco: analiseService.encontrarMenorValor(abaixoOuIgualMedia),
                maiorPreco: analiseService.encontrarMaiorValor(abaixoOuIgualMedia),
                arquivoCsv: arquivoCsv
        )
    }

    int enviarRelatorio(RelatorioResultado relatorio, List<Destinatario> destinatarios) {
        return emailService.enviarRelatorio(relatorio, destinatarios)
    }

    boolean isEmailConfigurado() {
        return emailService.isConfigurado()
    }

    private List<Anuncio> coletarPaginas(ParametrosBusca params) {
        List<Anuncio> acumulados = []

        (1..params.totalPaginas).each { int pagina ->
            String html = httpService.buscarPaginaHtml(params, pagina)
            List<Anuncio> extraidos = extrairComFallback(html)
            acumulados.addAll(extraidos)

            if (pagina < params.totalPaginas && pausaEntrePaginasMs > 0) {
                Thread.sleep(pausaEntrePaginasMs)
            }
        }

        return acumulados
    }

    private List<Anuncio> extrairComFallback(String html) {
        for (AnuncioParserStrategy parser : parsers) {
            List<Anuncio> resultado = parser.extrair(html)
            if (resultado) {
                return resultado
            }
        }
        return []
    }
}
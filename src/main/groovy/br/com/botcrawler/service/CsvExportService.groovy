package br.com.botcrawler.service

import br.com.botcrawler.model.Anuncio
import java.math.RoundingMode
import java.nio.charset.StandardCharsets

class CsvExportService {

    private static final String CABECALHO = 'titulo_anuncio,valor,endereco,url_anuncio'

    File exportar(List<Anuncio> anuncios, String caminhoArquivo) {
        if (!caminhoArquivo?.trim()) {
            throw new IllegalArgumentException('O caminho do arquivo CSV não pode estar vazio.')
        }
        return exportar(anuncios, new File(caminhoArquivo))
    }

    File exportar(List<Anuncio> anuncios, File arquivoDestino) {
        arquivoDestino.parentFile?.mkdirs()

        arquivoDestino.withWriter(StandardCharsets.UTF_8.name()) { writer ->
            writer.writeLine(CABECALHO)
            (anuncios ?: []).each { Anuncio anuncio ->
                writer.writeLine([
                        escaparCsv(anuncio.titulo),
                        formatarValor(anuncio.valor),
                        escaparCsv(anuncio.endereco),
                        escaparCsv(anuncio.url)
                ].join(','))
            }
        }

        return arquivoDestino
    }

    private static String formatarValor(BigDecimal valor) {
        return (valor ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP).toPlainString()
    }

    private static String escaparCsv(String campo) {
        String semQuebraLinha = (campo ?: '').replaceAll(/[\r\n]+/, ' ').trim()
        String aspasEscapadas = semQuebraLinha.replace('"', '""')
        return "\"${aspasEscapadas}\""
    }
}
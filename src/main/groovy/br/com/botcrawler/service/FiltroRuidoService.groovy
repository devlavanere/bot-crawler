package br.com.botcrawler.service

import br.com.botcrawler.model.Anuncio
import br.com.botcrawler.model.ParametrosBusca
import java.util.regex.Pattern

class FiltroRuidoService {

    private static final Pattern TERMOS_RUIDO = Pattern.compile(
            /(?iu)\b(capa|capinha|pel[ií]cula|carregador|cabo|fonte|fone|adaptador|suporte|trip[eé]|caixa\s+(vazia|de|do|para|original)|compro|procuro|quero\s+comprar|troco\s+(por|em)|sucata|pe[cç]as|retirada\s+de\s+pe[cç]as|carca[cç]a|tela\s+quebrada|display|bateria|placa|icloud\s+bloqueado|bloqueado|conserto|manuten[cç][aã]o|assist[eê]ncia)\b/
    )

    // Barrar anúncios que começam com "Troco ..." (mas manter "Vendo ou troco ...")
    private static final Pattern SOMENTE_TROCA = Pattern.compile(/(?iu)^\s*troco\b/)

    List<Anuncio> filtrar(List<Anuncio> anuncios, ParametrosBusca params) {
        if (params == null) {
            throw new IllegalArgumentException('Os parâmetros de busca não podem ser nulos.')
        }
        return filtrar(anuncios, params.produto, params.regiaoSlug)
    }

    List<Anuncio> filtrar(List<Anuncio> anuncios, String produtoBuscado, String regiaoSlug = null) {
        if (!anuncios) {
            return []
        }
        if (!produtoBuscado?.trim()) {
            throw new IllegalArgumentException('O termo do produto buscado não pode estar vazio.')
        }

        Pattern padraoProduto = compilarPadraoProduto(produtoBuscado)
        String slugLimpo = regiaoSlug?.trim()?.toLowerCase()

        return anuncios.findAll { Anuncio anuncio ->
            anuncio != null &&
                    anuncio.isValido() &&
                    contemProdutoExato(anuncio.titulo, padraoProduto) &&
                    !possuiRuido(anuncio.titulo) &&
                    pertenceRegiao(anuncio.url, slugLimpo)
        }
    }

    private static Pattern compilarPadraoProduto(String produtoBuscado) {
        // Exige as palavras do produto em sequência (ex: "iPhone 11" ou "iPhone-11"), evitando "Mi 11 ... iPhone 6"
        String regexSequencia = produtoBuscado.trim()
                .split(/\s+/)
                .collect { Pattern.quote(it) }
                .join(/[\s\-]+/)
        return Pattern.compile("(?iu)\\b${regexSequencia}\\b")
    }

    private static boolean contemProdutoExato(String titulo, Pattern padraoProduto) {
        return padraoProduto.matcher(titulo).find()
    }

    private static boolean possuiRuido(String titulo) {
        return TERMOS_RUIDO.matcher(titulo).find() || SOMENTE_TROCA.matcher(titulo).find()
    }

    private static boolean pertenceRegiao(String url, String regiaoSlug) {
        if (!regiaoSlug) {
            return true
        }
        return url.toLowerCase().contains("/${regiaoSlug}/")
    }
}
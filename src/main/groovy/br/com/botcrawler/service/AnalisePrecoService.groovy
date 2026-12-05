package br.com.botcrawler.service

import br.com.botcrawler.model.Anuncio
import java.math.RoundingMode

class AnalisePrecoService {

    BigDecimal calcularMedia(List<Anuncio> anuncios) {
        if (!anuncios) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        BigDecimal soma = anuncios.inject(BigDecimal.ZERO) { BigDecimal acc, Anuncio item ->
            acc + (item?.valor ?: BigDecimal.ZERO)
        }
        return soma.divide(BigDecimal.valueOf(anuncios.size()), 2, RoundingMode.HALF_UP)
    }

    List<Anuncio> removerAcimaDaMedia(List<Anuncio> anuncios, BigDecimal media) {
        if (!anuncios || media == null) {
            return []
        }

        return anuncios
                .findAll { Anuncio item -> item?.valor != null && item.valor <= media }
                .sort(false) { Anuncio a, Anuncio b ->
                    a.valor <=> b.valor ?: a.titulo <=> b.titulo
                }
    }

    Anuncio encontrarMenorValor(List<Anuncio> anuncios) {
        if (!anuncios) {
            return null
        }
        return anuncios.min { Anuncio item -> item.valor }
    }

    Anuncio encontrarMaiorValor(List<Anuncio> anuncios) {
        if (!anuncios) {
            return null
        }
        return anuncios.max { Anuncio item -> item.valor }
    }
}
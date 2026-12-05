package br.com.botcrawler.model

import groovy.transform.Canonical

@Canonical
class Anuncio {
    String titulo
    BigDecimal valor
    String endereco
    String url

    boolean isValido() {
        return titulo?.trim() &&
                url?.trim() &&
                valor != null &&
                valor > BigDecimal.ZERO
    }
}
package br.com.botcrawler.model

import groovy.transform.Canonical

@Canonical
class RelatorioResultado {
    ParametrosBusca parametros
    int totalColetadoBruto
    int totalAposFiltroRuido
    BigDecimal mediaPrecos = BigDecimal.ZERO
    List<Anuncio> anunciosAbaixoOuIgualMedia = []
    Anuncio menorPreco
    Anuncio maiorPreco
    File arquivoCsv

    boolean possuiResultados() {
        return anunciosAbaixoOuIgualMedia != null && !anunciosAbaixoOuIgualMedia.isEmpty()
    }
}
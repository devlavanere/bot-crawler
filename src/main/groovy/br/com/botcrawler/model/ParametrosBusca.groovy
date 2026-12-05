package br.com.botcrawler.model

import groovy.transform.Canonical

@Canonical
class ParametrosBusca {
    String produto = 'iPhone 11'
    String estadoSlug = 'estado-go'
    String regiaoSlug = 'grande-goiania-e-anapolis'
    int totalPaginas = 3
    String ordenacao = '1' // sp=1 ordena por menor preço na OLX

    String getCaminhoRelativo() {
        return regiaoSlug?.trim()
                ? "/${estadoSlug.trim()}/${regiaoSlug.trim()}"
                : "/${estadoSlug.trim()}"
    }

    String getNomeArquivoCsv() {
        String slugProduto = produto.trim()
                .toLowerCase()
                .replaceAll(/[^a-z0-9]+/, '_')
                .replaceAll(/^_|_$/, '')
        return "olx_${slugProduto}.csv"
    }

    void validar() {
        if (!produto?.trim()) {
            throw new IllegalArgumentException('O nome do produto não pode estar vazio.')
        }
        if (!estadoSlug?.trim()) {
            throw new IllegalArgumentException('O slug do estado não pode estar vazio.')
        }
        if (totalPaginas < 1) {
            throw new IllegalArgumentException('O total de páginas deve ser maior ou igual a 1.')
        }
    }
}
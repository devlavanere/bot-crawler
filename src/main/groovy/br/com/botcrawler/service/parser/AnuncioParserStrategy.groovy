package br.com.botcrawler.service.parser

import br.com.botcrawler.model.Anuncio

interface AnuncioParserStrategy {
    List<Anuncio> extrair(String html)
}
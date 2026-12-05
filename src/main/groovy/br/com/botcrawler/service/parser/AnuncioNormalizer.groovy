package br.com.botcrawler.service.parser

class AnuncioNormalizer {

    static BigDecimal normalizarPreco(String precoTexto) {
        if (!precoTexto?.trim()) {
            return null
        }

        // Mantém apenas dígitos e vírgula decimal; ignora "R$", espaços e pontos de milhar
        String limpo = precoTexto.replaceAll(/[^\d,]/, '').replace(',', '.')
        if (!limpo || limpo == '.') {
            return null
        }

        try {
            return new BigDecimal(limpo)
        } catch (NumberFormatException ignored) {
            return null
        }
    }

    static String normalizarUrl(String url) {
        if (!url?.trim()) {
            return ''
        }
        String limpa = url.trim()
        if (limpa.startsWith('http://') || limpa.startsWith('https://')) {
            return limpa
        }
        return limpa.startsWith('/') ? "https://www.olx.com.br${limpa}" : "https://www.olx.com.br/${limpa}"
    }
}
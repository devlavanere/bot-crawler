// src/main/groovy/br/com/botcrawler/view/ConsoleView.groovy
package br.com.botcrawler.view

import br.com.botcrawler.model.Anuncio
import br.com.botcrawler.model.Destinatario
import br.com.botcrawler.model.ParametrosBusca
import br.com.botcrawler.model.RelatorioResultado
import br.com.botcrawler.service.EmailService

class ConsoleView {

    private final Scanner scanner
    private final PrintStream out

    ConsoleView(Scanner scanner = new Scanner(System.in), PrintStream out = System.out) {
        this.scanner = scanner
        this.out = out
    }

    void exibirCabecalho() {
        out.println '============================================================'
        out.println '                  BOT CRAWLER OLX (K1-T11)                  '
        out.println '============================================================'
    }

    String exibirMenuPrincipal(ParametrosBusca params, boolean smtpConfigurado) {
        out.println ''
        out.println '--- Configuração Atual da Busca ---'
        out.println "Produto  : ${params.produto}"
        out.println "Região   : ${params.caminhoRelativo}"
        out.println "Páginas  : ${params.totalPaginas} | Ordenação: menor preço (sp=${params.ordenacao})"
        out.println "SMTP     : ${smtpConfigurado ? 'Configurado' : 'Não configurado (defina SMTP_USER e SMTP_APP_PASSWORD)'}"
        out.println '-----------------------------------'
        out.println '1 - Executar crawler na OLX'
        out.println '2 - Alterar parâmetros da busca'
        out.println '3 - Gerenciar e-mails interessados (CRUD)'
        out.println '4 - Enviar último relatório por e-mail'
        out.println '0 - Sair'
        return lerLinha('Escolha uma opção: ')
    }

    ParametrosBusca lerParametrosBusca(ParametrosBusca atuais) {
        out.println ''
        out.println '--- Parametrização da Busca (pressione Enter para manter o atual) ---'

        String produto = lerComPadrao("Produto [${atuais.produto}]: ", atuais.produto)
        String estadoSlug = lerComPadrao("Estado slug (ex: estado-go, estado-pb) [${atuais.estadoSlug}]: ", atuais.estadoSlug)
        String regiaoSlug = lerComPadrao("Região/DDD slug (vazio para estado todo) [${atuais.regiaoSlug}]: ", atuais.regiaoSlug)
        String paginasTexto = lerComPadrao("Quantidade de páginas [${atuais.totalPaginas}]: ", atuais.totalPaginas.toString())

        int totalPaginas
        try {
            totalPaginas = Integer.parseInt(paginasTexto)
        } catch (NumberFormatException ignored) {
            throw new IllegalArgumentException("Quantidade de páginas inválida: '${paginasTexto}'. Informe um número inteiro.")
        }

        ParametrosBusca novos = new ParametrosBusca(
                produto: produto,
                estadoSlug: estadoSlug,
                regiaoSlug: regiaoSlug,
                totalPaginas: totalPaginas,
                ordenacao: atuais.ordenacao
        )
        novos.validar()
        return novos
    }

    void exibirRelatorio(RelatorioResultado relatorio) {
        out.println ''
        out.println '==================== RELATÓRIO DA COLETA ===================='
        out.println "Produto pesquisado            : ${relatorio.parametros.produto}"
        out.println "Região                        : ${relatorio.parametros.caminhoRelativo}"
        out.println "Total coletado (bruto)        : ${relatorio.totalColetadoBruto}"
        out.println "Total após filtro de ruído    : ${relatorio.totalAposFiltroRuido}"
        out.println "Valor médio calculado         : ${EmailService.formatarMoeda(relatorio.mediaPrecos)}"
        out.println "Restantes (<= média)          : ${relatorio.anunciosAbaixoOuIgualMedia.size()}"
        out.println "Arquivo CSV gerado            : ${relatorio.arquivoCsv?.absolutePath ?: 'Não gerado'}"

        if (relatorio.possuiResultados()) {
            out.println ''
            out.println '>>> PRODUTO DE MENOR VALOR (NO CONJUNTO FINAL):'
            exibirAnuncio(relatorio.menorPreco)

            out.println ''
            out.println '>>> PRODUTO DE MAIOR VALOR (NO CONJUNTO FINAL):'
            exibirAnuncio(relatorio.maiorPreco)
        } else {
            out.println ''
            out.println 'Nenhum anúncio válido permaneceu após a filtragem.'
        }
        out.println '============================================================='
    }

    String exibirMenuDestinatarios() {
        out.println ''
        out.println '--- CRUD de E-mails Interessados ---'
        out.println '1 - Listar destinatários'
        out.println '2 - Cadastrar destinatário'
        out.println '3 - Atualizar destinatário'
        out.println '4 - Remover destinatário'
        out.println '0 - Voltar ao menu principal'
        return lerLinha('Escolha uma opção: ')
    }

    void exibirDestinatarios(List<Destinatario> destinatarios) {
        out.println ''
        if (!destinatarios) {
            out.println 'Nenhum destinatário cadastrado.'
            return
        }

        out.println String.format('%-10s | %-25s | %s', 'ID', 'NOME', 'E-MAIL')
        out.println '-' * 70
        destinatarios.each { Destinatario d ->
            out.println String.format('%-10s | %-25s | %s', d.id, d.nome, d.email)
        }
    }

    String lerLinha(String prompt) {
        out.print prompt
        return scanner.hasNextLine() ? scanner.nextLine().trim() : '0'
    }

    boolean confirmar(String pergunta) {
        String resposta = lerLinha("${pergunta} (s/N): ")
        return resposta.equalsIgnoreCase('s') || resposta.equalsIgnoreCase('sim')
    }

    void exibirMensagem(String mensagem) {
        out.println "[INFO] ${mensagem}"
    }

    void exibirErro(String mensagem) {
        out.println "[ERRO] ${mensagem}"
    }

    private String lerComPadrao(String prompt, String valorPadrao) {
        String entrada = lerLinha(prompt)
        return entrada ? entrada : valorPadrao
    }

    private void exibirAnuncio(Anuncio anuncio) {
        if (anuncio == null) return
        out.println "  Título  : ${anuncio.titulo}"
        out.println "  Valor   : ${EmailService.formatarMoeda(anuncio.valor)}"
        out.println "  Endereço: ${anuncio.endereco}"
        out.println "  URL     : ${anuncio.url}"
    }
}
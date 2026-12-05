/*
 * Projeto : bot-crawler (Desafio K1-T11 - Web Crawler OLX)
 * Autor   : Michel Lavanere Sampaio
 * Stack   : Groovy 3.0.21 | Java 17 | Gradle 8.5 | HTTPBuilder-NG | Jsoup | Spock
 */
package br.com.botcrawler

import br.com.botcrawler.controller.CrawlerController
import br.com.botcrawler.controller.DestinatarioController
import br.com.botcrawler.model.Destinatario
import br.com.botcrawler.model.ParametrosBusca
import br.com.botcrawler.model.RelatorioResultado
import br.com.botcrawler.repository.CsvDestinatarioRepository
import br.com.botcrawler.repository.DestinatarioRepository
import br.com.botcrawler.service.AnalisePrecoService
import br.com.botcrawler.service.CsvExportService
import br.com.botcrawler.service.EmailService
import br.com.botcrawler.service.FiltroRuidoService
import br.com.botcrawler.service.OlxHttpClientService
import br.com.botcrawler.service.parser.AnuncioParserStrategy
import br.com.botcrawler.service.parser.HtmlCardFallbackParser
import br.com.botcrawler.service.parser.NextDataJsonParser
import br.com.botcrawler.view.ConsoleView

class Main {

    static void main(String[] args) {
        // Composition Root (injeção de dependências)
        DestinatarioRepository destinatarioRepository = new CsvDestinatarioRepository()
        DestinatarioController destinatarioController = new DestinatarioController(destinatarioRepository)

        List<AnuncioParserStrategy> parsers = [
                new NextDataJsonParser(),
                new HtmlCardFallbackParser()
        ]

        CrawlerController crawlerController = new CrawlerController(
                new OlxHttpClientService(),
                parsers,
                new FiltroRuidoService(),
                new AnalisePrecoService(),
                new CsvExportService(),
                new EmailService()
        )

        ConsoleView view = new ConsoleView()
        executarAplicacao(view, crawlerController, destinatarioController)
    }

    private static void executarAplicacao(
            ConsoleView view,
            CrawlerController crawlerController,
            DestinatarioController destinatarioController
    ) {
        ParametrosBusca parametros = new ParametrosBusca()
        RelatorioResultado ultimoRelatorio = null
        boolean executando = true

        view.exibirCabecalho()

        while (executando) {
            String opcao = view.exibirMenuPrincipal(parametros, crawlerController.isEmailConfigurado())

            switch (opcao) {
                case '1':
                    ultimoRelatorio = executarCrawler(view, crawlerController, destinatarioController, parametros)
                    break
                case '2':
                    parametros = alterarParametros(view, parametros)
                    break
                case '3':
                    gerenciarDestinatarios(view, destinatarioController)
                    break
                case '4':
                    dispararEnvioEmail(view, crawlerController, destinatarioController, ultimoRelatorio)
                    break
                case '0':
                    view.exibirMensagem('Encerrando o Bot Crawler. Até logo!')
                    executando = false
                    break
                default:
                    view.exibirErro("Opção inválida: '${opcao}'.")
            }
        }
    }

    private static RelatorioResultado executarCrawler(
            ConsoleView view,
            CrawlerController crawlerController,
            DestinatarioController destinatarioController,
            ParametrosBusca parametros
    ) {
        try {
            view.exibirMensagem("Coletando ${parametros.totalPaginas} página(s) para '${parametros.produto}' na OLX...")
            RelatorioResultado relatorio = crawlerController.executar(parametros)
            view.exibirRelatorio(relatorio)

            List<Destinatario> destinatarios = destinatarioController.listarTodos()
            if (destinatarios && crawlerController.isEmailConfigurado()) {
                if (view.confirmar("Deseja enviar o relatório agora para ${destinatarios.size()} destinatário(s)?")) {
                    int enviados = crawlerController.enviarRelatorio(relatorio, destinatarios)
                    view.exibirMensagem("Relatório enviado com sucesso para ${enviados} destinatário(s).")
                }
            }
            return relatorio
        } catch (Exception e) {
            view.exibirErro("Falha ao executar o crawler: ${e.message}")
            return null
        }
    }

    private static ParametrosBusca alterarParametros(ConsoleView view, ParametrosBusca atuais) {
        try {
            ParametrosBusca atualizados = view.lerParametrosBusca(atuais)
            view.exibirMensagem('Parâmetros de busca atualizados com sucesso.')
            return atualizados
        } catch (IllegalArgumentException e) {
            view.exibirErro(e.message)
            return atuais
        }
    }

    private static void gerenciarDestinatarios(ConsoleView view, DestinatarioController controller) {
        boolean noSubmenu = true

        while (noSubmenu) {
            String opcao = view.exibirMenuDestinatarios()

            try {
                switch (opcao) {
                    case '1':
                        view.exibirDestinatarios(controller.listarTodos())
                        break
                    case '2':
                        String nome = view.lerLinha('Nome: ')
                        String email = view.lerLinha('E-mail: ')
                        Destinatario salvo = controller.cadastrar(nome, email)
                        view.exibirMensagem("Destinatário cadastrado com ID '${salvo.id}'.")
                        break
                    case '3':
                        view.exibirDestinatarios(controller.listarTodos())
                        String id = view.lerLinha('ID do destinatário a atualizar: ')
                        String novoNome = view.lerLinha('Novo nome: ')
                        String novoEmail = view.lerLinha('Novo e-mail: ')
                        Destinatario atualizado = controller.atualizar(id, novoNome, novoEmail)
                        view.exibirMensagem("Destinatário '${atualizado.id}' atualizado com sucesso.")
                        break
                    case '4':
                        view.exibirDestinatarios(controller.listarTodos())
                        String idRemover = view.lerLinha('ID do destinatário a remover: ')
                        if (controller.remover(idRemover)) {
                            view.exibirMensagem("Destinatário '${idRemover}' removido.")
                        } else {
                            view.exibirErro("Nenhum destinatário encontrado com o ID '${idRemover}'.")
                        }
                        break
                    case '0':
                        noSubmenu = false
                        break
                    default:
                        view.exibirErro("Opção inválida: '${opcao}'.")
                }
            } catch (IllegalArgumentException | NoSuchElementException e) {
                view.exibirErro(e.message)
            }
        }
    }

    private static void dispararEnvioEmail(
            ConsoleView view,
            CrawlerController crawlerController,
            DestinatarioController destinatarioController,
            RelatorioResultado ultimoRelatorio
    ) {
        if (ultimoRelatorio == null) {
            view.exibirErro('Execute o crawler (opção 1) antes de enviar o relatório por e-mail.')
            return
        }

        List<Destinatario> destinatarios = destinatarioController.listarTodos()
        if (!destinatarios) {
            view.exibirErro('Nenhum destinatário cadastrado. Cadastre e-mails na opção 3 primeiro.')
            return
        }

        try {
            int enviados = crawlerController.enviarRelatorio(ultimoRelatorio, destinatarios)
            view.exibirMensagem("Relatório enviado com sucesso para ${enviados} destinatário(s).")
        } catch (Exception e) {
            view.exibirErro("Falha ao enviar e-mails: ${e.message}")
        }
    }
}
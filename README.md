<p align="center">
  <img src="assets/banner-crawler.jpeg" alt="Bot Crawler OLX Banner" width="100%" />
</p>

# Bot Crawler OLX (`bot-crawler`)

<p align="center">
  <img src="https://img.shields.io/badge/Groovy-3.0.21-4298B8?style=for-the-badge&logo=apachegroovy&logoColor=white" alt="Groovy 3.0.21" />
  <img src="https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 17" />
  <img src="https://img.shields.io/badge/Gradle-8.5-02303A?style=for-the-badge&logo=gradle&logoColor=white" alt="Gradle 8.5" />
  <img src="https://img.shields.io/badge/Spock-2.3-7A3E9D?style=for-the-badge" alt="Spock 2.3" />
</p>

Web crawler desenvolvido em **Groovy** para coletar anúncios da **OLX**, remover ruídos via expressões regulares, filtrar por região/DDD, calcular a média de preços, exportar os anúncios abaixo ou iguais à média em **CSV** e enviar o relatório consolidado por **e-mail (SMTP)** com o arquivo em anexo.

---

## Funcionalidades

* **Coleta parametrizável na OLX:** busca configurável por produto, estado, região/DDD e quantidade de páginas (padrão do desafio: `iPhone 11`, `/estado-go/grande-goiania-e-anapolis`, 3 páginas ordenadas por menor preço `sp=1`).
* **Extração resiliente (Padrão Strategy):** tenta extrair os dados diretamente do JSON `__NEXT_DATA__` (`NextDataJsonParser`) e aciona automaticamente o fallback via seletores DOM com Jsoup (`HtmlCardFallbackParser`) caso o JSON não esteja disponível.
* **Filtro de ruído e região (Regex):** descarta acessórios (`capa`, `película`, `carregador`, `caixa de/vazia`), aparelhos quebrados/bloqueados/sucata, anúncios de compra/procura/somente troca, títulos que não contêm o produto em sequência e anúncios vazados de outros DDDs.
* **Análise de preços com precisão decimal (`BigDecimal`):** calcula a média dos anúncios válidos, mantém apenas os valores menores ou iguais à média ordenados por preço e destaca o **menor** e o **maior** valor do conjunto final.
* **Exportação CSV (UTF-8):** gera `output/olx_<produto>.csv` com as colunas `titulo_anuncio,valor,endereco,url_anuncio` e escape seguro de vírgulas, aspas e quebras de linha.
* **CRUD de e-mails interessados:** cadastro, listagem, atualização e remoção de destinatários persistidos em `data/destinatarios.csv` (desacoplado via interface `DestinatarioRepository`).
* **Envio de relatório via SMTP:** envia resumo dos indicadores + CSV anexado usando `javax.mail` e variáveis de ambiente.
* **Contorno opcional de Cloudflare (`HTTP 403`):** suporte nativo a `OLX_COOKIE` ou proxy local com **FlareSolverr** (via Docker) mantendo 100% das chamadas sobre **HTTPBuilder-NG**.

---

## Arquitetura do Projeto

Estruturado em **MVC + Repository + Service/Strategy** seguindo princípios **SOLID** (SRP, OCP e DIP):

```text
bot-crawler/
├── assets/
│   └── banner-crawler.jpg
├── data/
│   └── destinatarios.example.csv
├── output/
│   └── .gitkeep
├── .env.example
├── .gitignore
├── .sdkmanrc
├── build.gradle
├── settings.gradle
└── src/
    ├── main/groovy/br/com/botcrawler/
    │   ├── Main.groovy
    │   ├── model/
    │   │   ├── Anuncio.groovy
    │   │   ├── Destinatario.groovy
    │   │   ├── ParametrosBusca.groovy
    │   │   └── RelatorioResultado.groovy
    │   ├── view/
    │   │   └── ConsoleView.groovy
    │   ├── controller/
    │   │   ├── CrawlerController.groovy
    │   │   └── DestinatarioController.groovy
    │   ├── repository/
    │   │   ├── DestinatarioRepository.groovy
    │   │   └── CsvDestinatarioRepository.groovy
    │   └── service/
    │       ├── AnalisePrecoService.groovy
    │       ├── CsvExportService.groovy
    │       ├── EmailService.groovy
    │       ├── FiltroRuidoService.groovy
    │       ├── OlxHttpClientService.groovy
    │       └── parser/
    │           ├── AnuncioNormalizer.groovy
    │           ├── AnuncioParserStrategy.groovy
    │           ├── HtmlCardFallbackParser.groovy
    │           └── NextDataJsonParser.groovy
    └── test/
        ├── groovy/br/com/botcrawler/
        │   ├── controller/
        │   │   ├── CrawlerControllerSpec.groovy
        │   │   └── DestinatarioControllerSpec.groovy
        │   ├── model/
        │   │   └── ModelValidacaoSpec.groovy
        │   ├── repository/
        │   │   └── CsvDestinatarioRepositorySpec.groovy
        │   └── service/
        │       ├── AnalisePrecoServiceSpec.groovy
        │       ├── CsvExportServiceSpec.groovy
        │       ├── EmailServiceSpec.groovy
        │       ├── FiltroRuidoServiceSpec.groovy
        │       ├── OlxHttpClientServiceSpec.groovy
        │       └── parser/
        │           ├── HtmlCardFallbackParserSpec.groovy
        │           └── NextDataJsonParserSpec.groovy
        └── resources/fixtures/
            └── olx_pagina_mock.html
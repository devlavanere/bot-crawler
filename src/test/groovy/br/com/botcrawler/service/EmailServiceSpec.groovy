package br.com.botcrawler.service

import br.com.botcrawler.model.Anuncio
import br.com.botcrawler.model.Destinatario
import br.com.botcrawler.model.ParametrosBusca
import br.com.botcrawler.model.RelatorioResultado
import spock.lang.Specification
import spock.lang.TempDir

import javax.mail.Message
import javax.mail.Session
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart
import java.nio.file.Path

class EmailServiceSpec extends Specification {

    @TempDir
    Path tempDir

    private EmailService.SmtpConfig configValida() {
        return new EmailService.SmtpConfig(
                host: 'smtp.teste.local',
                port: '587',
                user: 'bot@teste.local',
                password: 'senha-app-teste',
                from: 'bot@teste.local'
        )
    }

    private RelatorioResultado criarRelatorio(File csv = null) {
        Anuncio menor = new Anuncio('iPhone 11 64GB', 1200.00, 'Goiânia', 'https://go.olx.com.br/1')
        Anuncio maior = new Anuncio('iPhone 11 128GB', 1600.00, 'Anápolis', 'https://go.olx.com.br/2')
        return new RelatorioResultado(
                parametros: new ParametrosBusca(),
                totalColetadoBruto: 10,
                totalAposFiltroRuido: 6,
                mediaPrecos: 1650.50,
                anunciosAbaixoOuIgualMedia: [menor, maior],
                menorPreco: menor,
                maiorPreco: maior,
                arquivoCsv: csv
        )
    }

    def "deve carregar SmtpConfig a partir de mapa de variáveis de ambiente com defaults"() {
        when:
        def cfg = EmailService.SmtpConfig.fromEnv([
                SMTP_USER        : 'usuario@gmail.com',
                SMTP_APP_PASSWORD: 'segredo-123'
        ])

        then:
        cfg.isConfigurado()
        cfg.host == 'smtp.gmail.com'
        cfg.port == '587'
        cfg.from == 'usuario@gmail.com'
    }

    def "deve montar corpo do relatório com média, menor preço, maior preço e menção ao CSV"() {
        given:
        File csv = tempDir.resolve('olx_iphone_11.csv').toFile()
        csv.text = 'titulo_anuncio,valor,endereco,url_anuncio\n'
        EmailService service = new EmailService(configValida())
        Destinatario dest = new Destinatario(id: '1', nome: 'Maria', email: 'maria@exemplo.com')

        when:
        String corpo = service.montarCorpoRelatorio(dest, criarRelatorio(csv))

        then:
        corpo.contains('Olá, Maria!')
        corpo.contains('Produto pesquisado: iPhone 11')
        corpo.contains('Valor médio calculado: R$ 1.650,50')
        corpo.contains('iPhone 11 64GB')
        corpo.contains('R$ 1.200,00')
        corpo.contains('iPhone 11 128GB')
        corpo.contains('R$ 1.600,00')
        corpo.contains('olx_iphone_11.csv')
    }

    def "deve construir MimeMessage com texto e anexo CSV quando o arquivo existir"() {
        given:
        File csv = tempDir.resolve('olx_iphone_11.csv').toFile()
        csv.text = 'titulo_anuncio,valor,endereco,url_anuncio\n"iPhone 11",1200.00,"Goiânia","u1"\n'

        EmailService service = new EmailService(configValida())
        Session session = Session.getInstance(new Properties())
        Destinatario dest = new Destinatario(id: '1', nome: 'João', email: 'joao@exemplo.com')

        when:
        MimeMessage msg = service.construirMensagem(session, dest, criarRelatorio(csv))
        MimeMultipart multipart = msg.getContent() as MimeMultipart

        then:
        msg.subject == '[Bot Crawler OLX] Relatório de preços - iPhone 11'
        msg.getRecipients(Message.RecipientType.TO)[0].toString() == 'joao@exemplo.com'
        multipart.count == 2
        multipart.getBodyPart(1).fileName == 'olx_iphone_11.csv'
    }

    def "deve construir MimeMessage apenas com corpo de texto quando não houver arquivo CSV"() {
        given:
        EmailService service = new EmailService(configValida())
        Session session = Session.getInstance(new Properties())
        Destinatario dest = new Destinatario(id: '1', nome: 'João', email: 'joao@exemplo.com')

        when:
        MimeMessage msg = service.construirMensagem(session, dest, criarRelatorio(null))
        MimeMultipart multipart = msg.getContent() as MimeMultipart

        then:
        multipart.count == 1
    }

    def "deve enviar relatório para todos os destinatários válidos usando Spy sem conectar ao SMTP"() {
        given:
        EmailService serviceSpy = Spy(EmailService, constructorArgs: [configValida()])
        List<Destinatario> destinatarios = [
                new Destinatario(id: '1', nome: 'Ana', email: 'ana@exemplo.com'),
                new Destinatario(id: '2', nome: 'Bruno', email: 'bruno@exemplo.com')
        ]

        when:
        int totalEnviados = serviceSpy.enviarRelatorio(criarRelatorio(), destinatarios)

        then:
        2 * serviceSpy.despachar(_ as MimeMessage) >> { /* no-op */ }
        totalEnviados == 2
    }

    def "deve retornar 0 quando a lista de destinatários estiver vazia e falhar se SMTP não configurado"() {
        given:
        EmailService semConfig = new EmailService(new EmailService.SmtpConfig())
        Destinatario dest = new Destinatario(id: '1', nome: 'Ana', email: 'ana@exemplo.com')

        expect:
        semConfig.enviarRelatorio(criarRelatorio(), []) == 0

        when:
        semConfig.enviarRelatorio(criarRelatorio(), [dest])

        then:
        thrown(IllegalStateException)
    }
}
package br.com.botcrawler.service

import br.com.botcrawler.model.Anuncio
import br.com.botcrawler.model.Destinatario
import br.com.botcrawler.model.RelatorioResultado
import groovy.transform.Canonical

import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

class EmailService {

    @Canonical
    static class SmtpConfig {
        String host
        String port
        String user
        String password
        String from

        static SmtpConfig fromEnv(Map<String, String> env = System.getenv()) {
            String usuario = env['SMTP_USER']?.trim()
            return new SmtpConfig(
                    host: env['SMTP_HOST']?.trim() ?: 'smtp.gmail.com',
                    port: env['SMTP_PORT']?.trim() ?: '587',
                    user: usuario,
                    password: env['SMTP_APP_PASSWORD']?.trim(),
                    from: env['SMTP_FROM']?.trim() ?: usuario
            )
        }

        boolean isConfigurado() {
            return host?.trim() && port?.trim() && user?.trim() && password?.trim() && from?.trim()
        }
    }

    private final SmtpConfig config

    EmailService(SmtpConfig config = SmtpConfig.fromEnv()) {
        this.config = config
    }

    boolean isConfigurado() {
        return config != null && config.isConfigurado()
    }

    int enviarRelatorio(RelatorioResultado relatorio, List<Destinatario> destinatarios) {
        if (relatorio == null) {
            throw new IllegalArgumentException('O relatório não pode ser nulo.')
        }
        if (!destinatarios) {
            return 0
        }
        validarConfiguracao()

        Session session = criarSessaoSmtp()
        int enviados = 0

        destinatarios.each { Destinatario destinatario ->
            destinatario.validar()
            MimeMessage mensagem = construirMensagem(session, destinatario, relatorio)
            despachar(mensagem)
            enviados++
        }

        return enviados
    }

    MimeMessage construirMensagem(Session session, Destinatario destinatario, RelatorioResultado relatorio) {
        String produto = relatorio.parametros?.produto ?: 'Produto'
        String assunto = "[Bot Crawler OLX] Relatório de preços - ${produto}"

        MimeMessage mensagem = new MimeMessage(session)
        mensagem.setFrom(new InternetAddress(config.from))
        mensagem.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario.email, false))
        mensagem.setSubject(assunto, 'UTF-8')

        MimeMultipart multipart = new MimeMultipart()

        MimeBodyPart parteTexto = new MimeBodyPart()
        parteTexto.setText(montarCorpoRelatorio(destinatario, relatorio), 'UTF-8')
        multipart.addBodyPart(parteTexto)

        if (relatorio.arquivoCsv?.exists() && relatorio.arquivoCsv.isFile()) {
            MimeBodyPart parteAnexo = new MimeBodyPart()
            parteAnexo.attachFile(relatorio.arquivoCsv)
            parteAnexo.setFileName(relatorio.arquivoCsv.name)
            multipart.addBodyPart(parteAnexo)
        }

        mensagem.setContent(multipart)
        return mensagem
    }

    String montarCorpoRelatorio(Destinatario destinatario, RelatorioResultado relatorio) {
        String produto = relatorio.parametros?.produto ?: 'Não informado'
        String regiao = relatorio.parametros?.caminhoRelativo ?: 'Não informada'
        int paginas = relatorio.parametros?.totalPaginas ?: 0

        StringBuilder sb = new StringBuilder()
        sb.append("Olá, ${destinatario?.nome ?: 'usuário'}!\n\n")
        sb.append("Segue o relatório da coleta automatizada na OLX:\n\n")
        sb.append("Produto pesquisado: ${produto}\n")
        sb.append("Região (OLX): ${regiao}\n")
        sb.append("Páginas analisadas: ${paginas}\n")
        sb.append("Total coletado (bruto): ${relatorio.totalColetadoBruto}\n")
        sb.append("Total após filtro de ruído: ${relatorio.totalAposFiltroRuido}\n")
        sb.append("Valor médio calculado: ${formatarMoeda(relatorio.mediaPrecos)}\n")
        sb.append("Anúncios abaixo ou iguais à média: ${relatorio.anunciosAbaixoOuIgualMedia?.size() ?: 0}\n\n")

        if (relatorio.possuiResultados()) {
            sb.append("--- MENOR VALOR NO CONJUNTO FINAL ---\n")
            sb.append(formatarAnuncio(relatorio.menorPreco)).append('\n')
            sb.append("--- MAIOR VALOR NO CONJUNTO FINAL ---\n")
            sb.append(formatarAnuncio(relatorio.maiorPreco)).append('\n')
        } else {
            sb.append("Nenhum anúncio válido permaneceu após a filtragem.\n\n")
        }

        if (relatorio.arquivoCsv?.exists()) {
            sb.append("O arquivo CSV completo (${relatorio.arquivoCsv.name}) segue em anexo.\n")
        }

        return sb.toString()
    }

    protected Session criarSessaoSmtp() {
        Properties props = new Properties()
        props.put('mail.smtp.auth', 'true')
        props.put('mail.smtp.starttls.enable', 'true')
        props.put('mail.smtp.host', config.host)
        props.put('mail.smtp.port', config.port)
        props.put('mail.smtp.ssl.trust', config.host)

        return Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(config.user, config.password)
            }
        })
    }

    protected void despachar(MimeMessage mensagem) {
        Transport.send(mensagem)
    }

    private void validarConfiguracao() {
        if (!isConfigurado()) {
            throw new IllegalStateException(
                    'Configuração SMTP incompleta. Defina SMTP_USER e SMTP_APP_PASSWORD nas variáveis de ambiente.'
            )
        }
    }

    private static String formatarAnuncio(Anuncio anuncio) {
        if (anuncio == null) return 'Não disponível\n'
        return """Título: ${anuncio.titulo}
Valor: ${formatarMoeda(anuncio.valor)}
Endereço: ${anuncio.endereco}
URL: ${anuncio.url}
"""
    }

    static String formatarMoeda(BigDecimal valor) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale('pt', 'BR'))
        symbols.setGroupingSeparator('.' as char)
        symbols.setDecimalSeparator(',' as char)
        DecimalFormat df = new DecimalFormat('#,##0.00', symbols)
        return "R\$ ${df.format(valor ?: BigDecimal.ZERO)}"
    }
}
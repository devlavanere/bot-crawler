package br.com.botcrawler.repository

import br.com.botcrawler.model.Destinatario
import java.nio.charset.StandardCharsets

class CsvDestinatarioRepository implements DestinatarioRepository {

    private static final String CABECALHO = 'id,nome,email'
    private static final String CAMINHO_PADRAO = 'data/destinatarios.csv'

    private final File arquivoCsv

    CsvDestinatarioRepository(String caminhoArquivo = CAMINHO_PADRAO) {
        this(new File(caminhoArquivo))
    }

    CsvDestinatarioRepository(File arquivoCsv) {
        this.arquivoCsv = arquivoCsv
        garantirArquivoInicializado()
    }

    @Override
    List<Destinatario> listarTodos() {
        garantirArquivoInicializado()
        List<String> linhas = arquivoCsv.readLines(StandardCharsets.UTF_8.name())
        if (linhas.size() <= 1) {
            return []
        }

        return linhas.drop(1)
                .findAll { it?.trim() }
                .collect { parsearLinha(it) }
                .findAll { it != null }
    }

    @Override
    Optional<Destinatario> buscarPorId(String id) {
        if (!id?.trim()) return Optional.empty()
        return Optional.ofNullable(listarTodos().find { it.id == id.trim() })
    }

    @Override
    Optional<Destinatario> buscarPorEmail(String email) {
        if (!email?.trim()) return Optional.empty()
        String normalizado = email.trim().toLowerCase()
        return Optional.ofNullable(listarTodos().find { it.email.toLowerCase() == normalizado })
    }

    @Override
    Destinatario salvar(Destinatario destinatario) {
        if (destinatario == null) {
            throw new IllegalArgumentException('O destinatário não pode ser nulo.')
        }

        Destinatario normalizado = new Destinatario(
                id: destinatario.id?.trim() ?: gerarNovoId(),
                nome: destinatario.nome?.trim(),
                email: destinatario.email?.trim().toLowerCase()
        )
        normalizado.validar()

        List<Destinatario> existentes = listarTodos()
        if (existentes.any { it.email.equalsIgnoreCase(normalizado.email) }) {
            throw new IllegalArgumentException("Já existe um destinatário cadastrado com o e-mail '${normalizado.email}'.")
        }

        existentes.add(normalizado)
        persistirTodos(existentes)
        return normalizado
    }

    @Override
    Destinatario atualizar(String id, String novoNome, String novoEmail) {
        List<Destinatario> existentes = listarTodos()
        int indice = existentes.findIndexOf { it.id == id?.trim() }
        if (indice < 0) {
            throw new NoSuchElementException("Destinatário com ID '${id}' não encontrado.")
        }

        Destinatario atualizado = new Destinatario(
                id: id.trim(),
                nome: novoNome?.trim(),
                email: novoEmail?.trim().toLowerCase()
        )
        atualizado.validar()

        boolean emailDuplicado = existentes.any {
            it.id != atualizado.id && it.email.equalsIgnoreCase(atualizado.email)
        }
        if (emailDuplicado) {
            throw new IllegalArgumentException("O e-mail '${atualizado.email}' já pertence a outro destinatário.")
        }

        existentes[indice] = atualizado
        persistirTodos(existentes)
        return atualizado
    }

    @Override
    boolean remover(String id) {
        if (!id?.trim()) return false

        List<Destinatario> existentes = listarTodos()
        boolean removido = existentes.removeIf { it.id == id.trim() }
        if (removido) {
            persistirTodos(existentes)
        }
        return removido
    }

    private void garantirArquivoInicializado() {
        if (!arquivoCsv.exists()) {
            arquivoCsv.parentFile?.mkdirs()
            arquivoCsv.setText("${CABECALHO}\n", StandardCharsets.UTF_8.name())
        }
    }

    private void persistirTodos(List<Destinatario> destinatarios) {
        arquivoCsv.parentFile?.mkdirs()
        arquivoCsv.withWriter(StandardCharsets.UTF_8.name()) { writer ->
            writer.writeLine(CABECALHO)
            destinatarios.each { d ->
                writer.writeLine([
                        escaparCsv(d.id),
                        escaparCsv(d.nome),
                        escaparCsv(d.email)
                ].join(','))
            }
        }
    }

    private static String gerarNovoId() {
        return UUID.randomUUID().toString().substring(0, 8)
    }

    private static String escaparCsv(String campo) {
        String valor = campo ?: ''
        if (valor.contains(',') || valor.contains('"') || valor.contains('\n')) {
            return "\"${valor.replace('"', '""')}\""
        }
        return valor
    }

    private static Destinatario parsearLinha(String linha) {
        List<String> colunas = dividirColunasCsv(linha)
        if (colunas.size() < 3) return null
        return new Destinatario(
                id: colunas[0].trim(),
                nome: colunas[1].trim(),
                email: colunas[2].trim()
        )
    }

    private static List<String> dividirColunasCsv(String linha) {
        List<String> resultado = []
        StringBuilder atual = new StringBuilder()
        boolean dentroAspas = false

        for (int i = 0; i < linha.length(); i++) {
            char c = linha.charAt(i)
            if (c == '"' as char) {
                if (dentroAspas && i + 1 < linha.length() && linha.charAt(i + 1) == '"' as char) {
                    atual.append('"')
                    i++
                } else {
                    dentroAspas = !dentroAspas
                }
            } else if (c == ',' as char && !dentroAspas) {
                resultado.add(atual.toString())
                atual.setLength(0)
            } else {
                atual.append(c)
            }
        }
        resultado.add(atual.toString())
        return resultado
    }
}
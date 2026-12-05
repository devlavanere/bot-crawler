// src/test/groovy/br/com/botcrawler/repository/CsvDestinatarioRepositorySpec.groovy
package br.com.botcrawler.repository

import br.com.botcrawler.model.Destinatario
import spock.lang.Specification
import spock.lang.TempDir
import java.nio.file.Path

class CsvDestinatarioRepositorySpec extends Specification {

    @TempDir
    Path tempDir

    File arquivoTemporario
    CsvDestinatarioRepository repository

    def setup() {
        arquivoTemporario = tempDir.resolve('destinatarios.csv').toFile()
        repository = new CsvDestinatarioRepository(arquivoTemporario)
    }

    def "deve criar o arquivo CSV com cabeçalho ao inicializar e retornar lista vazia"() {
        expect:
        arquivoTemporario.exists()
        arquivoTemporario.readLines('UTF-8') == ['id,nome,email']
        repository.listarTodos().isEmpty()
    }

    def "deve salvar destinatário válido, gerar ID e normalizar e-mail para minúsculas"() {
        when:
        Destinatario salvo = repository.salvar(new Destinatario(nome: 'Ana Paula', email: 'ANA.PAULA@Dominio.com'))

        then:
        salvo.id != null
        salvo.id.length() == 8
        salvo.nome == 'Ana Paula'
        salvo.email == 'ana.paula@dominio.com'
        repository.listarTodos().size() == 1
        repository.buscarPorId(salvo.id).isPresent()
        repository.buscarPorEmail('ana.paula@dominio.com').isPresent()
    }

    def "deve impedir cadastro de e-mail duplicado independente de maiúsculas e minúsculas"() {
        given:
        repository.salvar(new Destinatario(nome: 'Carlos', email: 'carlos@exemplo.com'))

        when:
        repository.salvar(new Destinatario(nome: 'Carlos Outro', email: 'CARLOS@exemplo.com'))

        then:
        thrown(IllegalArgumentException)
        repository.listarTodos().size() == 1
    }

    def "deve falhar ao tentar salvar destinatário com e-mail inválido"() {
        when:
        repository.salvar(new Destinatario(nome: 'Inválido', email: 'sem-arroba.com'))

        then:
        thrown(IllegalArgumentException)
        repository.listarTodos().isEmpty()
    }

    def "deve atualizar nome e e-mail de destinatário existente"() {
        given:
        Destinatario salvo = repository.salvar(new Destinatario(nome: 'Pedro', email: 'pedro@old.com'))

        when:
        Destinatario atualizado = repository.atualizar(salvo.id, 'Pedro Henrique', 'pedro@new.com')

        then:
        atualizado.id == salvo.id
        atualizado.nome == 'Pedro Henrique'
        atualizado.email == 'pedro@new.com'
        repository.buscarPorId(salvo.id).get().email == 'pedro@new.com'
        !repository.buscarPorEmail('pedro@old.com').isPresent()
    }

    def "deve lançar exceção ao atualizar ID inexistente ou colidir com e-mail de outro contato"() {
        given:
        Destinatario d1 = repository.salvar(new Destinatario(nome: 'Um', email: 'um@exemplo.com'))
        repository.salvar(new Destinatario(nome: 'Dois', email: 'dois@exemplo.com'))

        when:
        repository.atualizar('id-nao-existe', 'Teste', 'novo@exemplo.com')

        then:
        thrown(NoSuchElementException)

        when:
        repository.atualizar(d1.id, 'Um', 'dois@exemplo.com')

        then:
        thrown(IllegalArgumentException)
    }

    def "deve remover destinatário existente e retornar false para ID inexistente"() {
        given:
        Destinatario salvo = repository.salvar(new Destinatario(nome: 'Lucas', email: 'lucas@exemplo.com'))

        expect:
        repository.remover(salvo.id)
        repository.listarTodos().isEmpty()
        !repository.remover('id-inexistente')
    }

    def "deve preservar nomes com vírgulas e aspas ao salvar e reler o CSV"() {
        when:
        Destinatario salvo = repository.salvar(new Destinatario(nome: 'Silva, "Junior"', email: 'jr@exemplo.com'))
        List<Destinatario> lidos = repository.listarTodos()

        then:
        lidos.size() == 1
        lidos[0].id == salvo.id
        lidos[0].nome == 'Silva, "Junior"'
        lidos[0].email == 'jr@exemplo.com'
    }
}
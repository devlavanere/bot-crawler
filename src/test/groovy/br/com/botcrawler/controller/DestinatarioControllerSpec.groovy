package br.com.botcrawler.controller

import br.com.botcrawler.model.Destinatario
import br.com.botcrawler.repository.DestinatarioRepository
import spock.lang.Specification

class DestinatarioControllerSpec extends Specification {

    DestinatarioRepository repositoryMock = Mock()
    DestinatarioController controller

    def setup() {
        controller = new DestinatarioController(repositoryMock)
    }

    def "deve delegar listagem e busca por ID para o repositório"() {
        given:
        Destinatario d1 = new Destinatario('a1b2c3d4', 'Ana', 'ana@exemplo.com')

        when:
        List<Destinatario> todos = controller.listarTodos()
        Optional<Destinatario> encontrado = controller.buscarPorId('a1b2c3d4')

        then:
        1 * repositoryMock.listarTodos() >> [d1]
        1 * repositoryMock.buscarPorId('a1b2c3d4') >> Optional.of(d1)
        todos == [d1]
        encontrado.isPresent()
        encontrado.get().email == 'ana@exemplo.com'
    }

    def "deve delegar cadastro, atualização e remoção para o repositório"() {
        given:
        Destinatario salvo = new Destinatario('11223344', 'Carlos', 'carlos@exemplo.com')
        Destinatario atualizado = new Destinatario('11223344', 'Carlos Silva', 'carlos.silva@exemplo.com')

        when:
        Destinatario resultadoCadastro = controller.cadastrar('Carlos', 'carlos@exemplo.com')
        Destinatario resultadoAtualizacao = controller.atualizar('11223344', 'Carlos Silva', 'carlos.silva@exemplo.com')
        boolean removido = controller.remover('11223344')

        then:
        1 * repositoryMock.salvar({ Destinatario d -> d.nome == 'Carlos' && d.email == 'carlos@exemplo.com' }) >> salvo
        1 * repositoryMock.atualizar('11223344', 'Carlos Silva', 'carlos.silva@exemplo.com') >> atualizado
        1 * repositoryMock.remover('11223344') >> true

        resultadoCadastro == salvo
        resultadoAtualizacao == atualizado
        removido
    }

    def "deve lançar exceção se repositório for nulo"() {
        when:
        new DestinatarioController(null)

        then:
        thrown(IllegalArgumentException)
    }
}
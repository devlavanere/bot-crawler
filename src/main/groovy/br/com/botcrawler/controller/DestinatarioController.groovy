package br.com.botcrawler.controller

import br.com.botcrawler.model.Destinatario
import br.com.botcrawler.repository.DestinatarioRepository

class DestinatarioController {

    private final DestinatarioRepository repository

    DestinatarioController(DestinatarioRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException('O repositório de destinatários não pode ser nulo.')
        }
        this.repository = repository
    }

    List<Destinatario> listarTodos() {
        return repository.listarTodos()
    }

    Optional<Destinatario> buscarPorId(String id) {
        return repository.buscarPorId(id)
    }

    Destinatario cadastrar(String nome, String email) {
        Destinatario novo = new Destinatario(nome: nome, email: email)
        return repository.salvar(novo)
    }

    Destinatario atualizar(String id, String novoNome, String novoEmail) {
        return repository.atualizar(id, novoNome, novoEmail)
    }

    boolean remover(String id) {
        return repository.remover(id)
    }
}
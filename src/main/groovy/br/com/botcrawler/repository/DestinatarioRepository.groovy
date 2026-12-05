package br.com.botcrawler.repository

import br.com.botcrawler.model.Destinatario

interface DestinatarioRepository {
    List<Destinatario> listarTodos()
    Optional<Destinatario> buscarPorId(String id)
    Optional<Destinatario> buscarPorEmail(String email)
    Destinatario salvar(Destinatario destinatario)
    Destinatario atualizar(String id, String novoNome, String novoEmail)
    boolean remover(String id)
}
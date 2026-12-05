package br.com.botcrawler.model

import groovy.transform.Canonical
import java.util.regex.Pattern

@Canonical
class Destinatario {
    private static final Pattern EMAIL_REGEX = Pattern.compile(
            /^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}$/
    )

    String id
    String nome
    String email

    boolean isEmailValido() {
        return email != null && EMAIL_REGEX.matcher(email.trim()).matches()
    }

    void validar() {
        if (!nome?.trim()) {
            throw new IllegalArgumentException('O nome do destinatário é obrigatório.')
        }
        if (!isEmailValido()) {
            throw new IllegalArgumentException("E-mail inválido: '${email}'.")
        }
    }
}
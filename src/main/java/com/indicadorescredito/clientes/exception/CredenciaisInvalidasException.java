package com.indicadorescredito.clientes.exception;

/** Mensagem sempre genérica — não revela se o usuário existe ou se foi a senha que errou
 * (evita enumeração de usuário). */
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException() {
        super("usuário ou senha inválidos");
    }
}

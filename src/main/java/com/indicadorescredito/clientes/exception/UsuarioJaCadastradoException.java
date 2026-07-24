package com.indicadorescredito.clientes.exception;

public class UsuarioJaCadastradoException extends RuntimeException {

    public UsuarioJaCadastradoException(String usuario) {
        super("Já existe usuário cadastrado com o usuário " + usuario);
    }
}

package com.indicadorescredito.clientes.exception;

import java.util.UUID;

public class UsuarioNaoEncontradoException extends RuntimeException {

    public UsuarioNaoEncontradoException(UUID id) {
        super("Usuário com id " + id + " não encontrado");
    }
}

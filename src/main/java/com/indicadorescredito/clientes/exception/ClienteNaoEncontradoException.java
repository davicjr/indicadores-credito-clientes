package com.indicadorescredito.clientes.exception;

import java.util.UUID;

public class ClienteNaoEncontradoException extends RuntimeException {

    public ClienteNaoEncontradoException(UUID id) {
        super("Cliente com id " + id + " não encontrado");
    }
}

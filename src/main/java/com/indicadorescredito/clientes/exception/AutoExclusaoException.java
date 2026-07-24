package com.indicadorescredito.clientes.exception;

public class AutoExclusaoException extends RuntimeException {

    public AutoExclusaoException() {
        super("não é possível excluir a própria conta");
    }
}

package com.indicadorescredito.clientes.exception;

public class SenhaAtualInvalidaException extends RuntimeException {

    public SenhaAtualInvalidaException() {
        super("senha atual informada não confere");
    }
}

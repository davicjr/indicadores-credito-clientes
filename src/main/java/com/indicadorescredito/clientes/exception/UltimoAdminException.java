package com.indicadorescredito.clientes.exception;

public class UltimoAdminException extends RuntimeException {

    public UltimoAdminException() {
        super("não é possível remover o último administrador ativo");
    }
}

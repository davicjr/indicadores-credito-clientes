package com.indicadorescredito.clientes.exception;

public class DocumentoJaCadastradoException extends RuntimeException {

    public DocumentoJaCadastradoException(String documento) {
        super("Já existe cliente cadastrado com o documento " + mascarar(documento));
    }

    /** CPF é PII — mensagem de exceção pode acabar em log, então nunca expõe o documento inteiro. */
    private static String mascarar(String documento) {
        if (documento == null || documento.length() < 4) {
            return "***";
        }
        return "***" + documento.substring(documento.length() - 2);
    }
}

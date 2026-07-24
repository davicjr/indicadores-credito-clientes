package com.indicadorescredito.clientes.exception;

import java.util.Map;

/** Formato único de erro da API — consistente com o padrão já usado no indicadores-credito-dados. */
public record ErroResponse(int status, String erro, String mensagem, Map<String, String> campos) {

    public static ErroResponse semCampos(int status, String erro, String mensagem) {
        return new ErroResponse(status, erro, mensagem, null);
    }
}

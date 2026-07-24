package com.indicadorescredito.clientes.exception;

public class MetricaDesconhecidaException extends RuntimeException {

    public MetricaDesconhecidaException(String metrica) {
        super("métrica " + metrica + " desconhecida");
    }
}

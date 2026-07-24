package com.indicadorescredito.clientes.model;

/** Espelha o contrato de autenticação (indicadores-credito-infra/docs/contrato-autenticacao.md)
 * — 2 papéis, o suficiente pro portfólio demonstrar RBAC sem modelar permissão granular. */
public enum Papel {
    ANALISTA,
    ADMIN
}

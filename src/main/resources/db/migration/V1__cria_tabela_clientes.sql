CREATE TABLE clientes (
    id                            UUID PRIMARY KEY,
    nome                          VARCHAR(200)   NOT NULL,
    documento                     VARCHAR(11)    NOT NULL,
    email                         VARCHAR(255)   NOT NULL,
    telefone                      VARCHAR(20)    NOT NULL,
    data_nascimento               DATE           NOT NULL,
    ativo                         BOOLEAN        NOT NULL DEFAULT TRUE,

    renda_mensal                  NUMERIC(14, 2),
    numero_dependentes            INTEGER,
    utilizacao_credito_rotativo   NUMERIC(6, 4)  NOT NULL,
    razao_divida_renda            NUMERIC(10, 4) NOT NULL,
    linhas_credito_abertas        INTEGER        NOT NULL,
    emprestimos_imobiliarios      INTEGER        NOT NULL,
    atrasos_30_59_dias            INTEGER        NOT NULL,
    atrasos_60_89_dias            INTEGER        NOT NULL,
    atrasos_90_dias_ou_mais       INTEGER        NOT NULL,

    CONSTRAINT uk_clientes_documento UNIQUE (documento)
);

CREATE INDEX idx_clientes_ativo ON clientes (ativo);

ALTER TABLE clientes
    ADD COLUMN score                 INTEGER,
    ADD COLUMN faixa                 VARCHAR(20),
    ADD COLUMN segmento              INTEGER,
    ADD COLUMN modelo_usado          VARCHAR(50),
    ADD COLUMN score_atualizado_em   TIMESTAMP;

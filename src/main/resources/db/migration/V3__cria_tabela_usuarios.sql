CREATE TABLE usuarios (
    id          UUID PRIMARY KEY,
    email       VARCHAR(255) NOT NULL,
    senha_hash  VARCHAR(100) NOT NULL,
    papel       VARCHAR(20)  NOT NULL,
    ativo       BOOLEAN      NOT NULL DEFAULT TRUE,

    CONSTRAINT uk_usuarios_email UNIQUE (email)
);

ALTER TABLE usuarios RENAME COLUMN email TO usuario;
ALTER TABLE usuarios RENAME CONSTRAINT uk_usuarios_email TO uk_usuarios_usuario;

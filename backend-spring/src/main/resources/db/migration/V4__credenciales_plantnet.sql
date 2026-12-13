CREATE TABLE credenciales_plantnet (
    usuario_id INT PRIMARY KEY,
    clave_cifrada VARBINARY(1100) NOT NULL,
    nonce BINARY(12) NOT NULL,
    kid VARCHAR(40) NOT NULL,
    sufijo VARCHAR(4) NOT NULL,
    actualizado_en DATETIME(6) NOT NULL,
    CONSTRAINT fk_credenciales_plantnet_usuario FOREIGN KEY (usuario_id) REFERENCES auth_user(id) ON DELETE CASCADE
);

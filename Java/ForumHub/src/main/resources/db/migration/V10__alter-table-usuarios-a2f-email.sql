ALTER TABLE usuarios
ADD COLUMN tipo_a2f VARCHAR(20),
ADD COLUMN codigo_otp_email VARCHAR(10),
ADD COLUMN expiracao_otp_email DATETIME;

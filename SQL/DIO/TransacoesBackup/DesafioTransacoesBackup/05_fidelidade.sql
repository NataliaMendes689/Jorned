-- Segundo banco para o backup: programa de fidelidade com gatilho, procedure e evento.
DROP DATABASE IF EXISTS fidelidade;
CREATE DATABASE fidelidade CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE fidelidade;

CREATE TABLE conta (
    id_conta INT         NOT NULL AUTO_INCREMENT,
    titular  VARCHAR(60) NOT NULL,
    pontos   INT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_conta PRIMARY KEY (id_conta)
);

CREATE TABLE movimento (
    id_movimento INT         NOT NULL AUTO_INCREMENT,
    id_conta     INT         NOT NULL,
    pontos       INT         NOT NULL,
    criado_em    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_movimento PRIMARY KEY (id_movimento),
    CONSTRAINT fk_movimento_conta FOREIGN KEY (id_conta) REFERENCES conta (id_conta)
);

INSERT INTO conta (titular) VALUES ('Titular Exemplo A'), ('Titular Exemplo B');

DELIMITER $$
-- Cada movimento atualiza o saldo da conta.
CREATE TRIGGER trg_movimento_after_insert
AFTER INSERT ON movimento
FOR EACH ROW
BEGIN
    UPDATE conta SET pontos = pontos + NEW.pontos WHERE id_conta = NEW.id_conta;
END$$

CREATE PROCEDURE sp_creditar(IN p_conta INT, IN p_pontos INT, IN p_data DATETIME)
BEGIN
    INSERT INTO movimento (id_conta, pontos, criado_em) VALUES (p_conta, p_pontos, p_data);
END$$

-- Limpeza mensal de movimentos com mais de um ano.
CREATE EVENT ev_limpar_movimentos
ON SCHEDULE EVERY 1 MONTH STARTS '2030-01-01 03:00:00'
DO DELETE FROM movimento WHERE criado_em < NOW() - INTERVAL 1 YEAR$$
DELIMITER ;

CALL sp_creditar(1, 120, '2030-03-10 10:00:00');
CALL sp_creditar(2, 80, '2030-03-11 15:30:00');
SELECT id_conta, titular, pontos FROM conta;
